param(
    [string]$CommandFile,
    [string]$ThumbDir,
    [string]$SourceFile = '',
    [int]$ParentPid = 0
)

# Lyrica media bridge: reads the Windows "now playing" session (SMTC) and prints one JSON object per line.
# Output is UTF-8 (Turkish and other non-ASCII titles); this file itself must stay pure ASCII for PowerShell 5.1.
# Works with Spotify, Apple Music, YouTube Music, browsers, etc. Windows PowerShell 5.1 compatible.

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)

Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]

$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
        $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
    })[0]

# Some players (browsers, Electron apps, suspended UWP apps) never answer: wait 2 s at most.
function Await($op, [Type]$resultType) {
    $task = $asTaskGeneric.MakeGenericMethod($resultType).Invoke($null, @($op))
    if (-not $task.Wait(2000)) { throw 'timed out' }
    return $task.Result
}

# Exits on its own thread (even while the main loop waits on a player) when the game is gone or asks to quit.
Add-Type -TypeDefinition @"
using System;
using System.Diagnostics;
using System.IO;
using System.Threading;
public static class LyricaWatch {
    static Timer timer;
    public static void Start(int parentPid, string commandFile) {
        timer = new Timer(delegate(object state) {
            try {
                if (parentPid > 0) {
                    bool alive = false;
                    try { alive = !Process.GetProcessById(parentPid).HasExited; } catch (Exception) { alive = false; }
                    if (!alive) { Environment.Exit(0); }
                }
                if (!String.IsNullOrEmpty(commandFile) && File.Exists(commandFile)) {
                    string text = File.ReadAllText(commandFile);
                    if (text.IndexOf("quit", StringComparison.OrdinalIgnoreCase) >= 0) { Environment.Exit(0); }
                }
            } catch (Exception) { }
        }, null, 1000, 1000);
    }
}
"@
[LyricaWatch]::Start($ParentPid, $CommandFile)

function Emit($obj) {
    [Console]::Out.WriteLine(($obj | ConvertTo-Json -Compress -Depth 4))
    [Console]::Out.Flush()
}

function Save-Thumbnail($props, [string]$key) {
    try {
        if ($null -eq $props.Thumbnail) { return '' }
        $stream = Await ($props.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
        $net = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($stream)
        $path = Join-Path $ThumbDir ("cover_" + $key + ".img")
        $fs = [System.IO.File]::Create($path)
        try { $net.CopyTo($fs) } finally { $fs.Dispose(); $net.Dispose() }
        return $path
    } catch { return '' }
}

function Run-Command([string]$cmd, $session) {
    if ($cmd.Trim() -eq 'quit') { exit 0 }
    if ($null -eq $session) { return }
    try {
        switch ($cmd.Trim()) {
            'toggle' { $null = Await ($session.TryTogglePlayPauseAsync()) ([bool]) }
            'play'   { $null = Await ($session.TryPlayAsync()) ([bool]) }
            'pause'  { $null = Await ($session.TryPauseAsync()) ([bool]) }
            'next'   { $null = Await ($session.TrySkipNextAsync()) ([bool]) }
            'prev'   { $null = Await ($session.TrySkipPreviousAsync()) ([bool]) }
        }
    } catch { }
}

$musicIds = @('spotify', 'applemusic', 'itunes', 'tidal', 'deezer', 'amazonmusic', 'youtubemusic', 'foobar',
    'musicbee', 'aimp', 'vlc', 'winamp')
$browserIds = @('chrome', 'msedge', 'firefox', 'opera', 'brave')

function Id-Has([string]$id, $list) {
    $low = $id.ToLowerInvariant()
    foreach ($w in $list) { if ($low.Contains($w)) { return $true } }
    return $false
}

function Session-App($s) {
    try { return [string]$s.SourceAppUserModelId } catch { return '' }
}

function Session-Status($s) {
    try { return $s.GetPlaybackInfo().PlaybackStatus.ToString() } catch { return '' }
}

# the preferred app id (or part of one) from the source file; '' means automatic
function Read-Source {
    if (-not $SourceFile) { return '' }
    try {
        if (-not (Test-Path -LiteralPath $SourceFile)) { return '' }
        $v = ([string](Get-Content -LiteralPath $SourceFile -Raw -ErrorAction Stop)).Trim()
        if ($v -eq 'auto') { return '' }
        return $v
    } catch { return '' }
}

$script:lastPickedApp = ''
$script:lastPref = ''
$script:lastSessionsAt = [DateTime]::MinValue
# apps whose properties timed out are not asked again for a while (one hanging app must not stall the list)
$script:slowUntil = @{}

# Chooses the session to follow. Windows' own "current" session is simply the latest one to change, which is
# often a browser video; this prefers the app the player picked, then a playing music app.
function Pick-Session {
    try {
        $all = @()
        try { $all = @($manager.GetSessions()) } catch { $all = @() }
        $infos = @()
        foreach ($s in $all) {
            if ($null -eq $s) { continue }
            $infos += , @{ s = $s; app = (Session-App $s); status = (Session-Status $s) }
        }
        Emit-Sessions $infos

        $pref = Read-Source
        # a new choice in the game starts fresh instead of staying on the old one
        if ($pref -ne $script:lastPref) { $script:lastPref = $pref; $script:lastPickedApp = '' }
        if ($pref) {
            $p = $pref.ToLowerInvariant()
            foreach ($i in $infos) {
                if ($i.app.ToLowerInvariant().Contains($p) -and ($i.status -eq 'Playing' -or $i.status -eq 'Paused')) {
                    $script:lastPickedApp = $i.app
                    return $i.s
                }
            }
        }

        # stay on last tick's choice while it still plays (no flip-flop between two playing apps)
        if ($script:lastPickedApp) {
            foreach ($i in $infos) {
                if ($i.app -eq $script:lastPickedApp -and $i.status -eq 'Playing') { return $i.s }
            }
        }

        $chosen = $null
        foreach ($i in $infos) { if ($i.status -eq 'Playing' -and (Id-Has $i.app $musicIds)) { $chosen = $i; break } }
        if ($null -eq $chosen) {
            foreach ($i in $infos) { if ($i.status -eq 'Playing' -and -not (Id-Has $i.app $browserIds)) { $chosen = $i; break } }
        }
        if ($null -eq $chosen) {
            foreach ($i in $infos) { if ($i.status -eq 'Playing') { $chosen = $i; break } }
        }
        if ($null -eq $chosen) {
            foreach ($i in $infos) { if ($i.status -eq 'Paused' -and (Id-Has $i.app $musicIds)) { $chosen = $i; break } }
        }
        if ($null -ne $chosen) {
            $script:lastPickedApp = $chosen.app
            return $chosen.s
        }
        $cur = $null
        try { $cur = $manager.GetCurrentSession() } catch { $cur = $null }
        $script:lastPickedApp = if ($null -ne $cur) { Session-App $cur } else { '' }
        return $cur
    } catch {
        [Console]::Error.WriteLine('pick: ' + $_.Exception.Message)
        try { return $manager.GetCurrentSession() } catch { return $null }
    }
}

# the list of every session, at most once a second, for the player picker in the game
function Emit-Sessions($infos) {
    try {
        $now = [DateTime]::UtcNow
        if (($now - $script:lastSessionsAt).TotalMilliseconds -lt 950) { return }
        $script:lastSessionsAt = $now
        $list = @()
        foreach ($i in $infos) {
            $title = ''; $artist = ''
            $skip = $script:slowUntil.ContainsKey($i.app) -and $script:slowUntil[$i.app] -gt $now
            if (-not $skip) {
                try {
                    $pr = Await ($i.s.TryGetMediaPropertiesAsync()) ($propsType)
                    $title = [string]$pr.Title
                    $artist = [string]$pr.Artist
                } catch { $script:slowUntil[$i.app] = $now.AddSeconds(30) }
            }
            $list += , @{ app = $i.app; title = $title; artist = $artist; status = $i.status }
        }
        # built by hand around ConvertTo-Json of each entry: PowerShell 5.1 turns a one-item array into an object
        $parts = @()
        foreach ($e in $list) { $parts += ($e | ConvertTo-Json -Compress) }
        [Console]::Out.WriteLine('{"sessions":[' + ($parts -join ',') + ']}')
        [Console]::Out.Flush()
    } catch { [Console]::Error.WriteLine('sessions: ' + $_.Exception.Message) }
}

$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]

$lastKey = ''
$lastThumb = ''
$epoch = [DateTimeOffset]::FromUnixTimeMilliseconds(0)

while ($true) {
    # the game is gone (closed or crashed): stop instead of running on in the background
    if ($ParentPid -gt 0 -and -not (Get-Process -Id $ParentPid -ErrorAction SilentlyContinue)) { exit 0 }
    $session = Pick-Session

    # Commands from the mod (one word per line in the command file). The file is renamed first, so a command
    # the game appends meanwhile goes to a new file instead of being lost.
    if ($CommandFile -and (Test-Path -LiteralPath $CommandFile)) {
        $work = $CommandFile + '.work'
        try {
            Move-Item -LiteralPath $CommandFile -Destination $work -Force -ErrorAction Stop
            $lines = @(Get-Content -LiteralPath $work -Encoding UTF8 -ErrorAction Stop)
            Remove-Item -LiteralPath $work -Force -ErrorAction SilentlyContinue
            foreach ($l in $lines) { Run-Command $l $session }
        } catch { }
    }

    if ($null -eq $session) {
        Emit @{ status = 'None' }
        Start-Sleep -Milliseconds 700
        continue
    }

    try {
        $props = Await ($session.TryGetMediaPropertiesAsync()) ($propsType)
        $title = [string]$props.Title
        $artist = [string]$props.Artist
        $album = [string]$props.AlbumTitle

        # every piece is read on its own, so one that fails (some apps give no timeline) does not hide the track
        $status = 'Playing'
        try { $status = $session.GetPlaybackInfo().PlaybackStatus.ToString() } catch { [Console]::Error.WriteLine('playback: ' + $_.Exception.Message) }
        $pos = 0; $dur = 0; $updated = 0
        try {
            $tl = $session.GetTimelineProperties()
            $pos = [int64]$tl.Position.TotalMilliseconds
            $dur = [int64]($tl.EndTime - $tl.StartTime).TotalMilliseconds
            $updated = [int64]($tl.LastUpdatedTime - $epoch).TotalMilliseconds
        } catch { [Console]::Error.WriteLine('timeline: ' + $_.Exception.Message) }
        $app = ''
        try { $app = [string]$session.SourceAppUserModelId } catch { }

        $key = ($title + '|' + $artist + '|' + $album)
        if ($key -ne $lastKey) {
            $lastKey = $key
            $hash = ''
            try {
                $hash = [System.BitConverter]::ToString(
                    [System.Security.Cryptography.MD5]::Create().ComputeHash([System.Text.Encoding]::UTF8.GetBytes($key))
                ).Replace('-', '').ToLower()
            } catch { $hash = [string]$key.GetHashCode() }
            $lastThumb = if ($ThumbDir) { Save-Thumbnail $props $hash } else { '' }
        }

        Emit @{
            status    = $status
            title     = $title
            artist    = $artist
            album     = $album
            posMs     = $pos
            durMs     = $dur
            updatedMs = $updated
            app       = $app
            thumb     = $lastThumb
        }
    } catch {
        [Console]::Error.WriteLine('props: ' + $_.Exception.Message)
        Emit @{ status = 'Error'; message = $_.Exception.Message }
    }

    Start-Sleep -Milliseconds 400
}

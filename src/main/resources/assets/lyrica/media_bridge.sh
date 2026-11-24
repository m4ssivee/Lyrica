#!/bin/bash
# Lyrica media bridge for macOS: reads Spotify / Apple Music through the built-in osascript (JXA) and prints
# one JSON object per line, the same format as the Windows bridge.
# Usage: media_bridge.sh <command-file> <thumb-dir> [source-file]
# The source file holds the player picked in the game ("Spotify", "Music", a browser name, or "auto").
CMDFILE="$1"
THUMBDIR="$2"
SRCFILE="$3"
JS="$(dirname "$0")/media_bridge.js"

cat > "$JS" <<'JSEOF'
ObjC.import('Foundation');

function hashKey(s) {
    var h = 5381;
    for (var i = 0; i < s.length; i++) { h = ((h * 33) ^ s.charCodeAt(i)) >>> 0; }
    return h.toString(16);
}

function candidates() {
    var names = ['Spotify', 'Music'];
    var playing = [], paused = [];
    for (var i = 0; i < names.length; i++) {
        try {
            var app = Application(names[i]);
            if (!app.running()) { continue; }
            var st = String(app.playerState()).toLowerCase();
            if (st.indexOf('stop') >= 0) { continue; }
            if (st.indexOf('play') >= 0) { playing.push({ app: app, name: names[i], playing: true }); }
            else { paused.push({ app: app, name: names[i], playing: false }); }
        } catch (e) { }
    }
    return playing.concat(paused);
}

function pick() {
    var list = candidates();
    return list.length ? list[0] : null;
}

function applyCommand(chosen, cmd) {
    try {
        switch (cmd) {
            case 'toggle': chosen.app.playpause(); break;
            case 'play': chosen.app.play(); break;
            case 'pause': chosen.app.pause(); break;
            case 'next': chosen.app.nextTrack(); break;
            case 'prev': chosen.app.previousTrack(); break;
        }
    } catch (e) { }
}

function saveCover(chosen, track, path) {
    try {
        var fm = $.NSFileManager.defaultManager;
        if (fm.fileExistsAtPath(path)) { return path; }
        if (fm.fileExistsAtPath(path + '.fail')) { return ''; }
        if (chosen.name === 'Spotify') {
            var url = String(track.artworkUrl());
            Application.currentApplication().includeStandardAdditions = true;
            Application.currentApplication().doShellScript("/usr/bin/curl -sfL -m 10 -o '" + path + "' '" + url + "'");
            if (fm.fileExistsAtPath(path)) { return path; }
            console.log('cover download produced no file: ' + url);
        } else {
            var script = 'tell application "Music" to set d to raw data of artwork 1 of current track\n' +
                'set f to open for access POSIX file "' + path + '" with write permission\n' +
                'set eof f to 0\nwrite d to f\nclose access f';
            Application.currentApplication().includeStandardAdditions = true;
            Application.currentApplication().doShellScript("/usr/bin/osascript -e '" + script.replace(/'/g, "'\\''") + "'");
            if (fm.fileExistsAtPath(path)) { return path; }
        }
    } catch (e) { console.log('cover failed: ' + e); }
    try {
        Application.currentApplication().includeStandardAdditions = true;
        Application.currentApplication().doShellScript("/usr/bin/touch '" + path + ".fail'");
    } catch (e) { }
    return '';
}

function field(fn, fallback) {
    try { var v = fn(); return v === undefined || v === null ? fallback : v; } catch (e) { return fallback; }
}

function read(chosen, thumbDir) {
    var t = chosen.app.currentTrack;
    var title = String(t.name());
    var artist = String(field(function () { return t.artist(); }, ''));
    var album = String(field(function () { return t.album(); }, ''));
    var dur = Number(field(function () { return t.duration(); }, 0));
    var durMs = chosen.name === 'Spotify' ? dur : dur * 1000;
    var thumb = '';
    if (thumbDir) {
        thumb = saveCover(chosen, t, thumbDir + '/cover_' + hashKey(title + '|' + artist + '|' + album) + '.img');
    }
    return JSON.stringify({
        status: chosen.playing ? 'Playing' : 'Paused',
        title: title, artist: artist, album: album,
        posMs: Math.round(Number(field(function () { return chosen.app.playerPosition(); }, 0)) * 1000),
        durMs: Math.round(durMs),
        updatedMs: Date.now(),
        app: chosen.name,
        thumb: thumb
    });
}

// ---- web players in a browser tab (YouTube Music, Spotify Web, Apple Music Web, SoundCloud, ...) ----

var MUSIC_SITES = ['music.youtube.com', 'youtube.com/watch', 'open.spotify.com', 'music.apple.com', 'soundcloud.com',
    'deezer.com', 'tidal.com', 'bandcamp.com'];
var CHROMIUM = ['Google Chrome', 'Brave Browser', 'Microsoft Edge', 'Arc', 'Chromium', 'Vivaldi', 'Opera'];

// asks the page itself (navigator.mediaSession), which every web player fills in for the media keys
var PAGE_JS = "(function(){var m=navigator.mediaSession&&navigator.mediaSession.metadata;" +
    "var v=document.querySelector('video,audio');if(!m&&!v){return '';}" +
    "return JSON.stringify({t:m?m.title:document.title,a:m?m.artist:'',al:m?m.album:''," +
    "p:v?v.currentTime:0,d:(v&&isFinite(v.duration))?v.duration:0,pl:v?!v.paused:false});})()";

function isMusicUrl(u) {
    u = String(u);
    for (var i = 0; i < MUSIC_SITES.length; i++) { if (u.indexOf(MUSIC_SITES[i]) >= 0) { return true; } }
    return false;
}

// "Song - Artist - YouTube Music" and similar page titles, used when the page cannot be asked
function splitTitle(raw) {
    var t = String(raw).replace(/\s*[-\u2013|]\s*(YouTube Music|YouTube|Spotify|Apple Music|SoundCloud)\s*$/i, '').replace(/^\(\d+\)\s*/, '');
    var parts = t.split(/\s+[-\u2013\u2022]\s+/);
    if (parts.length >= 2) { return { title: parts[0], artist: parts[1] }; }
    return { title: t, artist: '' };
}

function webTrack(name, ask, tabTitle) {
    var info = null, raw = '';
    try { raw = ask(); } catch (e) { raw = ''; }
    if (raw) { try { info = JSON.parse(raw); } catch (e) { info = null; } }
    var title, artist = '', album = '', pos = 0, dur = 0, playing = true, exact = false;
    if (info && info.t) {
        title = String(info.t); artist = String(info.a || ''); album = String(info.al || '');
        pos = Number(info.p) * 1000; dur = Number(info.d) * 1000; playing = !!info.pl; exact = true;
        if (!artist) { var sp = splitTitle(title); title = sp.title; artist = sp.artist; }
    } else {
        var parts = splitTitle(tabTitle);
        title = parts.title; artist = parts.artist;
    }
    if (!title) { return null; }
    return { name: name, web: true, playing: playing, title: title, artist: artist, album: album, posMs: pos,
        durMs: dur, exact: exact };
}

function browserCandidates(problems) {
    var out = [];
    var all = CHROMIUM.concat(['Safari']);
    for (var i = 0; i < all.length; i++) {
        var bname = all[i];
        try {
            var b = Application(bname);
            if (!b.running()) { continue; }
            var wins = b.windows();
            for (var w = 0; w < wins.length; w++) {
                var urls = b.windows[w].tabs.url();
                for (var t = 0; t < urls.length; t++) {
                    if (!isMusicUrl(urls[t])) { continue; }
                    var tab = b.windows[w].tabs[t];
                    var found = webTrack(bname, function () {
                        return bname === 'Safari' ? b.doJavaScript(PAGE_JS, { in: tab }) : tab.execute({ javascript: PAGE_JS });
                    }, tab.name());
                    if (found) { out.push(found); }
                }
            }
        } catch (e) { problems.push(bname + ': ' + String(e)); }
    }
    return out;
}

function webJson(c) {
    return JSON.stringify({
        status: c.playing ? 'Playing' : 'Paused',
        title: c.title, artist: c.artist, album: c.album,
        posMs: Math.round(c.posMs), durMs: Math.round(c.durMs),
        updatedMs: c.exact ? Date.now() : 0, app: c.name, thumb: "", // updatedMs 0: the mod counts the time from when it first saw the track
        approx: !c.exact
    });
}

function run(argv) {
    var thumbDir = argv[0] || '';
    var cmd = argv[1] || '';
    var pref = String(argv[2] || '').toLowerCase();
    if (pref === 'auto') { pref = ''; }
    var list = candidates();
    if (pref) {
        // the picked app first, playing or paused
        var mine = [], rest = [];
        for (var q = 0; q < list.length; q++) { (list[q].name.toLowerCase().indexOf(pref) >= 0 ? mine : rest).push(list[q]); }
        list = mine.concat(rest);
    }
    if (list.length && cmd) { applyCommand(list[0], cmd); list = candidates(); }
    var problems = [];
    var native = [];
    for (var i = 0; i < list.length; i++) {
        try { native.push({ name: list[i].name, playing: list[i].playing, json: read(list[i], thumbDir) }); }
        catch (e) { problems.push(list[i].name + ': ' + String(e)); }
    }
    var web = browserCandidates(problems);
    var sessions = [];
    for (var s1 = 0; s1 < native.length; s1++) {
        try { var o = JSON.parse(native[s1].json); sessions.push({ app: o.app, title: o.title, artist: o.artist, status: o.status }); } catch (e) { }
    }
    for (var s2 = 0; s2 < web.length; s2++) {
        sessions.push({ app: web[s2].name, title: web[s2].title, artist: web[s2].artist, status: web[s2].playing ? 'Playing' : 'Paused' });
    }
    var head = JSON.stringify({ sessions: sessions }) + '\n';
    if (pref) {
        for (var p1 = 0; p1 < native.length; p1++) {
            if (native[p1].name.toLowerCase().indexOf(pref) >= 0) { return head + native[p1].json; }
        }
        for (var p2 = 0; p2 < web.length; p2++) {
            if (web[p2].name.toLowerCase().indexOf(pref) >= 0) { return head + webJson(web[p2]); }
        }
    }
    // a player that is playing right now wins, native players first
    for (var n = 0; n < native.length; n++) { if (native[n].playing) { return head + native[n].json; } }
    for (var w2 = 0; w2 < web.length; w2++) { if (web[w2].playing) { return head + webJson(web[w2]); } }
    if (native.length) { return head + native[0].json; }
    if (web.length) { return head + webJson(web[0]); }
    if (list.length === 0 && problems.length === 0) { return head + JSON.stringify({ status: 'None' }); }
    return JSON.stringify({ status: 'Error', message: problems.join(' | ') });
}
JSEOF

while true; do
    # the game is gone (closed or crashed): stop instead of running on in the background
    kill -0 "$PPID" 2>/dev/null || exit 0
    CMD=""
    if [ -f "$CMDFILE" ]; then
        CMDS=$(cat "$CMDFILE" 2>/dev/null)
        rm -f "$CMDFILE"
        CMD=$(printf '%s\n' "$CMDS" | tail -n 1 | tr -d '[:space:]')
    fi
    SRC=""
    if [ -n "$SRCFILE" ] && [ -f "$SRCFILE" ]; then SRC=$(head -c 64 "$SRCFILE" 2>/dev/null | tr -d '\r\n'); fi
    LINE=$("${OSASCRIPT:-/usr/bin/osascript}" -l JavaScript "$JS" "$THUMBDIR" "$CMD" "$SRC")
    if [ -n "$LINE" ]; then
        printf '%s\n' "$LINE"
    fi
    sleep 0.5
done

# Lyrica

Synced lyrics of the song you are listening to, written into your Minecraft world.

Lyrica is a client-side Fabric mod. It follows your music player (Spotify, Apple Music and others), finds the lyrics online and shows them in game, in time with the singer.

## What it does

- Follows the song playing on your computer and shows its synced lyrics in game.
- Draws them as big text in the sky, on walls and floors, or as a subtitle bar on the screen.
- Fills words in as they are sung when the lyrics have word timing; otherwise it follows the line timing.
- Takes colours from the album cover if you want.
- Has a settings screen (Lyrica Studio) with a live preview, per-song sync offset and a lyrics match picker.
- Has a Clip mode that cleans the screen for recording, and a PvP mode that steps aside in a fight.

## Scenes

A scene is a ready-made look. You can change any setting and save your own scenes.

| Scene | What it looks like |
|---|---|
| Stage | Big lines fixed in the sky |
| Graffiti | Words on walls and floors |
| Cinema | Film bars, one subtitle line |
| Kinetic | One huge word at a time |
| Minimal | A corner card, nothing in the world |
| Remix | Walls and sky by turns, all mixed |
| Neon | Glowing cyan and magenta lines |
| Chill | Soft, slow and calm |
| Street | Bold caps sprayed on walls |
| Concert | Huge bouncing words, full show |
| Karaoke | Typed subtitles to sing along |

## Features

- Stretched long notes ("looove"): only when the lyrics have real word timing. Lyrica never fakes it.
- Drawn word icons: a heart beside "love", a flame beside "fire".
- Word themes (Love, Fire, Rain, Stars, Snow, Night, Money, Music, Lightning, Flowers) that work with English and Turkish words.
- Motion: how a line arrives (Rise, Pop, Type, Slide, Flip, Mix), how words fill in (Sweep, Bounce, Glow), how a line leaves (Fade, Dust, Fall), speed, idle sway.
- Effects: screen pulse, chorus burst, text glow on blocks, camera kick, water reflection, classic particles, all scaled by one intensity dial. Effects ease off by themselves when frames drop.
- Surfaces: Lyrica scans the blocks around you and writes on the best flat wall, floor or ceiling. You choose range, smallest area and what to do when nothing fits.
- Text and fonts: five bundled typefaces (plus the game's own font), size, spacing, edge style, colours, ALL CAPS. You can add your own .ttf or .otf.
- Clip mode: one key hides the HUD, hand, chat and more, with an optional 9:16, 1:1 or 16:9 frame guide and a 3, 2, 1 countdown. Lyrica does not record video; use your own recorder.
- PvP mode: when a fight starts the show shrinks to one small line, fades or hides, and comes back when things calm down. Automatic or key-only.
- Player picker: choose which player Lyrica follows, or leave it on Automatic (music apps first).
- Sync tools: per-song offset, tap-along timing, pick another lyrics match, or load your own .lrc file.

## Default keys

All keys can be changed in Options > Controls (category Lyrica).

| Key | Action |
|---|---|
| K | Open Lyrica Studio |
| H | Hide / show lyrics |
| [ | Lyrics earlier |
| ] | Lyrics later |
| F9 | Clip mode |
| J | PvP mode |

## Requirements

- Minecraft 1.21 to 1.21.11, or 26.1 to 26.4
- Fabric Loader and [Fabric API](https://modrinth.com/mod/fabric-api)
- Java 21 for 1.21.x, Java 25 for 26.x
- Windows or macOS for music detection (Linux has no player detection yet)
- An internet connection for lyrics

## Install

1. Install Fabric for your Minecraft version, and put Fabric API in your `mods` folder.
2. Download the Lyrica jar that matches your Minecraft version (see the table below) and put it in `mods`.
3. Start the game, join a world, play a song in your music player, and press K.

Windows: Lyrica reads the system "now playing" media session through PowerShell (Windows PowerShell 5.1 is enough). Nothing to install; anything that shows up in the Windows media overlay can be followed.

macOS: Lyrica uses the `osascript` tool that ships with macOS. It talks to Spotify and the Music app, and can also read music tabs in Chrome-based browsers and Safari. The first time, macOS asks whether the game may control those apps; allow it (System Settings > Privacy & Security > Automation).

## Choosing the right jar

Jars are per Minecraft version. The file name is `lyrica-2.0.4+<mc>.jar`, where `<mc>` is your game version.

| Minecraft | Jar | Java |
|---|---|---|
| 1.21 | `lyrica-2.0.4+1.21.jar` | 21 |
| 1.21.1 | `lyrica-2.0.4+1.21.1.jar` | 21 |
| 1.21.2 | `lyrica-2.0.4+1.21.2.jar` | 21 |
| 1.21.3 | `lyrica-2.0.4+1.21.3.jar` | 21 |
| 1.21.4 | `lyrica-2.0.4+1.21.4.jar` | 21 |
| 1.21.5 | `lyrica-2.0.4+1.21.5.jar` | 21 |
| 1.21.6 | `lyrica-2.0.4+1.21.6.jar` | 21 |
| 1.21.7 | `lyrica-2.0.4+1.21.7.jar` | 21 |
| 1.21.8 | `lyrica-2.0.4+1.21.8.jar` | 21 |
| 1.21.9 | `lyrica-2.0.4+1.21.9.jar` | 21 |
| 1.21.10 | `lyrica-2.0.4+1.21.10.jar` | 21 |
| 1.21.11 | `lyrica-2.0.4+1.21.11.jar` | 21 |
| 26.1 | `lyrica-2.0.4+26.1.jar` | 25 |
| 26.1.1 | `lyrica-2.0.4+26.1.1.jar` | 25 |
| 26.1.2 | `lyrica-2.0.4+26.1.2.jar` | 25 |
| 26.2 | `lyrica-2.0.4+26.2.jar` | 25 |
| 26.3 | `lyrica-2.0.4+26.3.jar` | 25 |
| 26.4 | `lyrica-2.0.4+26.4.jar` | 25 |

## FAQ

**No lyrics found.** Open Lyrica Studio (K), go to Lyrics & sync and pick another match from the list. You can also put an .lrc file named `Artist - Title.lrc` in `config/lyrica2/lrc/` and press Reload.

**Lyrica follows the wrong player.** In Lyrics & sync, use the player picker to choose the app you want. Automatic prefers music apps over browsers.

**The text is inside blocks.** Open Motion and raise Distance, and keep "Move closer when something is in the way" on, so the text moves in front of the obstacle.

**Do shaders work?** Lyrica is built to draw its text with vanilla rendering, but a shader pack can change how it looks. Some effects are marked "Needs a shader pack" in the settings. If something looks wrong with a shader, try turning the shader off and report it.

**The timing is off.** Use [ and ] in game, or the sync offset in Lyrics & sync. The offset is remembered per song.

## Privacy

Lyrica sends the title, artist and length of the track that is playing to LRCLIB and NetEase to find its lyrics, and downloads cover art for that track when your player provides it. Nothing else leaves your computer. Lyrica ships no lyrics: they are fetched at run time. Settings and your own scenes stay in your game folder.

## Licence

MIT, see [LICENSE](LICENSE).

## Credits

Bundled fonts, all under the SIL Open Font License 1.1 (full texts in `src/main/resources/assets/lyrica/FONT_LICENSES.txt`):

- Inter (interface)
- Sora (Bold)
- Nunito (Rounded)
- Bebas Neue (Poster)
- Caveat (Handwritten)

Lyrics data comes from [LRCLIB](https://lrclib.net) and NetEase Cloud Music. Lyrica is not affiliated with Spotify, Apple, Mojang or Microsoft.

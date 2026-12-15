# Changelog

## 2.0.4 — Minecraft 26.4 support

- Minecraft 26.4: new jar `lyrica-2.0.4+26.4.jar` (Java 25, Fabric Loader 0.20.0 or newer, Fabric API 0.169.4+26.4 or newer).
- Fixed a game crash on 26.3 when Improved Transparency was turned on in the video settings and a word icon or effect was shown. 26.4 has the same fix.
- One jar per Minecraft version: 1.21 to 1.21.11 and 26.1 to 26.4.

## 2.0.0 — first release of the rewrite

- Synced lyrics of the song playing on your computer, shown in game (lyrics fetched from LRCLIB and NetEase at run time).
- Eleven scenes: Stage, Graffiti, Cinema, Kinetic, Minimal, Remix, Neon, Chill, Street, Concert, Karaoke, plus your own saved scenes.
- Lyrica Studio (K): Scenes, Text & fonts, Surfaces, Motion, Effects, Lyrics & sync, Clip mode, PvP mode, with search and undo.
- Word-by-word fill when lyrics have word timing; long notes stretch ("looove") only with real word timing.
- Drawn word icons and word themes in English and Turkish.
- Surfaces: writes on the best wall, floor or ceiling nearby.
- Clip mode (F9) and PvP mode (J).
- Player picker, per-song sync offset, tap-along timing, other-match picker, and .lrc files from config/lyrica2/lrc/.
- Bundled fonts: Inter, Sora, Nunito, Bebas Neue, Caveat (SIL OFL), and support for your own .ttf/.otf.
- Windows (media session) and macOS (Spotify, Music, browser tabs) player support.
- One jar per Minecraft version: 1.21 to 1.21.11 and 26.1 to 26.3.

### Fixes since the test builds

- Spotify is now picked over browser videos, and a player picker lets you choose.
- Graffiti writes word by word and uses readable colours.
- Animations and in-place stretching work properly.
- Clip mode always turns off when you ask it to.
- Sky text is kept out of blocks and walls.
- The media bridge never hangs and closes with the game.
- Turkish song titles show correctly.

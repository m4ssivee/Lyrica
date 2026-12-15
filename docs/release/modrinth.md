Summary: Synced lyrics from Spotify, Apple Music and more, written into your Minecraft world. Client-side Fabric mod.

# Your music, written into the world.

Play a song, open Minecraft, and the lyrics show up in game, in time with the singer: in the sky, on walls, or as film subtitles.

## Highlights

- Word-by-word lyrics when the song has word timing
- Long notes stretch ("looove") only when the timing is real
- Drawn icons for words like love and fire, and word themes in English and Turkish
- Colours taken from the album cover
- Clip mode: one key (F9) cleans the screen for recording
- PvP mode: the show steps aside in a fight
- Lyrica Studio (K): live preview, motion, effects, fonts, your own scenes

## Scenes

Stage, Graffiti, Cinema, Kinetic, Minimal, Remix, Neon, Chill, Street, Concert and Karaoke. Pick one, tweak it, save your own.

## How it works

Lyrica reads what your player is playing (Windows media session, or Spotify and Music on macOS), then fetches synced lyrics from LRCLIB and NetEase. Wrong match? Pick another one, or load your own .lrc file.

## Setup in 3 steps

1. Install Fabric and Fabric API.
2. Put the Lyrica jar for your Minecraft version in `mods`.
3. Play a song, join a world, press K.

## Versions

Minecraft 1.21 to 1.21.11 (Java 21) and 26.1 to 26.4 (Java 25). Each version has its own jar, named `lyrica-2.0.4+<mc>.jar` (`lyrica-2.0.4+1.21.4.jar` for 1.21.4), so download the one that matches your game. Jars exist for: 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.7, 1.21.8, 1.21.9, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4.

## FAQ

**Does it record video?** No. Use your own recorder; Clip mode only sets the stage.

**Does it work on servers?** It is client-side only and adds nothing to servers.

**No lyrics?** Pick another match in Lyrics & sync, or drop an .lrc into `config/lyrica2/lrc/`.

**Linux?** Not yet: player detection is Windows and macOS only.

**Privacy?** Only the playing track's title and artist go to the lyric sites, plus cover art. Nothing else leaves your PC. No lyrics are bundled.

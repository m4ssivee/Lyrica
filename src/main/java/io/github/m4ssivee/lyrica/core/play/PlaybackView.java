package io.github.m4ssivee.lyrica.core.play;

import io.github.m4ssivee.lyrica.core.Karaoke;
import io.github.m4ssivee.lyrica.core.Lyrics;
import io.github.m4ssivee.lyrica.core.NowPlaying;
import io.github.m4ssivee.lyrica.core.Palette;

public record PlaybackView(
    String title,
    String artist,
    long positionMs,
    long durationMs,
    boolean demo,
    PlaybackView.PlayerState player,
    PlaybackView.LyricsState lyricsState,
    int lineIndex,
    String previous,
    String current,
    String next,
    long lineStartMs,
    long lineEndMs,
    String[] words,
    double[] fills,
    Palette palette,
    Lyrics lyrics
) {
    private static final long LAST_LINE_MS = 5000L;
    private static final String[] NO_WORDS = new String[0];
    private static final double[] NO_FILLS = new double[0];

    /** The last line's words: views are rebuilt every frame, the line changes every few seconds. */
    private static final class WordsCache {
        private static Lyrics lyrics;
        private static int index = -1;
        private static String text;
        private static String[] words;

        static synchronized String[] of(Lyrics l, int i, String current) {
            if (l != lyrics || i != index || !current.equals(text)) {
                lyrics = l;
                index = i;
                text = current;
                words = current.trim().split("\\s+");
            }

            return words;
        }
    }

    public static PlaybackView of(NowPlaying np, Lyrics lyrics, boolean searching, long nowMs, int offsetMs, Palette palette) {
        if (np != null && np.hasTrack()) {
            PlaybackView.PlayerState player = np.isPlaying()
                ? PlaybackView.PlayerState.PLAYING
                : (np.isPaused() ? PlaybackView.PlayerState.PAUSED : PlaybackView.PlayerState.NONE);
            return build(
                np.title(),
                np.artist() == null ? "" : np.artist(),
                np.positionAt(nowMs),
                np.durMs(),
                false,
                player,
                lyrics,
                searching,
                offsetMs,
                palette == null ? DemoSong.palette() : palette
            );
        } else {
            long position = Math.floorMod(nowMs, 24000L);
            return build("Lyrica Demo", "Lyrica", position, 24000L, true, PlaybackView.PlayerState.NONE, DemoSong.lyrics(), false, 0, DemoSong.palette());
        }
    }

    private static PlaybackView build(
        String title,
        String artist,
        long rawPositionMs,
        long durationMs,
        boolean demo,
        PlaybackView.PlayerState player,
        Lyrics lyrics,
        boolean searching,
        int offsetMs,
        Palette palette
    ) {
        long position = rawPositionMs + offsetMs;
        if (lyrics != null && !lyrics.isEmpty()) {
            int index = lyrics.indexAt(position);
            String current = lyrics.textAt(index);
            if (current == null || current.isBlank()) {
                current = "";
            }

            long start = 0L;
            long end = 0L;
            String[] words = NO_WORDS;
            double[] fills = NO_FILLS;
            if (index >= 0) {
                Lyrics.Line line = lyrics.lines().get(index);
                start = line.timeMs();
                end = index + 1 < lyrics.lines().size() ? lyrics.lines().get(index + 1).timeMs() : start + 5000L;
                if (line.hasWordTiming()) {
                    end = Math.max(end, line.wordEndMs()[line.wordEndMs().length - 1]);
                }

                if (!current.isEmpty()) {
                    words = WordsCache.of(lyrics, index, current);
                    fills = Karaoke.timedFills(line, words, position);
                    if (fills == null) {
                        fills = Karaoke.wordFills(words, Karaoke.lineProgress(position, start, end));
                    }
                }
            }

            PlaybackView.LyricsState state = lyrics.hasWordTiming() ? PlaybackView.LyricsState.WORD_TIMED : PlaybackView.LyricsState.LINE_TIMED;
            return new PlaybackView(
                title,
                artist,
                position,
                durationMs,
                demo,
                player,
                state,
                index,
                lyrics.previousTextBefore(index),
                current,
                lyrics.nextTextAfter(index),
                start,
                end,
                words,
                fills,
                palette,
                lyrics
            );
        } else {
            PlaybackView.LyricsState state = lyrics != null && lyrics.isInstrumental()
                ? PlaybackView.LyricsState.INSTRUMENTAL
                : (searching && lyrics == null ? PlaybackView.LyricsState.SEARCHING : PlaybackView.LyricsState.NOT_FOUND);
            return new PlaybackView(title, artist, position, durationMs, demo, player, state, -1, "", "", "", 0L, 0L, NO_WORDS, NO_FILLS, palette, null);
        }
    }

    public boolean wordTimed() {
        return this.line() != null;
    }

    public long[] wordStartMs() {
        Lyrics.Line l = this.line();
        return l == null ? null : l.wordStartMs();
    }

    public long[] wordEndMs() {
        Lyrics.Line l = this.line();
        return l == null ? null : l.wordEndMs();
    }

    public boolean[] wordEndReal() {
        Lyrics.Line l = this.line();
        return l == null ? null : l.wordEndReal();
    }

    private Lyrics.Line line() {
        if (this.lyrics != null && this.lineIndex >= 0 && this.lineIndex < this.lyrics.lines().size() && this.words.length != 0) {
            Lyrics.Line l = this.lyrics.lines().get(this.lineIndex);
            return l.hasWordTiming() && l.wordStartMs().length == this.words.length ? l : null;
        } else {
            return null;
        }
    }

    public enum LyricsState {
        WORD_TIMED,
        LINE_TIMED,
        SEARCHING,
        NOT_FOUND,
        INSTRUMENTAL;
    }

    public enum PlayerState {
        PLAYING,
        PAUSED,
        NONE;
    }
}

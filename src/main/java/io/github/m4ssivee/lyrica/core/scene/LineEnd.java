package io.github.m4ssivee.lyrica.core.scene;

import io.github.m4ssivee.lyrica.core.Lyrics;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;

public final class LineEnd {
    public static final long LAST_LINE_MS = 10000L;
    public static final long LINGER_MS = 1500L;

    private LineEnd() {
    }

    public static long fadeAtMs(long startMs, long endMs, boolean last) {
        long end;
        if (last) {
            end = endMs > startMs ? endMs : startMs + 10000L;
        } else {
            end = Math.max(endMs, startMs);
        }

        return end + 1500L;
    }

    public static long fadeAtMs(PlaybackView v) {
        Lyrics lyrics = v.lyrics();
        int index = v.lineIndex();
        if (lyrics != null && index >= 0 && index < lyrics.lines().size()) {
            Lyrics.Line line = lyrics.lines().get(index);
            if (index + 1 < lyrics.lines().size()) {
                return fadeAtMs(line.timeMs(), lyrics.lines().get(index + 1).timeMs(), false);
            }

            long end = line.hasWordTiming() ? line.wordEndMs()[line.wordEndMs().length - 1] : line.timeMs();
            return fadeAtMs(line.timeMs(), end, true);
        } else {
            return Long.MAX_VALUE;
        }
    }

    public static boolean over(PlaybackView v) {
        return v.positionMs() >= fadeAtMs(v);
    }
}

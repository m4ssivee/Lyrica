package io.github.m4ssivee.lyrica.core.motion;

import io.github.m4ssivee.lyrica.core.Easing;

public final class LinePhase {
    public static final float CHORUS_SCALE = 1.15F;
    public static final float CINEMA_RISE = 0.25F;

    private LinePhase() {
    }

    public static int entranceMs(Speed speed, long lineDurationMs, boolean chorus) {
        int ms = Durations.entranceMs(speed, lineDurationMs);
        return chorus ? Math.round(ms * Durations.chorusFactor()) : ms;
    }

    public static float entranceT(long posMs, long lineStartMs, int entranceMs) {
        return entranceMs <= 0 ? 1.0F : (float)Easing.clamp01((double)(posMs - lineStartMs) / entranceMs);
    }

    public static float exitT(long posMs, long leftAtMs, int exitMs) {
        if (leftAtMs < 0L) {
            return 0.0F;
        } else {
            return exitMs <= 0 ? 1.0F : (float)Easing.clamp01((double)(posMs - leftAtMs) / exitMs);
        }
    }

    public static long leftAt(long posMs, long lineStartMs, long eventMs) {
        return eventMs > lineStartMs && eventMs <= posMs ? eventMs : posMs;
    }

    public static float chorusScale(float t, boolean chorus) {
        return !chorus ? 1.0F : (float)(1.15F + -0.14999998F * Easing.easeOutCubic(Float.isNaN(t) ? 1.0 : t));
    }

    public static int sungLetters(double fill, int letters) {
        return !Double.isNaN(fill) && !(fill <= 0.0) ? (int)Math.min(letters, Math.round(Math.min(fill, 1.0) * letters)) : 0;
    }

    public static int revealedLetters(float reveal, int letters) {
        return sungLetters(reveal, letters);
    }

    public static int seed(int lineIndex, long lineStartMs) {
        long h = lineStartMs * -7046029254386353131L + lineIndex * -4417276706812531889L;
        h ^= h >>> 29;
        return (int)(h ^ h >>> 32);
    }

    public static Entrance cinemaEntrance(Entrance e) {
        return e == Entrance.TYPE ? Entrance.TYPE : Entrance.RISE;
    }
}

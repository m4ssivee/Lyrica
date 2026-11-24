package io.github.m4ssivee.lyrica.core.scene;

import io.github.m4ssivee.lyrica.core.Easing;
import io.github.m4ssivee.lyrica.core.motion.Entrance;
import io.github.m4ssivee.lyrica.core.motion.InPlace;
import io.github.m4ssivee.lyrica.core.motion.Pose;

public final class WordReveal {
    public static final long WORD_MS = 180L;
    public static final float FROM_SCALE = 1.15F;
    private static final Pose HIDDEN = new Pose(0.0F, 0.0F, 1.15F, 1.15F, 0.0F, 0.0F, 0.0F);
    public static final long LINE_FADE_MS = 400L;
    public static final long HANDOVER_MS = 200L;
    public static final long LINGER_MS = 1500L;

    private WordReveal() {
    }

    public static float alpha(long sinceMs) {
        return sinceMs < 0L ? 0.0F : (float)Easing.easeOutCubic(Easing.clamp01(sinceMs / 180.0));
    }

    public static float scale(long sinceMs) {
        return sinceMs < 0L ? 1.15F : 1.15F + -0.14999998F * alpha(sinceMs);
    }

    public static Pose spray(Entrance e, long sinceMs, int lineSeed) {
        if (sinceMs < 0L) {
            return HIDDEN;
        }

        float a = alpha(sinceMs);
        float s = scale(sinceMs);
        float tilt = 0.0F;
        float reveal = 1.0F;
        if (e == Entrance.TYPE || e == Entrance.FLIP) {
            Pose p = InPlace.wordIn(e, sinceMs, lineSeed);
            tilt = p.tiltDeg();
            reveal = p.reveal();
        }

        return a >= 1.0F && s == 1.0F && tilt == 0.0F && reveal >= 1.0F ? Pose.REST : new Pose(0.0F, 0.0F, s, s, a, tilt, reveal);
    }

    public static float lineAlpha(long sinceMs) {
        return lineAlpha(sinceMs, 400L);
    }

    public static float lineAlpha(long sinceMs, long fadeMs) {
        return sinceMs < 0L ? 1.0F : (float)(1.0 - Easing.easeInOutCubic(Easing.clamp01((double)sinceMs / Math.max(1L, fadeMs))));
    }

    public static boolean gone(long fadingSinceMs) {
        return gone(fadingSinceMs, 400L);
    }

    public static boolean gone(long fadingSinceMs, long fadeMs) {
        return fadingSinceMs >= fadeMs;
    }

    public static void update(long[] revealMs, double[] fills, long nowMs) {
        for (int i = 0; i < revealMs.length; i++) {
            boolean started = fills == null || i < fills.length && fills[i] > 0.0;
            if (!started) {
                revealMs[i] = -1L;
            } else if (revealMs[i] < 0L) {
                revealMs[i] = nowMs;
            }
        }
    }

    public static long since(long revealMs, long holdUntilMs, long nowMs) {
        if (revealMs < 0L) {
            return -1L;
        }

        long from = Math.max(revealMs, holdUntilMs);
        return nowMs < from ? -1L : nowMs - from;
    }

    public static boolean lingerOver(long sinceEndMs) {
        return sinceEndMs >= 1500L;
    }
}

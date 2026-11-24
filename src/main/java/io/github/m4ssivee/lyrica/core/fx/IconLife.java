package io.github.m4ssivee.lyrica.core.fx;

import io.github.m4ssivee.lyrica.core.Easing;

public final class IconLife {
    private static final long IN_MS = 250L;
    private static final long HOLD_AFTER_WORD_MS = 900L;
    private static final long OUT_MS = 500L;
    private static final long POP_MS = 300L;
    private static final double DRIFT_PERIOD_MS = 4000.0;

    private IconLife() {
    }

    public static float alpha(long msSinceWordStart, long wordDurationMs) {
        if (msSinceWordStart < 0L) {
            return 0.0F;
        } else {
            long holdEnd = Math.max(0L, wordDurationMs) + 900L;
            if (msSinceWordStart > holdEnd) {
                return (float)(1.0 - Easing.easeInOutCubic((msSinceWordStart - holdEnd) / 500.0));
            } else {
                return msSinceWordStart < 250L ? (float)Easing.easeInOutCubic(msSinceWordStart / 250.0) : 1.0F;
            }
        }
    }

    public static float scale(long msSinceWordStart) {
        if (msSinceWordStart >= 300L) {
            return 1.0F;
        }

        double t = msSinceWordStart <= 0L ? 0.0 : msSinceWordStart / 300.0;
        return (float)(0.8 + 0.2 * Easing.easeOutBack(t));
    }

    public static float floatDy(long msSinceWordStart, float cap) {
        long t = Math.max(0L, msSinceWordStart);
        return (float)(0.05 * cap * Math.sin((Math.PI * 2) * (t % 4000L) / 4000.0));
    }
}

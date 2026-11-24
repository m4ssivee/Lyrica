package io.github.m4ssivee.lyrica.core.fx;

public final class Pulse {
    private static final long LENGTH_MS = 220L;

    private Pulse() {
    }

    public static float strength(long msSinceWordStart, boolean keyWord) {
        if (msSinceWordStart >= 0L && msSinceWordStart < 220L) {
            float u = 1.0F - (float)msSinceWordStart / 220.0F;
            float s = u * u;
            return Math.min(1.0F, keyWord ? s * 1.6F : s);
        } else {
            return 0.0F;
        }
    }
}

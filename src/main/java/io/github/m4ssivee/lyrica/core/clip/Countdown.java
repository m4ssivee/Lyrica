package io.github.m4ssivee.lyrica.core.clip;

public final class Countdown {
    private static final float POP = 0.2F;
    private static final float FADE_FROM = 0.55F;

    private Countdown() {
    }

    public static int number(long msSinceStart) {
        return msSinceStart >= 3000L ? 0 : 3 - (int)(Math.max(0L, msSinceStart) / 1000L);
    }

    public static float alpha(long msSinceStart) {
        if (number(msSinceStart) == 0) {
            return 0.0F;
        }

        float f = (float)(Math.max(0L, msSinceStart) % 1000L) / 1000.0F;
        float a = f < 0.2F ? f / 0.2F : (f > 0.55F ? 1.0F - (f - 0.55F) / 0.45F : 1.0F);
        return Math.max(0.0F, Math.min(1.0F, a));
    }
}

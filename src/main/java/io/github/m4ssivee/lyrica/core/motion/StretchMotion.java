package io.github.m4ssivee.lyrica.core.motion;

import io.github.m4ssivee.lyrica.core.Easing;

public final class StretchMotion {
    public static final long OUT_MS = 140L;
    public static final long BACK_MS = 350L;
    public static final float FADE_SHARE = 0.6F;

    private StretchMotion() {
    }

    public static long appearMs(int k, int maxExtra, long fromMs, long endMs) {
        if (maxExtra <= 1) {
            return fromMs;
        }

        long last = Math.max(fromMs, endMs - 140L);
        return fromMs + Math.round((double)((last - fromMs) * (Math.clamp(k, 1, maxExtra) - 1)) / (maxExtra - 1));
    }

    public static float back(long endMs, long nowMs) {
        return (float)Easing.easeInOutCubic((nowMs - endMs) / 350.0);
    }

    public static float out(int k, int maxExtra, long fromMs, long endMs, long nowMs) {
        if (k >= 1 && k <= maxExtra) {
            long at = appearMs(k, maxExtra, fromMs, endMs);
            if (nowMs <= at) {
                return 0.0F;
            }

            float slide = (float)Easing.easeOutCubic((nowMs - at) / 140.0);
            return slide * (1.0F - back(endMs, nowMs));
        } else {
            return 0.0F;
        }
    }

    public static float alpha(int k, int maxExtra, long fromMs, long endMs, long nowMs) {
        if (k >= 1 && k <= maxExtra) {
            long at = appearMs(k, maxExtra, fromMs, endMs);
            if (nowMs <= at) {
                return 0.0F;
            }

            float slide = (float)Easing.easeOutCubic((nowMs - at) / 140.0);
            if (nowMs <= endMs) {
                return slide;
            }

            float u = (float)Easing.clamp01((nowMs - endMs) / 210.00002F);
            return slide * (1.0F - u * u * (3.0F - 2.0F * u));
        } else {
            return 0.0F;
        }
    }

    public static float grown(int maxExtra, long fromMs, long endMs, long nowMs) {
        float s = 0.0F;

        for (int k = 1; k <= maxExtra; k++) {
            s += out(k, maxExtra, fromMs, endMs, nowMs);
        }

        return s;
    }

    public static float copyX(float originalX, float copyW, int k, float out) {
        return originalX + k * copyW * out;
    }

    public static float following(float copyW, float grown) {
        return copyW * grown;
    }
}

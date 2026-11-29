package io.github.m4ssivee.lyrica.core.motion;

import io.github.m4ssivee.lyrica.core.Easing;

public final class KineticTimeline {
    public static final long IN_MS = 220L;
    public static final long OUT_MS = 150L;
    public static final float POP_OVERSHOOT = 1.35F;

    private KineticTimeline() {
    }

    public static long[][] even(long lineStartMs, long lineEndMs, int n) {
        long[] s = new long[Math.max(n, 0)];
        long[] e = new long[Math.max(n, 0)];
        long len = Math.max(lineEndMs - lineStartMs, 1L);

        for (int i = 0; i < n; i++) {
            s[i] = lineStartMs + len * i / n;
            e[i] = lineStartMs + len * (i + 1) / n;
        }

        return new long[][]{s, e};
    }

    public static int wordAt(long[] startMs, long posMs) {
        if (startMs == null) {
            return -1;
        }

        int at = -1;
        int i = 0;

        while (i < startMs.length && startMs[i] <= posMs) {
            at = i++;
        }

        return at;
    }

    public static float inT(long posMs, long wordStartMs) {
        return (float)Easing.clamp01((posMs - wordStartMs) / 220.0);
    }

    public static float outT(long posMs, long nextStartMs) {
        return (float)Easing.clamp01((posMs - nextStartMs) / 150.0);
    }

    public static boolean outgoing(long posMs, long nextStartMs) {
        return posMs >= nextStartMs && posMs - nextStartMs < 150L;
    }

    public static float fitScale(float scale, float widthAtOne, float boxWidth) {
        return widthAtOne <= 0.0F ? scale : Math.min(scale, boxWidth / widthAtOne);
    }

    public static float fitScale(float scale, float widthAtOne, float heightAtOne, float boxWidth, float boxHeight) {
        float s = fitScale(scale, widthAtOne, boxWidth);
        return heightAtOne <= 0.0F ? s : Math.min(s, boxHeight / heightAtOne);
    }

    /**
     * Size of a stretch word: fitted on its normal width (with the pop overshoot), and on its fully
     * stretched width against the whole box (no overshoot), so a long stretch does not shrink the word
     * for its whole life.
     */
    public static float stretchFitScale(float scale, float restW, float fullW, float h, float tiltDeg, float boxW, float boxH) {
        float[] rest = extent(restW, h, tiltDeg);
        float s = fitScale(scale, 2.0F * rest[0], 2.0F * rest[1] / 1.35F, boxW, boxH);
        float[] full = extent(fullW, h, tiltDeg);
        return fitScale(s, 2.0F * full[0] / 1.35F, boxW);
    }

    public static float[] extent(float w, float h, float tiltDeg) {
        double r = Math.toRadians(tiltDeg);
        double c = Math.abs(Math.cos(r));
        double s = Math.abs(Math.sin(r));
        return new float[]{(float)((w / 2.0F * c + h / 2.0F * s) * 1.35F), (float)((w / 2.0F * s + h / 2.0F * c) * 1.35F)};
    }

    public static float clampCentre(float centre, float half, float halfBox) {
        float limit = halfBox - half;
        return limit <= 0.0F ? 0.0F : Math.clamp(centre, -limit, limit);
    }
}

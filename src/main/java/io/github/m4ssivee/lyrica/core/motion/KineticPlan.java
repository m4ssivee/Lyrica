package io.github.m4ssivee.lyrica.core.motion;

import java.util.SplittableRandom;

public final class KineticPlan {
    private KineticPlan() {
    }

    public static KineticPlan.Slot[] of(String[] words, long[] startMs, long[] endMs, int lineSeed) {
        int n = words == null ? 0 : words.length;
        KineticPlan.Slot[] out = new KineticPlan.Slot[n];
        if (n == 0) {
            return out;
        }

        long[] dur = new long[n];
        boolean timed = startMs != null && endMs != null && startMs.length == n && endMs.length == n;

        for (int i = 0; i < n; i++) {
            dur[i] = timed ? Math.max(endMs[i] - startMs[i], 1L) : 1000L;
        }

        long median = Stretch.median(dur);
        SplittableRandom rnd = new SplittableRandom(lineSeed);

        for (int i = 0; i < n; i++) {
            double r = median > 0L ? (double)dur[i] / median : 1.0;
            float scale = (float)Math.min(2.2, 1.0 + 1.2 * r / (r + 1.5));
            float tilt = (float)(rnd.nextDouble() * 12.0 - 6.0);
            float x = 0.0F;
            float y = 0.0F;
            boolean ok = false;

            for (int tries = 0; tries < 24 && !ok; tries++) {
                x = (float)(rnd.nextDouble() * 1.8 - 0.9);
                y = (float)(rnd.nextDouble() * 1.6 - 0.8);
                ok = i == 0 || apart(out[i - 1], x, y);
            }

            if (!ok) {
                x = out[i - 1].x() > 0.0F ? -0.8F : 0.8F;
            }

            out[i] = new KineticPlan.Slot(x, y, scale, tilt);
        }

        return out;
    }

    private static boolean apart(KineticPlan.Slot p, float x, float y) {
        return Math.abs(x - p.x()) >= 0.35F || Math.abs(y - p.y()) >= 0.5F;
    }

    public record Slot(float x, float y, float scale, float tiltDeg) {
    }
}

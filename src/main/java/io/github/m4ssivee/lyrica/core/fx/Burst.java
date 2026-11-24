package io.github.m4ssivee.lyrica.core.fx;

import java.util.SplittableRandom;

public final class Burst {
    private static final float FADE_IN_MS = 120.0F;
    private static final float END_MS = 700.0F;

    private Burst() {
    }

    public static Burst.Spark[] sparks(int lineSeed, int count) {
        Burst.Spark[] out = new Burst.Spark[Math.max(0, count)];
        SplittableRandom r = new SplittableRandom(lineSeed * -7046029254386353131L + 12345L);
        double slot = 360.0 / Math.max(1, out.length);
        double offset = r.nextDouble() * slot;

        for (int i = 0; i < out.length; i++) {
            double a = offset + (i + (r.nextDouble() - 0.5) * 0.6) * slot;
            a = (a % 360.0 + 360.0) % 360.0;
            float angle = (float)a;
            if (angle >= 360.0F) {
                angle = 0.0F;
            }

            out[i] = new Burst.Spark(angle, 0.6F + (float)r.nextDouble(), 0.12F + 0.12F * (float)r.nextDouble(), (float)(r.nextDouble() * 200.0));
        }

        return out;
    }

    public static float alpha(long msSinceStart, Burst.Spark s) {
        if ((float)msSinceStart >= 700.0F) {
            return 0.0F;
        }

        float t = (float)msSinceStart - s.delayMs();
        if (t <= 0.0F) {
            return 0.0F;
        }

        if (t < 120.0F) {
            return t / 120.0F;
        }

        float peakEnd = s.delayMs() + 120.0F;
        return Math.clamp(1.0F - ((float)msSinceStart - peakEnd) / (700.0F - peakEnd), 0.0F, 1.0F);
    }

    public record Spark(float angleDeg, float distance, float size, float delayMs) {
    }
}

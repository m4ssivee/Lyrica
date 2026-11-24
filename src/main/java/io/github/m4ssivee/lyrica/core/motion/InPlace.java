package io.github.m4ssivee.lyrica.core.motion;

import io.github.m4ssivee.lyrica.core.Easing;

public final class InPlace {
    public static final long WORD_IN_MS = 240L;
    public static final float MAX_SHIFT = 0.15F;
    public static final float MAX_SCALE = 1.08F;
    public static final float MAX_TILT = 4.0F;
    private static final float FROM_SCALE = 0.85F;
    private static final Pose HIDDEN = new Pose(0.0F, 0.0F, 0.85F, 0.85F, 0.0F, 0.0F, 0.0F);

    private InPlace() {
    }

    public static Pose wordIn(Entrance e, long sinceMs, int lineSeed) {
        if (sinceMs < 0L) {
            return HIDDEN;
        }

        if (sinceMs >= 240L) {
            return Pose.REST;
        }

        float t = (float)sinceMs / 240.0F;
        Entrance kind = LineMotion.pick(e, lineSeed);

        return switch (kind) {
            case POP, FLIP, TYPE -> clamp(LineMotion.entrance(kind, t, 0, 1, lineSeed));
            default -> {
                float a = (float)Easing.easeOutCubic(t);
                float s = 0.85F + 0.14999998F * a;
                yield new Pose(0.0F, 0.0F, s, s, a, 0.0F, 1.0F);
            }
        };
    }

    public static Pose wordOut(Exit x, float t, int word, int words, int lineSeed) {
        if (!(t > 0.0F)) {
            return Pose.REST;
        }

        Pose p = clamp(LineMotion.exit(x, t, word, words, lineSeed));
        return t >= 1.0F ? new Pose(p.dx(), p.dy(), p.scaleX(), p.scaleY(), 0.0F, p.tiltDeg(), p.reveal()) : p;
    }

    private static Pose clamp(Pose p) {
        return p == Pose.REST
            ? p
            : new Pose(
                0.0F,
                Math.clamp(p.dy(), -0.15F, 0.15F),
                Math.min(p.scaleX(), 1.08F),
                Math.min(p.scaleY(), 1.08F),
                p.alpha(),
                Math.clamp(p.tiltDeg(), -4.0F, 4.0F),
                p.reveal()
            );
    }
}

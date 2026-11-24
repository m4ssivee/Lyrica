package io.github.m4ssivee.lyrica.core.motion;

public final class Durations {
    public static final int MIN_ENTRANCE_MS = 300;
    public static final int MIN_EXIT_MS = 250;

    private Durations() {
    }

    public static int entranceMs(Speed s, long lineDurationMs) {
        return ms(s, lineDurationMs, 0.2, 420, 900, 900, 380, 300);
    }

    public static int exitMs(Speed s, long lineDurationMs) {
        return ms(s, lineDurationMs, 0.15, 400, 700, 750, 320, 250);
    }

    public static float chorusFactor() {
        return 1.25F;
    }

    private static int ms(Speed speed, long lineDurationMs, double share, int lo, int hi, int calm, int snappy, int floor) {
        long line = lineDurationMs > 0L ? lineDurationMs : 3000L;

        long value = switch (speed == null ? Speed.FOLLOW : speed) {
            case CALM -> calm;
            case SNAPPY -> snappy;
            default -> Math.clamp(Math.round(line * share), lo, hi);
        };
        long cap = Math.max(floor, (long)Math.floor(line * 0.6));
        return (int)Math.max(Math.min(value, cap), floor);
    }
}

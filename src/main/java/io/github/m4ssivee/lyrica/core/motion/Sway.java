package io.github.m4ssivee.lyrica.core.motion;

public final class Sway {
    private Sway() {
    }

    public static float dx(int level, long timeMs, int lineSeed) {
        return wave(level, timeMs, lineSeed, 1.0, 0);
    }

    public static float dy(int level, long timeMs, int lineSeed) {
        return wave(level, timeMs, lineSeed, 1.3, 1);
    }

    private static float wave(int level, long timeMs, int seed, double periodScale, int axis) {
        if (level <= 0) {
            return 0.0F;
        }

        boolean lively = level >= 2;
        double amp = lively ? 0.08 : 0.03;
        double period = (lively ? 3200.0 : 5000.0) * periodScale;
        int h = (seed + axis * 1663821227) * -1640531535;
        h ^= h >>> 16;
        double phase = (h & 65535) / 65536.0 * Math.PI * 2.0;
        return (float)(amp * Math.sin((Math.PI * 2) * timeMs / period + phase));
    }
}

package io.github.m4ssivee.lyrica.core.scene;

public final class SkyPlace {
    public static final double CLEARANCE = 1.5;
    public static final float MIN_BLOCKS = 4.0F;
    public static final double ABOVE_GROUND = 1.0;
    private static final double CAP_AT_18 = 1.0;

    private SkyPlace() {
    }

    public static float distance(int wanted, boolean moveCloser, double freeBlocks) {
        float w = Math.max(1, wanted);
        if (moveCloser && freeBlocks < Double.MAX_VALUE && !Double.isNaN(freeBlocks)) {
            double d = Math.min(w, freeBlocks - 1.5);
            return (float)Math.max(Math.min(4.0F, w), d);
        } else {
            return w;
        }
    }

    public static double raise(double spotY, double bottomBelow, double groundY) {
        return Double.isNaN(groundY) ? spotY : Math.max(spotY, groundY + 1.0 + Math.max(0.0, bottomBelow));
    }

    public static float scale(float placed, int wanted) {
        return Math.max(1, wanted) <= 0 ? 1.0F : placed / Math.max(1, wanted);
    }

    public static double halfWidth(int letters, double distance, int sizePercent) {
        double cap = 1.0 * distance / 18.0 * Math.max(1, sizePercent) / 100.0;
        return Math.min(11.0 * distance / 18.0, Math.max(1, letters) * 0.55 * cap / 2.0);
    }

    public static double bottomBelow(double distance, int sizePercent) {
        return 0.75 * distance / 18.0 * Math.max(1, sizePercent) / 100.0;
    }
}

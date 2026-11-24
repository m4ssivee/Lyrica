package io.github.m4ssivee.lyrica.core.scene;

public final class SkyPlace {
    public static final float MIN_BLOCKS = 4.0F;
    public static final double ABOVE_GROUND = 1.0;
    private static final double CAP_AT_18 = 1.0;

    private SkyPlace() {
    }

    /** Candidate distances for an 18-block line; scaled to the wanted distance. */
    private static final float[] STEPS_AT_18 = {18.0F, 14.0F, 11.0F, 8.0F, 6.0F, 4.0F};
    /** An obstacle nearer than this share of the wanted distance makes the line sit in front of it. */
    public static final double NEAR_FIRST = 0.6;
    /** How far in front of a near obstacle the line keeps. */
    public static final double NEAR_GAP = 1.0;

    /** Distances to try, farthest first: the wanted one, scaled steps down, and the 4-block minimum. */
    public static float[] candidates(int wanted) {
        float w = Math.max(1, wanted);
        float floor = Math.min(MIN_BLOCKS, w);
        float[] out = new float[STEPS_AT_18.length + 1];
        int n = 0;
        for (float step : STEPS_AT_18) {
            float c = Math.max(floor, Math.round(step * w / 18.0F * 10.0F) / 10.0F);
            if (n == 0 || c < out[n - 1]) {
                out[n++] = c;
            }
        }
        if (out[n - 1] > floor) {
            out[n++] = floor;
        }
        return java.util.Arrays.copyOf(out, n);
    }

    /**
     * The 3x3 sample points (corners, edge midpoints, centre) of the line's rectangle at distance d,
     * in view space (x right, y up, z forward; eye at the origin, no pitch). lift = the line's height
     * above the view ray at the wanted distance. Everything scales with d, so the points at a nearer
     * distance lie on the same rays from the eye as the points at the wanted distance.
     * Index = row * 3 + column, row 0 = bottom, column 0 = left; index 4 is the centre.
     */
    public static double[][] grid(double d, int wanted, double lift, int letters, int sizePercent) {
        double half = halfWidth(letters, d, sizePercent);
        double halfH = bottomBelow(d, sizePercent);
        double up = lift * d / Math.max(1, wanted);
        double[][] pts = new double[9][];
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                pts[row * 3 + col] = new double[] {(col - 1) * half, up + (row - 1) * halfH, d};
            }
        }
        return pts;
    }

    /**
     * Picks the line's distance from the 9 rays cast to its rectangle at the wanted distance.
     * reach[i] = how deep (in blocks along the view) ray i stays free; +inf if it reaches its point.
     * A candidate's own (smaller) rectangle lies on the same rays, so it is clear when every
     * ray reaches at least that deep.
     */
    public static float choose(int wanted, boolean moveCloser, double[] reach) {
        int w = Math.max(1, wanted);
        if (!moveCloser || reach == null || reach.length == 0) {
            return w;
        }
        double nearest = Double.POSITIVE_INFINITY;
        for (double r : reach) {
            nearest = Math.min(nearest, Double.isNaN(r) ? Double.POSITIVE_INFINITY : r);
        }
        float[] cands = candidates(w);
        boolean[] clear = new boolean[cands.length];
        for (int c = 0; c < cands.length; c++) {
            clear[c] = nearest >= cands[c];
        }
        return pick(w, cands, clear, nearest);
    }

    /**
     * Farthest clear candidate; with an obstacle nearer than 60% of the wanted distance, only
     * candidates in front of it count, so the line sits before the wall or trees, not in a gap
     * behind them. Nothing clear: the 4-block minimum.
     */
    public static float pick(int wanted, float[] cands, boolean[] clear, double nearest) {
        int w = Math.max(1, wanted);
        boolean near = nearest < NEAR_FIRST * w;
        for (int c = 0; c < cands.length; c++) {
            if (clear[c] && (!near || cands[c] <= nearest - NEAR_GAP)) {
                return cands[c];
            }
        }
        return Math.min(MIN_BLOCKS, w);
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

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

    /** Columns of sample rays across a line half-width wide: about one every 1.5 blocks, 3 to 15. */
    public static int columns(double half) {
        return (int)Math.max(3L, Math.min(15L, (long)Math.ceil(2.0 * half / 1.5) + 1L));
    }

    /**
     * The 3-row sample points (row 0 = bottom) of the line's rectangle at distance d, in view space
     * (x right, y up, z forward; eye at the origin, no pitch). The column count grows with the line's
     * width so thin obstacles (trunks, posts) cannot slip between two rays. lift = the line's height
     * above the view ray at the wanted distance. Everything scales with d, so the points at a nearer
     * distance lie on the same rays from the eye as the points at the wanted distance.
     * Index = row * cols + column, column 0 = left.
     */
    public static double[][] grid(double d, int wanted, double lift, int letters, int sizePercent) {
        double half = halfWidth(letters, d, sizePercent);
        double halfH = bottomBelow(d, sizePercent);
        double up = lift * d / Math.max(1, wanted);
        int cols = columns(halfWidth(letters, Math.max(1, wanted), sizePercent));
        double[][] pts = new double[3 * cols][];
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < cols; col++) {
                double fx = cols == 1 ? 0.0 : 2.0 * col / (cols - 1) - 1.0;
                pts[row * cols + col] = new double[] {fx * half, up + (row - 1) * halfH, d};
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

    /** The line's bottom never comes nearer the floor than this. */
    public static final double FLOOR_GAP = 0.5;
    /** The line's top keeps this far under a ceiling. */
    public static final double CEIL_GAP = 0.1;
    /** A line that fits nowhere shrinks down to this share of its size. */
    public static final float MIN_SHRINK = 0.6F;
    /** ... and sits at eye height this near (the nearest clear distance from here on). */
    public static final float SHRUNK_DISTANCE = 3.0F;
    /** A wrapped line's extra rows sit above its first: one row step in capital heights. */
    public static final double ROW_STEP_CAPS = 1.65;

    /** Rows a sky line of this many letters wraps to (Stage wraps at 22 blocks per 18 of distance), 1 to 3. */
    public static int rows(int letters, int sizePercent) {
        double width = Math.max(1, letters) * 0.55 * Math.max(1, sizePercent) / 100.0;
        return (int)Math.max(1L, Math.min(3L, (long)Math.ceil(width / 22.0 - 1.0E-9)));
    }

    /** Height of the rows above the first one, at distance d. */
    public static double extraAbove(double d, int sizePercent, int rows) {
        return Math.max(0, rows - 1) * ROW_STEP_CAPS * d / 18.0 * Math.max(1, sizePercent) / 100.0;
    }

    /** Degrees kept between the line and the edge of the view. */
    public static final double VIEW_MARGIN = 2.0;

    /** The camera: eye height, pitch (degrees, + = down, as Minecraft) and half the vertical FOV. */
    public record View(double eyeY, float pitchDeg, double halfFovDeg) {
    }

    /** The space above the line's spot: floor (top of the ground) and ceiling (underside); NaN = none. */
    public record Column(double floor, double ceil) {
        public static final Column OPEN = new Column(Double.NaN, Double.NaN);
    }

    /** Where the line goes: distance, centre height, extra size factor (1 = none). */
    public record Fit(float distance, double y, float shrink, boolean shrunk) {
    }

    private static final int OK = 0;
    private static final int OUT_OF_VIEW = 1;
    private static final int NO_ROOM = 2;

    private static double clampedPitch(View v) {
        return Math.toRadians(Math.max(-StageSpot.MAX_PITCH, Math.min(StageSpot.MAX_PITCH, v.pitchDeg())));
    }

    /** The line's centre height before any floor/ceiling rule, as StageSpot puts it. */
    public static double spotY(View v, double d, int wanted, double height) {
        return v.eyeY() - Math.sin(clampedPitch(v)) * d + height * d / Math.max(1, wanted);
    }

    /** {y, status}: the line at distance d between the column's floor and ceiling, inside the view if it can be. */
    private static double[] vertical(View v, double d, int wanted, double height, int sizePercent, int rows, float shrink, Column col) {
        double h = bottomBelow(d, sizePercent) * shrink;
        double up = extraAbove(d, sizePercent, rows) * shrink;
        double f = col.floor();
        double c = col.ceil();
        double lo = Double.isNaN(f) ? Double.NEGATIVE_INFINITY : f + FLOOR_GAP + h;
        double hi = Double.isNaN(c) ? Double.POSITIVE_INFINITY : c - CEIL_GAP - h - up;
        double y0 = spotY(v, d, wanted, height);
        if (lo > hi) {
            return new double[] {Math.min(y0, Double.isNaN(c) ? y0 : hi), NO_ROOM};
        }
        double want = Double.isNaN(f) ? y0 : Math.max(y0, f + 1.0 + h);
        want = Math.max(lo, Math.min(want, hi));
        double flat = Math.cos(clampedPitch(v)) * d;
        double look = -v.pitchDeg();
        double top = Math.min(89.0, look + v.halfFovDeg() - VIEW_MARGIN);
        double bottom = Math.max(-89.0, look - v.halfFovDeg() + VIEW_MARGIN);
        double vMax = v.eyeY() + flat * Math.tan(Math.toRadians(top)) - h - up;
        double vMin = v.eyeY() + flat * Math.tan(Math.toRadians(bottom)) + h;
        if (want >= vMin && want <= vMax) {
            return new double[] {want, OK};
        }
        if (want > vMax) {
            // lifted out of the top of the view: the lowest height above the floor that is still in view
            double y = Math.max(lo, vMin);
            return y <= Math.min(hi, vMax) ? new double[] {y, OK} : new double[] {want, OUT_OF_VIEW};
        }
        double y = Math.max(lo, vMin);
        return y <= Math.min(hi, vMax) ? new double[] {y, OK} : new double[] {want, OUT_OF_VIEW};
    }

    private static double shrinkFor(double d, int sizePercent, int rows, Column col) {
        if (Double.isNaN(col.floor()) || Double.isNaN(col.ceil())) {
            return 1.0;
        }
        double room = col.ceil() - CEIL_GAP - (col.floor() + FLOOR_GAP);
        double need = 2.0 * bottomBelow(d, sizePercent) + extraAbove(d, sizePercent, rows);
        return Math.max(MIN_SHRINK, Math.min(1.0, room / Math.max(1.0E-6, need)));
    }

    private static double eyeLevel(View v, double d, int sizePercent, int rows, float shrink, Column col) {
        double h = bottomBelow(d, sizePercent) * shrink;
        double up = extraAbove(d, sizePercent, rows) * shrink;
        double y = v.eyeY();
        if (!Double.isNaN(col.floor())) {
            y = Math.max(y, col.floor() + FLOOR_GAP + h);
        }
        if (!Double.isNaN(col.ceil())) {
            y = Math.min(y, col.ceil() - CEIL_GAP - h - up);
        }
        return y;
    }

    /**
     * Height of a line already given its distance and column (per frame, from the probe's cache).
     * shrunk = the line was put at eye height because it fits nowhere at full size.
     */
    public static double settle(View v, float d, int wanted, double height, int sizePercent, float shrink, Column col, boolean shrunk) {
        return settle(v, d, wanted, height, sizePercent, 1, shrink, col, shrunk);
    }

    public static double settle(View v, float d, int wanted, double height, int sizePercent, int rows, float shrink, Column col, boolean shrunk) {
        return shrunk ? eyeLevel(v, d, sizePercent, rows, shrink, col) : vertical(v, d, wanted, height, sizePercent, rows, shrink, col)[0];
    }

    /**
     * Distance, height and size of a sky line. cands/clear/nearest = the obstacle rays (see pick);
     * cols[c] = floor and ceiling above candidate c's spot; clearShrunk/shrunkCol = the same at
     * SHRUNK_DISTANCE. Never above the ceiling of the space the player is in; a lifted line stays in
     * view, coming nearer if it must; a line that fits nowhere shrinks (to 60%) and sits at eye height
     * at the nearest clear distance from 3 blocks.
     */
    public static Fit solve(View v, int wanted, double height, int sizePercent, float[] cands, boolean[] clear, double nearest,
                            Column[] cols, boolean clearShrunk, Column shrunkCol) {
        return solve(v, wanted, height, sizePercent, 1, cands, clear, nearest, cols, clearShrunk, shrunkCol);
    }

    /** rows = how many rows the line wraps to (they stack upward from the first). */
    public static Fit solve(View v, int wanted, double height, int sizePercent, int rows, float[] cands, boolean[] clear, double nearest,
                            Column[] cols, boolean clearShrunk, Column shrunkCol) {
        int w = Math.max(1, wanted);
        float first = pick(w, cands, clear, nearest);
        int start = cands.length - 1;
        for (int c = 0; c < cands.length; c++) {
            if (cands[c] == first) {
                start = c;
                break;
            }
        }
        int roomy = -1;
        double roomyY = Double.NaN;
        for (int c = start; c < cands.length; c++) {
            if (c != start && !clear[c]) {
                continue;
            }
            double[] r = vertical(v, cands[c], w, height, sizePercent, rows, 1.0F, cols[c]);
            if (r[1] == OK) {
                return new Fit(cands[c], r[0], 1.0F, false);
            }
            if (r[1] == OUT_OF_VIEW && roomy < 0) {
                roomy = c;
                roomyY = r[0];
            }
        }
        float three = Math.min(SHRUNK_DISTANCE, w);
        if (clearShrunk && three < cands[cands.length - 1]) {
            double[] r = vertical(v, three, w, height, sizePercent, rows, 1.0F, shrunkCol);
            if (r[1] == OK) {
                return new Fit(three, r[0], 1.0F, false);
            }
        }
        if (roomy >= 0) {
            return new Fit(cands[roomy], roomyY, 1.0F, false);
        }
        // fits nowhere: shrink and sit at eye height at the nearest clear distance from 3 blocks
        float d = three;
        Column col = shrunkCol;
        if (!clearShrunk) {
            for (int c = cands.length - 1; c >= 0; c--) {
                if (clear[c] && cands[c] >= three) {
                    d = cands[c];
                    col = cols[c];
                    break;
                }
            }
        }
        float s = (float)shrinkFor(d, sizePercent, rows, col);
        return new Fit(d, eyeLevel(v, d, sizePercent, rows, s, col), s, true);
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

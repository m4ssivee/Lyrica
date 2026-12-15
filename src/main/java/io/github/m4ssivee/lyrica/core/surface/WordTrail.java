package io.github.m4ssivee.lyrica.core.surface;

import java.util.Arrays;

public final class WordTrail {
    static final float MARGIN = 0.25F;
    public static final double FLOOR_SPEED = 2.0;
    private static final double MAX_ANGLE_COS = Math.cos(Math.toRadians(55.0));
    private static final double MIN_AHEAD = 0.5;
    private static final float EPS = 1.0E-4F;
    static final double UNDERFOOT_BLOCKS = 3.0;

    private WordTrail() {
    }

    public static boolean inView(double eyeX, double eyeZ, float yawDeg, double x, double z) {
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double dx = x - eyeX;
        double dz = z - eyeZ;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-6) {
            return false;
        }

        double ahead = dx * fx + dz * fz;
        return ahead >= 0.5 && ahead / len >= MAX_ANGLE_COS;
    }

    public static boolean underfoot(Canvas c, double eyeX, double eyeY, double eyeZ) {
        if (c.side() != Side.UP) {
            return false;
        } else {
            double above = eyeY - c.centerY();
            if (!(above < 0.0) && !(above > 3.0)) {
                double ox = Math.max(0.0, Math.max(c.u0() - eyeX, eyeX - (c.u0() + c.w())));
                double oz = Math.max(0.0, Math.max(c.v0() - eyeZ, eyeZ - (c.v0() + c.h())));
                return ox * ox + oz * oz <= 9.0;
            } else {
                return false;
            }
        }
    }

    public static boolean prefersFloor(double speedBlocksPerSecond) {
        return speedBlocksPerSecond > 2.0;
    }

    public static int[] order(int[] scores, boolean[] floor, boolean preferFloor, int max) {
        int n = Math.min(scores.length, floor.length);
        int[] out = new int[Math.min(Math.max(0, max), n)];
        boolean[] taken = new boolean[n];
        int k = 0;

        while (k < out.length) {
            int pick = -1;

            for (int i = 0; i < n; i++) {
                if (!taken[i] && scores[i] > 0 && (pick < 0 || better(i, pick, scores, floor, preferFloor))) {
                    pick = i;
                }
            }

            if (pick < 0) {
                break;
            }

            taken[pick] = true;
            out[k++] = pick;
        }

        return Arrays.copyOf(out, k);
    }

    private static boolean better(int a, int b, int[] scores, boolean[] floor, boolean preferFloor) {
        return preferFloor && floor[a] != floor[b] ? floor[a] : scores[a] > scores[b];
    }

    /** Sideways shift that centres the words written so far on their row's final width; 0 when complete. */
    public static float revealShift(float rowEnd, float revealedRight) {
        return Math.max(0.0F, (rowEnd - revealedRight) / 2.0F);
    }

    public static final class Run {
        final float halfW;
        final float halfH;
        final float k;
        final float left;
        final float rowW;
        final float top;
        final float rowStep;
        final float size;
        final float space;
        final int maxRows;
        private float cursor;
        private int row;
        private boolean empty = true;
        private int pendingRow;
        private float pendingEnd;

        private Run(float halfW, float halfH, float k, float left, float rowW, float top, float rowStep, float size, float space, int maxRows) {
            this.halfW = halfW;
            this.halfH = halfH;
            this.k = k;
            this.left = left;
            this.rowW = rowW;
            this.top = top;
            this.rowStep = rowStep;
            this.size = size;
            this.space = space;
            this.maxRows = maxRows;
        }

        public static WordTrail.Run start(
            float areaW, float areaH, float k, float widestU, int rows, float rowStepU, float sizeU, float spaceU, float wantX, float wantY, int maxRows
        ) {
            float blockW = widestU * k;
            float blockH = ((Math.max(1, rows) - 1) * rowStepU + sizeU) * k;
            float freeX = Math.max(0.0F, (areaW - 0.5F - blockW) / 2.0F);
            float freeY = Math.max(0.0F, (areaH - 0.5F - blockH) / 2.0F);
            float cx = Math.clamp(wantX, -freeX, freeX);
            float cy = Math.clamp(wantY, -freeY, freeY);
            return new WordTrail.Run(
                areaW / 2.0F, areaH / 2.0F, k, cx - blockW / 2.0F, blockW, cy + blockH / 2.0F, rowStepU * k, sizeU * k, spaceU * k, maxRows
            );
        }

        public boolean next(float widthU, float[] out) {
            if (!this.peek(widthU, out)) {
                return false;
            }

            this.commit();
            return true;
        }

        public boolean peek(float widthU, float[] out) {
            float w = widthU * this.k;
            int r = this.row;
            float x = this.empty ? this.left : this.cursor + this.space;
            if (!this.empty && x + w > this.left + this.rowW + 1.0E-4F) {
                r++;
                x = this.left;
            }

            if (r < this.maxRows && !(x + w > this.halfW - 0.25F + 1.0E-4F) && !(x < -this.halfW + 0.25F - 1.0E-4F)) {
                float y = this.top - r * this.rowStep - this.size / 2.0F;
                if (y - this.size / 2.0F < -this.halfH + 0.25F - 1.0E-4F) {
                    return false;
                }

                this.pendingRow = r;
                this.pendingEnd = x + w;
                out[0] = x + w / 2.0F;
                out[1] = y;
                return true;
            } else {
                return false;
            }
        }

        public void commit() {
            this.row = this.pendingRow;
            this.cursor = this.pendingEnd;
            this.empty = false;
        }

        /**
         * Where the current row ends once the next words (widthsU from index from) are in, without
         * committing anything; the row's own end when no more word fits on it.
         */
        public float rowEnd(float[] widthsU, int from) {
            boolean e = this.empty;
            float cur = this.cursor;
            for (int j = Math.max(0, from); j < widthsU.length; j++) {
                float w = widthsU[j] * this.k;
                float x = e ? this.left : cur + this.space;
                if (!e && x + w > this.left + this.rowW + 1.0E-4F || x + w > this.halfW - 0.25F + 1.0E-4F) {
                    break;
                }
                cur = x + w;
                e = false;
            }
            return e ? this.left : cur;
        }

        public float blocksPerUnit() {
            return this.k;
        }

        public int row() {
            return this.row;
        }
    }
}

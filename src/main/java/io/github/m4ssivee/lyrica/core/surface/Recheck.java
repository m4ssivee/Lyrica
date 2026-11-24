package io.github.m4ssivee.lyrica.core.surface;

public final class Recheck {
    public static final int READS_PER_TICK = 600;
    public static final int SWEEP_MIN_READS = 200;
    public static final int MAX_READS = 400;
    public static final int IN_USE_TICKS = 10;
    public static final int SMALL_AREA = 60;
    public static final int LARGE_TICKS = 20;
    public static final int OTHER_FACES = 6;
    public static final int OTHERS_PER_TICK = 3;
    private int[] cursor = new int[0];
    private int turn;

    public void use(int canvases) {
        this.cursor = new int[canvases];
        this.turn = 0;
    }

    public static int coverTicks(int area) {
        int ticks = area <= 60 ? 10 : 20;
        int perTick = (area + ticks - 1) / ticks;
        if (perTick * 2 > 400) {
            ticks = (area + 200 - 1) / 200;
        }

        return ticks;
    }

    public int[] inUseFaces(int i, int area) {
        if (i >= 0 && i < this.cursor.length && area > 0) {
            int ticks = coverTicks(area);
            int phase = this.cursor[i] % ticks;
            this.cursor[i] = (phase + 1) % ticks;
            int n = phase < area ? (area - phase + ticks - 1) / ticks : 0;
            int[] out = new int[n];

            for (int k = 0; k < n; k++) {
                out[k] = phase + k * ticks;
            }

            return out;
        } else {
            return new int[0];
        }
    }

    public static int otherFaces(int readsLeft) {
        return Math.max(0, Math.min(6, readsLeft / 2));
    }

    public static int sweepReads(int recheckReads) {
        return Math.max(200, 600 - recheckReads);
    }

    public int nextFace(int i, int area) {
        if (i >= 0 && i < this.cursor.length && area > 0) {
            int f = this.cursor[i] % area;
            this.cursor[i] = (f + 1) % area;
            return f;
        } else {
            return -1;
        }
    }

    public int[] othersThisTick(int[] scores, int inUse, int count) {
        int n = scores.length;
        int others = n - (inUse >= 0 && inUse < n ? 1 : 0);
        int k = Math.min(count, others);
        int[] out = new int[k];
        if (k == 0) {
            return out;
        }

        boolean[] taken = new boolean[n];
        if (inUse >= 0 && inUse < n) {
            taken[inUse] = true;
        }

        int best = k == others ? k : k - 1;

        for (int j = 0; j < best; j++) {
            int pick = -1;

            for (int i = 0; i < n; i++) {
                if (!taken[i] && (pick < 0 || scores[i] > scores[pick])) {
                    pick = i;
                }
            }

            taken[pick] = true;
            out[j] = pick;
        }

        if (best < k) {
            for (int step = 0; step < n; step++) {
                int i = (this.turn + step) % n;
                if (!taken[i]) {
                    out[k - 1] = i;
                    this.turn = (i + 1) % n;
                    break;
                }
            }
        }

        return out;
    }

    public static void block(Canvas c, int f, int[] out) {
        int u = c.u0() + f % c.w();
        int v = c.v0() + f / c.w();
        switch (c.side()) {
            case NORTH:
            case SOUTH:
                out[0] = u;
                out[1] = v;
                out[2] = c.plane();
                break;
            case WEST:
            case EAST:
                out[0] = c.plane();
                out[1] = v;
                out[2] = u;
                break;
            default:
                out[0] = u;
                out[1] = c.plane();
                out[2] = v;
        }
    }
}

package io.github.m4ssivee.lyrica.core.surface;

public final class SweepPlan {
    public static final int STATES_PER_TICK = 600;
    public static final int CELLS_PER_TICK = 4096;
    public static final int BELOW = 5;
    public static final int ABOVE = 8;
    public static final double MOVE_BLOCKS = 3.0;
    public static final long AGAIN_MS = 2000L;
    private int ox;
    private int oy;
    private int oz;
    private int sx;
    private int sy;
    private int sz;
    private int size;
    private int cursor;
    private int reads;
    private int visits;
    private int maxReads = 600;

    public void start(int feetX, int feetY, int feetZ, int range) {
        this.ox = feetX - range;
        this.oy = feetY - 5;
        this.oz = feetZ - range;
        this.sx = 2 * range + 1;
        this.sy = 14;
        this.sz = 2 * range + 1;
        this.size = this.sx * this.sy * this.sz;
        this.cursor = 0;
    }

    public int ox() {
        return this.ox;
    }

    public int oy() {
        return this.oy;
    }

    public int oz() {
        return this.oz;
    }

    public int sx() {
        return this.sx;
    }

    public int sy() {
        return this.sy;
    }

    public int sz() {
        return this.sz;
    }

    public int size() {
        return this.size;
    }

    public int cursor() {
        return this.cursor;
    }

    public boolean done() {
        return this.cursor >= this.size;
    }

    public int index(int x, int y, int z) {
        int dx = x - this.ox;
        int dy = y - this.oy;
        int dz = z - this.oz;
        return dx >= 0 && dy >= 0 && dz >= 0 && dx < this.sx && dy < this.sy && dz < this.sz ? (dy * this.sz + dz) * this.sx + dx : -1;
    }

    public int x(int i) {
        return this.ox + i % this.sx;
    }

    public int z(int i) {
        return this.oz + i / this.sx % this.sz;
    }

    public int y(int i) {
        return this.oy + i / (this.sx * this.sz);
    }

    public void beginTick() {
        this.beginTick(600);
    }

    public void beginTick(int maxReads) {
        this.reads = 0;
        this.visits = 0;
        this.maxReads = Math.min(600, Math.max(0, maxReads));
    }

    public boolean canVisit() {
        return !this.done() && this.reads < this.maxReads && this.visits < 4096;
    }

    public void visited(boolean read) {
        this.cursor++;
        this.visits++;
        if (read) {
            this.reads++;
        }
    }

    public static boolean restart(boolean finished, double movedBlocks, long sinceFinishMs) {
        return finished && (movedBlocks > 3.0 || sinceFinishMs >= 2000L);
    }
}

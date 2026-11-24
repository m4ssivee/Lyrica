package io.github.m4ssivee.lyrica.core.surface;

public final class FaceGrid {
    private final Side side;
    private final int plane;
    private final int minU;
    private final int minV;
    private final int width;
    private final int height;
    private final boolean[] filled;
    private final int[] colors;

    public FaceGrid(Side side, int plane, int minU, int minV, int width, int height) {
        this.side = side;
        this.plane = plane;
        this.minU = minU;
        this.minV = minV;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        this.filled = new boolean[this.width * this.height];
        this.colors = new int[this.width * this.height];
    }

    public Side side() {
        return this.side;
    }

    public int plane() {
        return this.plane;
    }

    public int minU() {
        return this.minU;
    }

    public int minV() {
        return this.minV;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    private int index(int u, int v) {
        int du = u - this.minU;
        int dv = v - this.minV;
        return du >= 0 && dv >= 0 && du < this.width && dv < this.height ? dv * this.width + du : -1;
    }

    public void set(int u, int v, int argb) {
        int i = this.index(u, v);
        if (i >= 0) {
            this.filled[i] = true;
            this.colors[i] = argb;
        }
    }

    public boolean has(int u, int v) {
        int i = this.index(u, v);
        return i >= 0 && this.filled[i];
    }

    public float luminance(int u, int v) {
        return Contrast.luminance(this.color(u, v));
    }

    public int color(int u, int v) {
        int i = this.index(u, v);
        return i >= 0 && this.filled[i] ? this.colors[i] : 0;
    }
}

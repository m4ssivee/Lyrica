package io.github.m4ssivee.lyrica.core.surface;

public record Canvas(Side side, int plane, int u0, int v0, int w, int h, int avgColor, float minLum, float maxLum) {
    public Canvas(Side side, int plane, int u0, int v0, int w, int h, int avgColor) {
        this(side, plane, u0, v0, w, h, avgColor, Contrast.luminance(avgColor), Contrast.luminance(avgColor));
    }

    public int area() {
        return this.w * this.h;
    }

    private int surface() {
        return this.side.nx() + this.side.ny() + this.side.nz() > 0 ? this.plane + 1 : this.plane;
    }

    private double midU() {
        return this.u0 + this.w / 2.0;
    }

    private double midV() {
        return this.v0 + this.h / 2.0;
    }

    public double centerX() {
        return switch (this.side) {
            case NORTH, SOUTH, UP, DOWN -> this.midU();
            case WEST, EAST -> this.surface();
        };
    }

    public double centerY() {
        return switch (this.side) {
            case NORTH, SOUTH, WEST, EAST -> this.midV();
            case UP, DOWN -> this.surface();
        };
    }

    public double centerZ() {
        return switch (this.side) {
            case NORTH, SOUTH -> this.surface();
            case UP, DOWN -> this.midV();
            case WEST, EAST -> this.midU();
        };
    }
}

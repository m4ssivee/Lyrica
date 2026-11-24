package io.github.m4ssivee.lyrica.core.surface;

public enum Side {
    NORTH(0, 0, -1, Side.Kind.WALL),
    SOUTH(0, 0, 1, Side.Kind.WALL),
    WEST(-1, 0, 0, Side.Kind.WALL),
    EAST(1, 0, 0, Side.Kind.WALL),
    UP(0, 1, 0, Side.Kind.FLOOR),
    DOWN(0, -1, 0, Side.Kind.CEILING);

    private final int nx;
    private final int ny;
    private final int nz;
    private final Side.Kind kind;

    Side(int nx, int ny, int nz, Side.Kind kind) {
        this.nx = nx;
        this.ny = ny;
        this.nz = nz;
        this.kind = kind;
    }

    public int nx() {
        return this.nx;
    }

    public int ny() {
        return this.ny;
    }

    public int nz() {
        return this.nz;
    }

    public Side.Kind kind() {
        return this.kind;
    }

    public enum Kind {
        WALL,
        FLOOR,
        CEILING;
    }
}

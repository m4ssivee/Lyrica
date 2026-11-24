package io.github.m4ssivee.lyrica.core.surface;

public record FaceAxes(int rx, int ry, int rz, int ux, int uy, int uz) {
    public static FaceAxes of(Side side, float yawDeg) {
        int ux = 0;
        int uy = 1;
        int uz = 0;
        if (side.kind() != Side.Kind.WALL) {
            double yaw = Math.toRadians(yawDeg);
            double vx = -Math.sin(yaw);
            double vz = Math.cos(yaw);
            int ax = 0;
            int az = 0;
            if (Math.abs(vx) > Math.abs(vz)) {
                ax = vx > 0.0 ? 1 : -1;
            } else {
                az = vz > 0.0 ? 1 : -1;
            }

            int sign = side.kind() == Side.Kind.FLOOR ? 1 : -1;
            ux = ax * sign;
            uy = 0;
            uz = az * sign;
        }

        int nx = side.nx();
        int ny = side.ny();
        int nz = side.nz();
        return new FaceAxes(uy * nz - uz * ny, uz * nx - ux * nz, ux * ny - uy * nx, ux, uy, uz);
    }

    public boolean alongU(Side side) {
        return switch (side) {
            case NORTH, SOUTH, UP, DOWN -> this.rx != 0;
            case WEST, EAST -> this.rz != 0;
        };
    }

    public Canvas reading(Canvas c) {
        return this.alongU(c.side()) ? c : new Canvas(c.side(), c.plane(), c.v0(), c.u0(), c.h(), c.w(), c.avgColor());
    }
}

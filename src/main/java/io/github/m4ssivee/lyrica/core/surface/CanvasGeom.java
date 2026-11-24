package io.github.m4ssivee.lyrica.core.surface;

public final class CanvasGeom {
    public static final double SAMPLE_OFFSET = 0.05;
    private static final double INSET = 0.5;

    private CanvasGeom() {
    }

    public static void point(Canvas c, double u, double v, double off, double[] out, int at) {
        Side s = c.side();
        int pos = s.nx() + s.ny() + s.nz() > 0 ? 1 : 0;
        double surface = c.plane() + pos;
        double x;
        double y;
        double z;
        switch (s) {
            case NORTH:
            case SOUTH:
                x = u;
                y = v;
                z = surface;
                break;
            case WEST:
            case EAST:
                x = surface;
                y = v;
                z = u;
                break;
            default:
                x = u;
                y = surface;
                z = v;
        }

        out[at] = x + s.nx() * off;
        out[at + 1] = y + s.ny() * off;
        out[at + 2] = z + s.nz() * off;
    }

    public static void center(Canvas c, double off, double[] out) {
        point(c, c.u0() + c.w() / 2.0, c.v0() + c.h() / 2.0, off, out, 0);
    }

    public static double[] samples(Canvas c) {
        double[] out = new double[15];
        center(c, 0.05, out);
        double iu = Math.min(0.5, c.w() / 4.0);
        double iv = Math.min(0.5, c.h() / 4.0);
        double u0 = c.u0() + iu;
        double u1 = c.u0() + c.w() - iu;
        double v0 = c.v0() + iv;
        double v1 = c.v0() + c.h() - iv;
        point(c, u0, v0, 0.05, out, 3);
        point(c, u1, v0, 0.05, out, 6);
        point(c, u0, v1, 0.05, out, 9);
        point(c, u1, v1, 0.05, out, 12);
        return out;
    }
}

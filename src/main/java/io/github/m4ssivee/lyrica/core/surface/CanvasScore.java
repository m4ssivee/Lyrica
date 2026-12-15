package io.github.m4ssivee.lyrica.core.surface;

public final class CanvasScore {
    private static final double MIN_VISIBLE = 1.0;
    private static final double FULL_SIZE_FACES = 40.0;
    private static final double MIN_IN_VIEW_COS = Math.cos(Math.toRadians(55.0));
    private static final double ON_SCREEN_COS = Math.cos(Math.toRadians(40.0));
    public static final double NEAR_BLOCKS = 3.0;

    private CanvasScore() {
    }

    public static int score(Canvas c, double eyeX, double eyeY, double eyeZ, float yawDeg, float pitchDeg, double visibleFraction, int range) {
        if (!(visibleFraction >= 1.0)) {
            return 0;
        }

        double dx = eyeX - c.centerX();
        double dy = eyeY - c.centerY();
        double dz = eyeZ - c.centerZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!(dist < 1.0E-6) && !(dist > range)) {
            double facing = (dx * c.side().nx() + dy * c.side().ny() + dz * c.side().nz()) / dist;
            if (facing <= 0.0) {
                return 0;
            }

            if (!inCone(c, eyeX, eyeY, eyeZ, yawDeg, pitchDeg)) {
                return 0;
            }

            double size = Math.min(1.0, c.area() / 40.0);
            double distScore;
            if (dist < 4.0) {
                distScore = dist / 4.0;
            } else if (dist <= 10.0) {
                distScore = 1.0;
            } else {
                distScore = range > 10 ? Math.max(0.0, 1.0 - (dist - 10.0) / (range - 10)) : 1.0;
            }

            double inView = Math.max(0.0, viewCos(c, eyeX, eyeY, eyeZ, yawDeg, pitchDeg));
            // where the player looks counts most, so lines follow the view instead of one big wall
            double total = 25.0 * size + 15.0 * facing + 20.0 * distScore + 40.0 * inView;
            int s = (int)Math.round(total * visibleFraction);
            return Math.max(0, Math.min(100, s));
        } else {
            return 0;
        }
    }

    public static boolean inCone(Canvas c, double eyeX, double eyeY, double eyeZ, float yawDeg, float pitchDeg) {
        return near(c, eyeX, eyeY, eyeZ, yawDeg) || viewCos(c, eyeX, eyeY, eyeZ, yawDeg, pitchDeg) >= MIN_IN_VIEW_COS;
    }

    /** Roughly inside the screen, not just at the edge of the side view. */
    public static boolean onScreen(Canvas c, double eyeX, double eyeY, double eyeZ, float yawDeg, float pitchDeg) {
        return viewCos(c, eyeX, eyeY, eyeZ, yawDeg, pitchDeg) >= ON_SCREEN_COS;
    }

    private static boolean near(Canvas c, double eyeX, double eyeY, double eyeZ, float yawDeg) {
        if (c.side().kind() == Side.Kind.WALL) {
            return false;
        }

        double yaw = Math.toRadians(yawDeg);
        double ahead = (c.centerX() - eyeX) * -Math.sin(yaw) + (c.centerZ() - eyeZ) * Math.cos(yaw);
        return ahead >= 0.0 && distance(c, eyeX, eyeY, eyeZ) <= 3.0;
    }

    private static double viewCos(Canvas c, double eyeX, double eyeY, double eyeZ, float yawDeg, float pitchDeg) {
        double tx = c.centerX() - eyeX;
        double ty = c.centerY() - eyeY;
        double tz = c.centerZ() - eyeZ;
        double len = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (len < 1.0E-6) {
            return 1.0;
        }

        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        double vx = -Math.sin(yaw) * Math.cos(pitch);
        double vy = -Math.sin(pitch);
        double vz = Math.cos(yaw) * Math.cos(pitch);
        return (tx * vx + ty * vy + tz * vz) / len;
    }

    static double distance(Canvas c, double eyeX, double eyeY, double eyeZ) {
        double ox = Math.max(0.0, Math.max(c.u0() - eyeX, eyeX - (c.u0() + c.w())));
        double oz = Math.max(0.0, Math.max(c.v0() - eyeZ, eyeZ - (c.v0() + c.h())));
        double oy = eyeY - c.centerY();
        return Math.sqrt(ox * ox + oy * oy + oz * oz);
    }
}

package io.github.m4ssivee.lyrica.core.scene;

public final class StageSpot {
    public static final float MAX_PITCH = 25.0F;

    private StageSpot() {
    }

    public static StageSpot.Spot place(double eyeX, double eyeY, double eyeZ, float yawDeg, float pitchDeg, int distance, int heightBlocks) {
        return place(eyeX, eyeY, eyeZ, yawDeg, pitchDeg, (double)distance, (double)heightBlocks);
    }

    public static StageSpot.Spot place(double eyeX, double eyeY, double eyeZ, float yawDeg, float pitchDeg, double distance, double heightBlocks) {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(Math.max(-25.0F, Math.min(25.0F, pitchDeg)));
        double hx = -Math.sin(yaw);
        double hz = Math.cos(yaw);
        double flat = Math.cos(pitch) * distance;
        double x = eyeX + hx * flat;
        double y = eyeY - Math.sin(pitch) * distance + heightBlocks;
        double z = eyeZ + hz * flat;
        return new StageSpot.Spot(x, y, z, (float)(-hx), 0.0F, (float)(-hz));
    }

    public static boolean behind(StageSpot.Spot s, double x, double z) {
        return (x - s.x()) * s.nx() + (z - s.z()) * s.nz() < 0.0;
    }

    public record Spot(double x, double y, double z, float nx, float ny, float nz, float scale) {
        public Spot(double x, double y, double z, float nx, float ny, float nz) {
            this(x, y, z, nx, ny, nz, 1.0F);
        }

        public StageSpot.Spot at(double y, float scale) {
            return new StageSpot.Spot(this.x, y, this.z, this.nx, this.ny, this.nz, scale);
        }
    }
}

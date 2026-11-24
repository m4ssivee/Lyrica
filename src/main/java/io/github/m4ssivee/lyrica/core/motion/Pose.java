package io.github.m4ssivee.lyrica.core.motion;

public record Pose(float dx, float dy, float scaleX, float scaleY, float alpha, float tiltDeg, float reveal) {
    public static final Pose REST = new Pose(0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 0.0F, 1.0F);
}

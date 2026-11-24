package io.github.m4ssivee.lyrica.core.ui;

public record Fit(float scale, float offsetX, float offsetY) {
    public static final float DESIGN_W = 1280.0F;
    public static final float DESIGN_H = 720.0F;

    public static Fit of(int screenW, int screenH) {
        float scale = Math.min(screenW / 1280.0F, screenH / 720.0F);
        return new Fit(scale, (screenW - 1280.0F * scale) / 2.0F, (screenH - 720.0F * scale) / 2.0F);
    }

    public double toDesignX(double screenX) {
        return (screenX - this.offsetX) / this.scale;
    }

    public double toDesignY(double screenY) {
        return (screenY - this.offsetY) / this.scale;
    }
}

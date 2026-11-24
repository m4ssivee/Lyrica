package io.github.m4ssivee.lyrica.core.pvp;

public final class ClearSpace {
    private ClearSpace() {
    }

    public static int radius(int level, int screenH) {
        float share = level == 1 ? 0.12F : (level >= 2 ? 0.22F : 0.0F);
        return Math.round(screenH * share);
    }

    public static boolean hits(int cx, int cy, int r, float x, float y, float w, float h) {
        float dx = Math.max(Math.max(x - cx, cx - (x + w)), 0.0F);
        float dy = Math.max(Math.max(y - cy, cy - (y + h)), 0.0F);
        return dx * dx + dy * dy < (float)r * r;
    }
}

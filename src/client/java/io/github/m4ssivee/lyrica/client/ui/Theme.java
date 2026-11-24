package io.github.m4ssivee.lyrica.client.ui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Theme {
    public static final int WINDOW = -435154144;
    public static final int ACCENT = -34235;
    public static final int ACCENT_SOFT = -19569;
    public static final int TEXT = -789256;
    public static final int TEXT_DIM = -5656899;
    public static final int CARD = -15394521;
    public static final int LINE = 318767103;
    public static final int ON_ACCENT = -15069946;
    public static final int TEXT_SOFT = -3551782;
    public static final int CAPTION = -7235672;

    private Theme() {
    }

    public static int alpha(int argb, float alpha) {
        int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        return a << 24 | argb & 16777215;
    }

    public static int fade(int argb, float factor) {
        int a = Math.round((argb >>> 24) * Math.max(0.0F, Math.min(1.0F, factor)));
        return a << 24 | argb & 16777215;
    }

    public static int white(float alpha) {
        return alpha(16777215, alpha);
    }

    public static int mix(int a, int b, float t) {
        float u = Math.max(0.0F, Math.min(1.0F, t));
        int out = 0;

        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = a >>> shift & 0xFF;
            int cb = b >>> shift & 0xFF;
            out |= Math.round(ca + (cb - ca) * u) << shift;
        }

        return out;
    }
}

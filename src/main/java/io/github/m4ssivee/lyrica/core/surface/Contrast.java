package io.github.m4ssivee.lyrica.core.surface;

import io.github.m4ssivee.lyrica.core.settings.Edge;

public final class Contrast {
    public static final int LIGHT_TEXT = -1;
    public static final int DARK_TEXT = -15461348;
    private static final float THRESHOLD = 0.45F;
    private static final float MAX_SPREAD = 0.35F;
    public static final float HIGHLIGHT_GAP = 0.25F;
    public static final float TINT_LIGHTNESS = 0.25F;
    private static final float MIN_TINT_SATURATION = 0.2F;
    private static final int FALLBACK_ACCENT = 16742981;

    private Contrast() {
    }

    public static int textColor(int avgColor) {
        return luminance(avgColor) < 0.45F ? -1 : -15461348;
    }

    public static int textColorOn(int avgColor, int accentRgb) {
        if (luminance(avgColor) < 0.45F) {
            return -1;
        }

        float[] hsl = hsl(accentRgb & 16777215);
        if (hsl[1] < 0.2F) {
            hsl = hsl(16742981);
        }

        return 0xFF000000 | rgb(hsl[0], hsl[1], 0.25F);
    }

    public static Edge edgeOn(Edge chosen, int avgColor) {
        if (luminance(avgColor) >= 0.45F) {
            return Edge.OUTLINE;
        } else {
            return chosen == Edge.GLOW ? Edge.GLOW : Edge.SHADOW;
        }
    }

    public static String label(int avgColor) {
        return luminance(avgColor) < 0.45F ? "lyrica.surfaces.color.light" : "lyrica.surfaces.color.dark";
    }

    public static float luminance(int c) {
        float r = (c >> 16 & 0xFF) / 255.0F;
        float g = (c >> 8 & 0xFF) / 255.0F;
        float b = (c & 0xFF) / 255.0F;
        return 0.2126F * r + 0.7152F * g + 0.0722F * b;
    }

    public static boolean mixed(float minLum, float maxLum) {
        return minLum < 0.45F && maxLum >= 0.45F && maxLum - minLum > 0.35F;
    }

    public static boolean mixed(Canvas c) {
        return mixed(c.minLum(), c.maxLum());
    }

    public static int highlightOn(int highlightRgb, int avgColor) {
        int rgb = highlightRgb & 16777215;
        float wall = luminance(avgColor);
        if (Math.abs(luminance(rgb) - wall) >= 0.25F) {
            return rgb;
        }

        boolean lighter = wall < 0.45F;
        float[] hsl = hsl(rgb);
        float lo = lighter ? hsl[2] : 0.0F;
        float hi = lighter ? 1.0F : hsl[2];

        for (int i = 0; i < 24; i++) {
            float mid = (lo + hi) / 2.0F;
            float l = luminance(rgb(hsl[0], hsl[1], mid));
            boolean far = lighter ? l >= wall + 0.25F + 0.004F : l <= wall - 0.25F - 0.004F;
            if (far == lighter) {
                hi = mid;
            } else {
                lo = mid;
            }
        }

        return rgb(hsl[0], hsl[1], lighter ? hi : lo);
    }

    private static float[] hsl(int rgb) {
        float r = (rgb >> 16 & 0xFF) / 255.0F;
        float g = (rgb >> 8 & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float l = (max + min) / 2.0F;
        float d = max - min;
        if (d < 1.0E-6F) {
            return new float[]{0.0F, 0.0F, l};
        }

        float s = d / (1.0F - Math.abs(2.0F * l - 1.0F));
        float h;
        if (max == r) {
            h = (g - b) / d % 6.0F;
        } else if (max == g) {
            h = (b - r) / d + 2.0F;
        } else {
            h = (r - g) / d + 4.0F;
        }

        h /= 6.0F;
        if (h < 0.0F) {
            h++;
        }

        return new float[]{h, Math.min(1.0F, s), l};
    }

    private static int rgb(float h, float s, float l) {
        float c = (1.0F - Math.abs(2.0F * l - 1.0F)) * s;
        float hp = h * 6.0F;
        float x = c * (1.0F - Math.abs(hp % 2.0F - 1.0F));
        float m = l - c / 2.0F;
        float r;
        float g;
        float b;
        if (hp < 1.0F) {
            r = c;
            g = x;
            b = 0.0F;
        } else if (hp < 2.0F) {
            r = x;
            g = c;
            b = 0.0F;
        } else if (hp < 3.0F) {
            r = 0.0F;
            g = c;
            b = x;
        } else if (hp < 4.0F) {
            r = 0.0F;
            g = x;
            b = c;
        } else if (hp < 5.0F) {
            r = x;
            g = 0.0F;
            b = c;
        } else {
            r = c;
            g = 0.0F;
            b = x;
        }

        return channel(r + m) << 16 | channel(g + m) << 8 | channel(b + m);
    }

    private static int channel(float v) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, v)) * 255.0F);
    }
}

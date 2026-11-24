package io.github.m4ssivee.lyrica.core;

public final class AccentColor {
    public static final int DEFAULT_RGB = 5231103;

    private AccentColor() {
    }

    public static int fromPixels(int[] argb) {
        double sumR = 0.0;
        double sumG = 0.0;
        double sumB = 0.0;
        double sumWeight = 0.0;

        for (int p : argb) {
            int a = p >>> 24 & 0xFF;
            if (a >= 32) {
                int r = p >> 16 & 0xFF;
                int g = p >> 8 & 0xFF;
                int b = p & 0xFF;
                double max = Math.max(r, Math.max(g, b)) / 255.0;
                double min = Math.min(r, Math.min(g, b)) / 255.0;
                double saturation = max <= 0.0 ? 0.0 : (max - min) / max;
                double weight = 0.05 + saturation * saturation * 1.5 + (max > 0.25 ? 0.1 : 0.0);
                sumR += r * weight;
                sumG += g * weight;
                sumB += b * weight;
                sumWeight += weight;
            }
        }

        return sumWeight <= 0.0
            ? 5231103
            : liftBrightness((int)Math.round(sumR / sumWeight), (int)Math.round(sumG / sumWeight), (int)Math.round(sumB / sumWeight));
    }

    private static int liftBrightness(int r, int g, int b) {
        double max = Math.max(r, Math.max(g, b));
        if (max < 1.0) {
            return 5231103;
        }

        double target = 190.0;
        double factor = max < target ? target / max : 1.0;
        int nr = (int)Math.min(255L, Math.round(r * factor));
        int ng = (int)Math.min(255L, Math.round(g * factor));
        int nb = (int)Math.min(255L, Math.round(b * factor));
        return nr << 16 | ng << 8 | nb;
    }

    public static int scale(int rgb, double factor) {
        int r = (int)Math.min(255L, Math.round((rgb >> 16 & 0xFF) * factor));
        int g = (int)Math.min(255L, Math.round((rgb >> 8 & 0xFF) * factor));
        int b = (int)Math.min(255L, Math.round((rgb & 0xFF) * factor));
        return r << 16 | g << 8 | b;
    }
}

package io.github.m4ssivee.lyrica.core;

public final class Easing {
    private Easing() {
    }

    public static double clamp01(double t) {
        return t < 0.0 ? 0.0 : (t > 1.0 ? 1.0 : t);
    }

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    public static double easeOutCubic(double t) {
        double u = 1.0 - clamp01(t);
        return 1.0 - u * u * u;
    }

    public static double easeInOutCubic(double t) {
        double x = clamp01(t);
        return x < 0.5 ? 4.0 * x * x * x : 1.0 - Math.pow(-2.0 * x + 2.0, 3.0) / 2.0;
    }

    public static double easeOutBack(double t) {
        double x = clamp01(t);
        double c1 = 1.70158;
        double c3 = c1 + 1.0;
        double u = x - 1.0;
        return 1.0 + c3 * u * u * u + c1 * u * u;
    }
}

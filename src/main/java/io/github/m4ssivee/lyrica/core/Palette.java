package io.github.m4ssivee.lyrica.core;

public record Palette(int primary, int secondary, int highlight) {
    public static final Palette DEFAULT = new Palette(5231103, 10980346, 16770669);
    private static final int BUCKETS = 24;
    private static final double BUCKET_DEG = 15.0;

    public static Palette fromPixels(int[] argb) {
        return fromPixels(argb, false);
    }

    public static Palette fromPixels(int[] argb, boolean vivid) {
        double[] weight = new double[24];
        double[] sr = new double[24];
        double[] sg = new double[24];
        double[] sb = new double[24];

        for (int p : argb) {
            if ((p >>> 24 & 0xFF) >= 32) {
                int r = p >> 16 & 0xFF;
                int g = p >> 8 & 0xFF;
                int b = p & 0xFF;
                double[] hsv = toHsv(r, g, b);
                if (!(hsv[1] < 0.2) && !(hsv[2] < 0.18)) {
                    int bucket = (int)(hsv[0] / 15.0) % 24;
                    double w = hsv[1] * hsv[1] * hsv[2] + 0.02;
                    weight[bucket] += w;
                    sr[bucket] += r * w;
                    sg[bucket] += g * w;
                    sb[bucket] += b * w;
                }
            }
        }

        int best = argMax(weight, -1, 0.0);
        if (best >= 0 && !(weight[best] <= 0.0)) {
            int primary = lift(
                (int)Math.round(sr[best] / weight[best]), (int)Math.round(sg[best] / weight[best]), (int)Math.round(sb[best] / weight[best]), vivid
            );
            double total = 0.0;

            for (double w : weight) {
                total += w;
            }

            double primaryHue = toHsv(primary >> 16 & 0xFF, primary >> 8 & 0xFF, primary & 0xFF)[0];
            int second = farthestStrong(weight, new int[]{best}, 45.0);
            int secondary;
            if (second >= 0 && weight[second] >= weight[best] * 0.1) {
                secondary = lift(
                    (int)Math.round(sr[second] / weight[second]),
                    (int)Math.round(sg[second] / weight[second]),
                    (int)Math.round(sb[second] / weight[second]),
                    vivid
                );
                double secondaryHue = toHsv(secondary >> 16 & 0xFF, secondary >> 8 & 0xFF, secondary & 0xFF)[0];
            } else {
                double[] p = toHsv(primary >> 16 & 0xFF, primary >> 8 & 0xFF, primary & 0xFF);
                double toWarm = hueDelta(primaryHue, 40.0) >= 0.0 ? 1.0 : -1.0;
                double secondaryHue = primaryHue + toWarm * 28.0;
                secondary = fromHsv(secondaryHue, Math.max(0.35, p[1] * 0.8), Math.min(1.0, p[2] + 0.04));
            }

            int third = farthestStrong(weight, new int[]{best, second}, 45.0);
            int highlight;
            if (third >= 0 && weight[third] >= weight[best] * 0.08) {
                int c = lift(
                    (int)Math.round(sr[third] / weight[third]), (int)Math.round(sg[third] / weight[third]), (int)Math.round(sb[third] / weight[third]), vivid
                );
                double[] h = toHsv(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF);
                highlight = fromHsv(h[0], Math.min(h[1], 0.62), 1.0);
            } else {
                double[] p = toHsv(primary >> 16 & 0xFF, primary >> 8 & 0xFF, primary & 0xFF);
                highlight = fromHsv(primaryHue + 14.0, Math.min(p[1], 0.38), 1.0);
            }

            return new Palette(primary, secondary, highlight);
        } else {
            int base = AccentColor.fromPixels(argb);
            double[] hsv = toHsv(base >> 16 & 0xFF, base >> 8 & 0xFF, base & 0xFF);
            return new Palette(base, fromHsv(hsv[0] + 40.0, Math.max(0.45, hsv[1]), 1.0), fromHsv(hsv[0] + 170.0, 0.45, 1.0));
        }
    }

    private static int farthestStrong(double[] weight, int[] taken, double minDeg) {
        int found = -1;

        for (int i = 0; i < weight.length; i++) {
            boolean ok = weight[i] > 0.0;

            for (int t : taken) {
                if (t >= 0 && hueDistance(i * 15.0, t * 15.0) < minDeg) {
                    ok = false;
                }
            }

            if (ok && (found < 0 || weight[i] > weight[found])) {
                found = i;
            }
        }

        return found;
    }

    private static double hueDelta(double a, double b) {
        double d = ((b - a) % 360.0 + 360.0) % 360.0;
        return d > 180.0 ? d - 360.0 : d;
    }

    private static int argMax(double[] values, int exclude, double min) {
        int best = -1;

        for (int i = 0; i < values.length; i++) {
            if (i != exclude && values[i] > min && (best < 0 || values[i] > values[best])) {
                best = i;
            }
        }

        return best;
    }

    private static double hueDistance(double a, double b) {
        double d = Math.abs(((a - b) % 360.0 + 360.0) % 360.0);
        return Math.min(d, 360.0 - d);
    }

    private static int lift(int r, int g, int b, boolean vivid) {
        if (vivid) {
            double[] hsv = toHsv(r, g, b);
            return fromHsv(hsv[0], Math.max(0.55, Math.min(0.95, hsv[1] * 1.15)), 1.0);
        } else {
            return lift(r, g, b);
        }
    }

    private static int lift(int r, int g, int b) {
        double max = Math.max(r, Math.max(g, b));
        if (max < 1.0) {
            return DEFAULT.primary;
        }

        double[] hsv = toHsv(r, g, b);
        double sat = Math.max(0.36, Math.min(1.0, 0.18 + hsv[1] * 0.95));
        double val = Math.max(0.72, Math.min(1.0, 0.55 + hsv[2] * 0.55));
        return fromHsv(hsv[0], sat, val);
    }

    private static int clamp(double v) {
        return (int)Math.max(0L, Math.min(255L, Math.round(v)));
    }

    static double[] toHsv(int r, int g, int b) {
        double rf = r / 255.0;
        double gf = g / 255.0;
        double bf = b / 255.0;
        double max = Math.max(rf, Math.max(gf, bf));
        double min = Math.min(rf, Math.min(gf, bf));
        double d = max - min;
        double h;
        if (d == 0.0) {
            h = 0.0;
        } else if (max == rf) {
            h = 60.0 * ((gf - bf) / d % 6.0);
        } else if (max == gf) {
            h = 60.0 * ((bf - rf) / d + 2.0);
        } else {
            h = 60.0 * ((rf - gf) / d + 4.0);
        }

        if (h < 0.0) {
            h += 360.0;
        }

        return new double[]{h, max == 0.0 ? 0.0 : d / max, max};
    }

    static int fromHsv(double hue, double s, double v) {
        double h = (hue % 360.0 + 360.0) % 360.0;
        double c = v * s;
        double x = c * (1.0 - Math.abs(h / 60.0 % 2.0 - 1.0));
        double m = v - c;
        double r;
        double g;
        double b;
        if (h < 60.0) {
            r = c;
            g = x;
            b = 0.0;
        } else if (h < 120.0) {
            r = x;
            g = c;
            b = 0.0;
        } else if (h < 180.0) {
            r = 0.0;
            g = c;
            b = x;
        } else if (h < 240.0) {
            r = 0.0;
            g = x;
            b = c;
        } else if (h < 300.0) {
            r = x;
            g = 0.0;
            b = c;
        } else {
            r = c;
            g = 0.0;
            b = x;
        }

        return clamp((r + m) * 255.0) << 16 | clamp((g + m) * 255.0) << 8 | clamp((b + m) * 255.0);
    }
}

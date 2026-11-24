package io.github.m4ssivee.lyrica.core.surface;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CanvasFinder {
    private CanvasFinder() {
    }

    public static List<Canvas> find(FaceGrid g, int minW, int minH) {
        int gw = g.width();
        int gh = g.height();
        boolean flat = g.side().kind() != Side.Kind.WALL;
        List<int[]> cands = new ArrayList<>();
        int[] hist = new int[gw + 1];
        int[] stack = new int[gw + 1];
        int[] below = new int[gw + 1];

        for (int r = 0; r < gh; r++) {
            for (int c = 0; c < gw; c++) {
                hist[c] = g.has(g.minU() + c, g.minV() + r) ? hist[c] + 1 : 0;
            }

            below[0] = 0;

            for (int c = 0; c < gw; c++) {
                below[c + 1] = below[c] + (r + 1 < gh && g.has(g.minU() + c, g.minV() + r + 1) ? 1 : 0);
            }

            int sp = 0;

            for (int i = 0; i <= gw; stack[sp++] = i++) {
                int cur = hist[i];

                while (sp > 0 && hist[stack[sp - 1]] >= cur) {
                    int m = hist[stack[--sp]];
                    if (m > 0 && m != cur) {
                        int a = sp == 0 ? 0 : stack[sp - 1] + 1;
                        int w = i - a;
                        boolean fullBelow = below[i] - below[a] == w;
                        boolean ok = w >= minW && m >= minH || flat && m >= minW && w >= minH;
                        if (ok && !fullBelow) {
                            cands.add(new int[]{a, r - m + 1, w, m});
                        }
                    }
                }
            }
        }

        cands.sort(Comparator.<int[]>comparingInt(cx -> -cx[2] * cx[3]).thenComparingInt(cx -> cx[1]).thenComparingInt(cx -> cx[0]));
        List<int[]> kept = new ArrayList<>();

        for (int[] c : cands) {
            boolean drop = false;

            for (int[] k : kept) {
                if (overlap(c, k) * 5 > 3 * c[2] * c[3]) {
                    drop = true;
                    break;
                }
            }

            if (!drop) {
                kept.add(c);
            }
        }

        List<Canvas> out = new ArrayList<>();

        for (int[] k : kept) {
            float min = Float.MAX_VALUE;
            float max = -Float.MAX_VALUE;

            for (int u = 0; u < k[2]; u++) {
                for (int v = 0; v < k[3]; v++) {
                    float l = g.luminance(g.minU() + k[0] + u, g.minV() + k[1] + v);
                    min = Math.min(min, l);
                    max = Math.max(max, l);
                }
            }

            out.add(new Canvas(g.side(), g.plane(), g.minU() + k[0], g.minV() + k[1], k[2], k[3], average(g, k), min, max));
        }

        return out;
    }

    private static int overlap(int[] a, int[] b) {
        int w = Math.min(a[0] + a[2], b[0] + b[2]) - Math.max(a[0], b[0]);
        int h = Math.min(a[1] + a[3], b[1] + b[3]) - Math.max(a[1], b[1]);
        return w > 0 && h > 0 ? w * h : 0;
    }

    private static int average(FaceGrid g, int[] k) {
        long r = 0L;
        long gr = 0L;
        long b = 0L;
        int n = k[2] * k[3];

        for (int u = 0; u < k[2]; u++) {
            for (int v = 0; v < k[3]; v++) {
                int c = g.color(g.minU() + k[0] + u, g.minV() + k[1] + v);
                r += c >> 16 & 0xFF;
                gr += c >> 8 & 0xFF;
                b += c & 0xFF;
            }
        }

        return 0xFF000000 | (int)(r / n) << 16 | (int)(gr / n) << 8 | (int)(b / n);
    }
}

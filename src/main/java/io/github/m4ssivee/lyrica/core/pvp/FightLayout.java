package io.github.m4ssivee.lyrica.core.pvp;

/** The small PvP lyric line: above the held-item name and action bar, shrunk or wrapped to fit the screen. */
public final class FightLayout {
    public static final float BASE = 9.0F;
    public static final float MIN = 6.0F;
    /** Distance of the line's bottom from the screen bottom: clear of the action bar (h - 68) and item name (h - 59). */
    public static final float BOTTOM_GAP = 71.0F;

    private FightLayout() {
    }

    public record Layout(float size, int[] rowStarts) {
    }

    public static float bottomY(int screenH) {
        return screenH - BOTTOM_GAP;
    }

    private static float width(float[] w, float space, int from, int to) {
        float total = 0.0F;
        for (int i = from; i < to; i++) {
            total += w[i] + (i > from ? space : 0.0F);
        }
        return total;
    }

    /** w = word widths and space at size BASE; room = the usable screen width. */
    public static FightLayout.Layout of(float[] w, float space, float room) {
        int n = w.length;
        float total = width(w, space, 0, n);
        if (n == 0 || total <= room) {
            return new FightLayout.Layout(BASE, new int[] {0});
        }
        float one = BASE * room / total;
        if (one >= MIN || n < 2) {
            return new FightLayout.Layout(Math.max(MIN, one), new int[] {0});
        }
        int best = 1;
        float widest = Float.MAX_VALUE;
        for (int k = 1; k < n; k++) {
            float m = Math.max(width(w, space, 0, k), width(w, space, k, n));
            if (m < widest) {
                widest = m;
                best = k;
            }
        }
        float size = Math.max(MIN, Math.min(BASE, BASE * room / widest));
        return new FightLayout.Layout(size, new int[] {0, best});
    }
}

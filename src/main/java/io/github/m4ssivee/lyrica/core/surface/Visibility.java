package io.github.m4ssivee.lyrica.core.surface;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Visibility {
    public static final int SAMPLES = 5;
    private static final int ALL = 31;
    private List<Canvas> canvases = List.of();
    private int[] hits = new int[0];
    private int[] cast = new int[0];
    private int cursor;
    private int preferredCursor;

    public void use(List<Canvas> list) {
        Map<Canvas, int[]> old = new HashMap<>();

        for (int i = 0; i < this.canvases.size(); i++) {
            old.put(this.canvases.get(i), new int[]{this.hits[i], this.cast[i]});
        }

        this.canvases = list;
        this.hits = new int[list.size()];
        this.cast = new int[list.size()];

        for (int i = 0; i < list.size(); i++) {
            int[] kept = old.get(list.get(i));
            if (kept != null) {
                this.hits[i] = kept[0];
                this.cast[i] = kept[1];
            }
        }

        int n = list.size() * 5;
        this.cursor = n == 0 ? 0 : this.cursor % n;
    }

    public int nextPreferredRay(int[] chosen, int count) {
        int n = Math.min(count, chosen.length) * 5;

        for (int step = 0; step < n; step++) {
            int at = this.preferredCursor % n;
            this.preferredCursor = (at + 1) % n;
            int c = chosen[at / 5];
            if (c >= 0 && c < this.canvases.size()) {
                return c * 5 + at % 5;
            }
        }

        return -1;
    }

    public int nextRay() {
        int n = this.canvases.size() * 5;
        if (n == 0) {
            return -1;
        }

        int ray = this.cursor % n;
        this.cursor = (ray + 1) % n;
        return ray;
    }

    public void record(int ray, boolean visible) {
        int c = ray / 5;
        int bit = 1 << ray % 5;
        if (c < this.hits.length) {
            this.cast[c] = this.cast[c] | bit;
            this.hits[c] = visible ? this.hits[c] | bit : this.hits[c] & ~bit;
        }
    }

    public double fraction(int i) {
        return i >= 0 && i < this.hits.length && this.cast[i] == 31 ? Integer.bitCount(this.hits[i]) / 5.0 : 0.0;
    }

    public void clear() {
        this.use(List.of());
    }
}

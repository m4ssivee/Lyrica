package io.github.m4ssivee.lyrica.core.scene;

import java.util.ArrayList;
import java.util.List;

public final class LineLayout {
    public static final float MIN_SCALE = 0.4F;
    private static final int SEARCH_STEPS = 18;

    private LineLayout() {
    }

    public static LineLayout.Fitted fit(float[] wordWidths, float spaceWidth, float maxWidth, int maxRows) {
        int rowsAllowed = Math.max(1, maxRows);
        if (wordWidths.length == 0) {
            return new LineLayout.Fitted(List.of(), 1.0F);
        }

        List<int[]> full = wrap(wordWidths, spaceWidth, maxWidth, 1.0F);
        if (fits(full, wordWidths, maxWidth, rowsAllowed, 1.0F)) {
            return new LineLayout.Fitted(balance(full, wordWidths, spaceWidth, maxWidth, 1.0F), 1.0F);
        }

        List<int[]> floor = wrap(wordWidths, spaceWidth, maxWidth, 0.4F);
        if (!fits(floor, wordWidths, maxWidth, rowsAllowed, 0.4F)) {
            List<int[]> rows = floor.size() <= rowsAllowed ? floor : even(wordWidths.length, rowsAllowed);
            return new LineLayout.Fitted(rows, 0.4F);
        }

        float lo = 0.4F;
        float hi = 1.0F;
        List<int[]> best = floor;

        for (int i = 0; i < 18; i++) {
            float mid = (lo + hi) / 2.0F;
            List<int[]> rows = wrap(wordWidths, spaceWidth, maxWidth, mid);
            if (fits(rows, wordWidths, maxWidth, rowsAllowed, mid)) {
                lo = mid;
                best = rows;
            } else {
                hi = mid;
            }
        }

        return new LineLayout.Fitted(balance(best, wordWidths, spaceWidth, maxWidth, lo), lo);
    }

    private static List<int[]> balance(List<int[]> rows, float[] widths, float space, float maxWidth, float scale) {
        if (rows.size() < 2) {
            return rows;
        }

        float lo = 0.0F;
        float hi = maxWidth;

        for (float w : widths) {
            lo = Math.max(lo, w * scale);
        }

        if (lo >= hi) {
            return rows;
        }

        List<int[]> best = rows;

        for (int i = 0; i < 18; i++) {
            float mid = (lo + hi) / 2.0F;
            List<int[]> tried = wrap(widths, space, mid, scale);
            if (tried.size() <= rows.size()) {
                hi = mid;
                best = tried;
            } else {
                lo = mid;
            }
        }

        return best;
    }

    private static List<int[]> wrap(float[] widths, float space, float maxWidth, float scale) {
        List<int[]> rows = new ArrayList<>();
        int start = 0;
        float rowWidth = widths[0] * scale;

        for (int i = 1; i < widths.length; i++) {
            float w = widths[i] * scale;
            if (rowWidth + space * scale + w <= maxWidth) {
                rowWidth += space * scale + w;
            } else {
                rows.add(range(start, i));
                start = i;
                rowWidth = w;
            }
        }

        rows.add(range(start, widths.length));
        return rows;
    }

    private static boolean fits(List<int[]> rows, float[] widths, float maxWidth, int maxRows, float scale) {
        if (rows.size() > maxRows) {
            return false;
        }

        for (int[] row : rows) {
            if (row.length == 1 && widths[row[0]] * scale > maxWidth) {
                return false;
            }
        }

        return true;
    }

    private static List<int[]> even(int words, int rows) {
        List<int[]> out = new ArrayList<>();
        int start = 0;

        for (int r = 0; r < rows; r++) {
            int end = (int)Math.round((double)(words * (r + 1)) / rows);
            out.add(range(start, end));
            start = end;
        }

        return out;
    }

    private static int[] range(int from, int to) {
        int[] r = new int[to - from];

        for (int i = 0; i < r.length; i++) {
            r[i] = from + i;
        }

        return r;
    }

    public record Fitted(List<int[]> rows, float scale) {
    }
}

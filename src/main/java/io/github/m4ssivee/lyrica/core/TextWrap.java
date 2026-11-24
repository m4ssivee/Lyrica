package io.github.m4ssivee.lyrica.core;

import java.util.ArrayList;
import java.util.List;

public final class TextWrap {
    private TextWrap() {
    }

    public static List<String> wrap(String text, int maxChars, int maxRows) {
        List<String> rows = new ArrayList<>();
        String t = text == null ? "" : text.strip();
        if (t.isEmpty()) {
            return rows;
        }

        int rowsNeeded = Math.min(Math.max(1, maxRows), (int)Math.ceil((double)t.length() / Math.max(1, maxChars)));
        if (rowsNeeded <= 1) {
            rows.add(t);
            return rows;
        }

        String rest = t;

        for (int row = 0; row < rowsNeeded - 1 && !rest.isEmpty(); row++) {
            int remainingRows = rowsNeeded - row;
            int target = rest.length() / remainingRows;
            int cut = bestBreak(rest, target);
            rows.add(rest.substring(0, cut).strip());
            rest = rest.substring(cut).strip();
        }

        if (!rest.isEmpty()) {
            rows.add(rest);
        }

        return rows;
    }

    private static int bestBreak(String s, int target) {
        int best = -1;
        int bestDistance = Integer.MAX_VALUE;

        for (int i = 1; i < s.length() - 1; i++) {
            if (s.charAt(i) == ' ') {
                int d = Math.abs(i - target);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = i;
                }
            }
        }

        return best < 0 ? Math.max(1, Math.min(s.length() - 1, target)) : best;
    }
}

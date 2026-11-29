package io.github.m4ssivee.lyrica.core.surface;

import io.github.m4ssivee.lyrica.core.scene.LineLayout;

public final class CanvasFit {
    private static final float MARGIN = 0.5F;
    static final float CAPITAL_BLOCKS = 0.6F;
    static final float FILL_SHARE = 0.7F;
    static final float MAX_CAPITAL_BLOCKS = 1.6F;
    private static final float MIN_CAPITAL_BLOCKS = 0.3F;
    private static final float SHRINK = 0.92F;
    private static final float EPS = 1.0E-4F;

    private CanvasFit() {
    }

    public static CanvasFit.Placed fit(Canvas c, float[] wordWidths, float spaceWidth, float capHeight, float rowStep, int sizePercent) {
        if (c != null && wordWidths != null && !(capHeight <= 0.0F) && !(rowStep <= 0.0F) && sizePercent > 0 && !(spaceWidth < 0.0F)) {
            float usableW = c.w() - 0.5F;
            float usableH = c.h() - 0.5F;
            if (!(usableW <= 0.0F) && !(usableH <= 0.0F)) {
                float k = startCapital(usableW, wordWidths, spaceWidth, capHeight, sizePercent) / capHeight;
                if (!Float.isFinite(k)) {
                    return null;
                }

                while (capHeight * k >= 0.3F) {
                    int maxRows = Math.max(1, (int)Math.floor(usableH / (rowStep * k) + 1.0E-4F));
                    LineLayout.Fitted fitted = LineLayout.fit(wordWidths, spaceWidth, usableW / k, maxRows);
                    float kk = k * fitted.scale();
                    if (capHeight * kk >= 0.3F
                        && fitted.rows().size() * rowStep * kk <= usableH + 1.0E-4F
                        && rowsFit(fitted, wordWidths, spaceWidth, kk, usableW)) {
                        return new CanvasFit.Placed(fitted, kk);
                    }

                    k *= 0.92F;
                }

                return null;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    static float startCapital(float usableW, float[] wordWidths, float spaceWidth, float capHeight, int sizePercent) {
        float base = 0.6F * sizePercent / 100.0F;
        float lineW = Math.max(0, wordWidths.length - 1) * spaceWidth;

        for (float w : wordWidths) {
            lineW += Math.max(0.0F, w);
        }

        if (lineW > 0.0F && Float.isFinite(lineW)) {
            float filling = 0.7F * usableW / lineW * capHeight * sizePercent / 100.0F;
            return Float.isFinite(filling) ? Math.clamp(filling, base, Math.max(base, 1.6F)) : base;
        } else {
            return base;
        }
    }

    private static boolean rowsFit(LineLayout.Fitted f, float[] w, float space, float k, float usableW) {
        for (int[] row : f.rows()) {
            float width = 0.0F;

            for (int i : row) {
                width += w[i] * k;
            }

            width += Math.max(0, row.length - 1) * space * k;
            if (width > usableW + 1.0E-4F) {
                return false;
            }
        }

        return true;
    }

    /** Smallest capital height (blocks) a wall line may shrink to: 60% of the normal size. */
    public static float readableCapital(int sizePercent) {
        return 0.6F * CAPITAL_BLOCKS * Math.max(1, sizePercent) / 100.0F;
    }

    /**
     * Fits as many of the words (from the first) as the canvas holds at a readable size; the rest
     * go to the next canvas. Null when not even one word is readable here.
     */
    public static CanvasFit.Readable fitReadable(Canvas c, float[] wordWidths, float spaceWidth, float capHeight, float rowStep, int sizePercent) {
        if (wordWidths == null) {
            return null;
        }
        float min = readableCapital(sizePercent);
        for (int n = wordWidths.length; n >= 1; n--) {
            CanvasFit.Placed p = fit(c, n == wordWidths.length ? wordWidths : java.util.Arrays.copyOf(wordWidths, n), spaceWidth, capHeight, rowStep, sizePercent);
            if (p != null && capHeight * p.blocksPerUnit() >= min - EPS) {
                return new CanvasFit.Readable(p, n);
            }
        }
        return null;
    }

    /** Size on a later canvas of the same line: its own fit, but at most 1.5x the first canvas's. */
    public static float nextSize(float fitted, float first) {
        return first > 0.0F ? Math.min(fitted, 1.5F * first) : fitted;
    }

    public record Readable(CanvasFit.Placed placed, int words) {
    }

    public record Placed(LineLayout.Fitted layout, float blocksPerUnit) {
    }
}

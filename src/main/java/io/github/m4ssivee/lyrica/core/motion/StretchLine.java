package io.github.m4ssivee.lyrica.core.motion;

import io.github.m4ssivee.lyrica.core.Lang;
import io.github.m4ssivee.lyrica.core.Letters;

public final class StretchLine {
    public static final StretchLine NONE = new StretchLine(-1, 0, 0L, 0L, 0L, new String[0], -1, "");
    private final int word;
    private final int maxExtra;
    private final int letter;
    private final long startMs;
    private final long endMs;
    private final long medianMs;
    private final String[] variants;
    private final String copy;

    private StretchLine(int word, int maxExtra, long startMs, long endMs, long medianMs, String[] variants, int letter, String copy) {
        this.word = word;
        this.maxExtra = maxExtra;
        this.startMs = startMs;
        this.endMs = endMs;
        this.medianMs = medianMs;
        this.variants = variants;
        this.letter = letter;
        this.copy = copy;
    }

    public static StretchLine of(String[] words, long[] startMs, long[] endMs, boolean wordTimed) {
        return of(words, startMs, endMs, wordTimed, null);
    }

    public static StretchLine of(String[] words, long[] startMs, long[] endMs, boolean wordTimed, boolean[] real) {
        if (wordTimed && words != null && startMs != null && endMs != null) {
            int[] plan = Stretch.plan(words, startMs, endMs, true, real);
            boolean turkish = Lang.turkishLine(words);

            for (int i = 0; i < plan.length; i++) {
                if (plan[i] > 0) {
                    long[] dur = new long[words.length];

                    for (int k = 0; k < dur.length; k++) {
                        dur[k] = endMs[k] - startMs[k];
                    }

                    String[] v = new String[plan[i] + 1];

                    for (int e = 0; e < v.length; e++) {
                        v[e] = Stretch.text(words[i], e, turkish);
                    }

                    int at = Stretch.at(words[i], turkish);
                    int[] b = Letters.bounds(words[i]);
                    int letter = 0;

                    while (letter + 1 < b.length - 1 && b[letter + 1] <= at) {
                        letter++;
                    }

                    String[] wide = Letters.split(v[1]);
                    String copy = letter + 1 < wide.length ? wide[letter + 1] : "";
                    return new StretchLine(i, plan[i], startMs[i], endMs[i], Stretch.medianOfOthers(dur, i, real), v, letter, copy);
                }
            }

            return NONE;
        } else {
            return NONE;
        }
    }

    public int word() {
        return this.word;
    }

    public int maxExtra() {
        return this.maxExtra;
    }

    public int variantCount() {
        return this.variants.length;
    }

    public String variant(int extra) {
        return this.variants[Math.clamp(extra, 0, this.variants.length - 1)];
    }

    public String widest() {
        return this.variants[this.variants.length - 1];
    }

    public int letter() {
        return this.letter;
    }

    public String copy() {
        return this.copy;
    }

    public long fromMs() {
        return this.startMs + Math.max(this.medianMs, 0L);
    }

    public long endMs() {
        return this.endMs;
    }

    public float out(int k, long nowMs) {
        return StretchMotion.out(k, this.maxExtra, this.fromMs(), this.endMs, nowMs);
    }

    public float alpha(int k, long nowMs) {
        return StretchMotion.alpha(k, this.maxExtra, this.fromMs(), this.endMs, nowMs);
    }

    public float grown(long nowMs) {
        return this.maxExtra <= 0 ? 0.0F : StretchMotion.grown(this.maxExtra, this.fromMs(), this.endMs, nowMs);
    }

    public float copyWidth(float[] variantW) {
        if (variantW != null && variantW.length >= 2 && this.maxExtra > 0) {
            int last = Math.min(this.maxExtra, variantW.length - 1);
            return (variantW[last] - variantW[0]) / last;
        } else {
            return 0.0F;
        }
    }

    public float width(float[] variantW, long nowMs) {
        return variantW != null && variantW.length != 0 ? variantW[0] + StretchMotion.following(this.copyWidth(variantW), this.grown(nowMs)) : 0.0F;
    }

    public float rowWidth(float rowAtWidest, float wordAtWidest, float[] variantW, float keyScale, long nowMs) {
        return Math.min(rowAtWidest, rowAtWidest - wordAtWidest + this.width(variantW, nowMs) * keyScale);
    }

    public static float rowStart(float centerX, float restRowWidth, float nowRowWidth, float maxRight) {
        float start = centerX - restRowWidth / 2.0F;
        if (!Float.isNaN(maxRight) && start + nowRowWidth > maxRight) {
            start = maxRight - nowRowWidth;
        }

        return start;
    }

    public int shown(long nowMs) {
        int n = 0;

        for (int k = 1; k <= this.maxExtra; k++) {
            if (this.out(k, nowMs) >= 0.5F) {
                n++;
            }
        }

        return n;
    }
}

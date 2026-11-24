package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.core.motion.StretchLine;
import io.github.m4ssivee.lyrica.core.scene.LineLayout;
import io.github.m4ssivee.lyrica.core.settings.Look;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class TextLayouts {
    private TextLayouts() {
    }

    public static LyricText.Layout layout(
        LyricText.Layout old, LyricText.Sink sink, String text, Look look, float baseSize, float maxWidth, int maxRows, int envKey, TextLayouts.Extras extras
    ) {
        int lookKey = lookKey(look);
        if (old != null
            && old.text.equals(text)
            && old.lookKey == lookKey
            && old.baseSize == baseSize
            && old.maxWidth == maxWidth
            && old.maxRows == maxRows
            && old.envKey == envKey
            && TextLayouts.Extras.same(extras, old)) {
            return old;
        }

        LyricText.Layout l = new LyricText.Layout();
        l.text = text;
        l.lookKey = lookKey;
        l.baseSize = baseSize;
        l.maxWidth = maxWidth;
        l.maxRows = maxRows;
        l.envKey = envKey;
        if (extras != null) {
            l.exStretch = extras.on();
            l.exStart = extras.on() ? extras.startMs : null;
            l.exKey = extras.keyWord;
            l.exKeyScale = extras.keyScale;
        }

        String trimmed = text.trim();
        l.words = trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
        if (look.allCaps) {
            for (int i = 0; i < l.words.length; i++) {
                l.words[i] = LyricText.upper(l.words[i], trimmed);
            }
        }

        l.face = StudioDraw.faceFor(Fonts.of(look.font), String.join(" ", l.words));
        if (extras != null) {
            l.stretch = extras.stretch ? StretchLine.of(l.words, extras.startMs, extras.endMs, extras.wordTimed, extras.endReal) : StretchLine.NONE;
            l.keyWord = extras.keyWord < l.words.length ? extras.keyWord : -1;
            l.keyScale = l.keyWord >= 0 ? extras.keyScale : 1.0F;
        }

        float[] base = reserve(sink, l, baseSize, look.letterSpacing, null);
        LineLayout.Fitted fit = LineLayout.fit(base, LyricText.wordGap(sink, l.face, baseSize, look.letterSpacing), maxWidth, maxRows);
        l.rows = fit.rows();
        l.size = baseSize * fit.scale();
        l.boxW = new float[l.words.length];
        l.widths = reserve(sink, l, l.size, look.letterSpacing, l.boxW);
        l.space = LyricText.wordGap(sink, l.face, l.size, look.letterSpacing);
        l.spacing = LyricText.spacing(l.size, look.letterSpacing);
        if (l.spacing != 0.0F) {
            l.letters = new String[l.words.length][];
            l.advances = new float[l.words.length][];

            for (int i = 0; i < l.words.length; i++) {
                l.letters[i] = LyricText.letters(l.words[i]);
                l.advances[i] = new float[l.letters[i].length];

                for (int j = 0; j < l.letters[i].length; j++) {
                    l.advances[i][j] = sink.width(l.face, l.letters[i][j], l.size);
                }
            }
        }

        if (l.stretch.word() >= 0) {
            int n = l.stretch.variantCount();
            l.variantW = new float[n];

            for (int e = 0; e < n; e++) {
                l.variantW[e] = LyricText.wordWidth(sink, l.face, l.stretch.variant(e), l.size, l.spacing);
            }

            if (l.spacing != 0.0F) {
                l.variantLetters = new String[n][];
                l.variantAdvances = new float[n][];

                for (int e = 0; e < n; e++) {
                    l.variantLetters[e] = LyricText.letters(l.stretch.variant(e));
                    l.variantAdvances[e] = new float[l.variantLetters[e].length];

                    for (int j = 0; j < l.variantLetters[e].length; j++) {
                        l.variantAdvances[e][j] = sink.width(l.face, l.variantLetters[e][j], l.size);
                    }
                }
            }
        }

        l.rowWidths = new float[l.rows.size()];

        for (int r = 0; r < l.rows.size(); r++) {
            int[] row = l.rows.get(r);
            float w = l.space * (row.length - 1);

            for (int i : row) {
                w += l.widths[i];
            }

            l.rowWidths[r] = w;
        }

        return l;
    }

    private static int lookKey(Look look) {
        return ((look.font.ordinal() * 31 + look.letterSpacing) * 31 + (look.allCaps ? 1 : 0)) * 31 + Fonts.of(look.font).ordinal();
    }

    private static float[] reserve(LyricText.Sink sink, LyricText.Layout l, float size, int letterSpacing, float[] box) {
        float[] w = new float[l.words.length];
        float spacing = LyricText.spacing(size, letterSpacing);

        for (int i = 0; i < l.words.length; i++) {
            String s = i == l.stretch.word() ? l.stretch.widest() : l.words[i];
            float b = LyricText.wordWidth(sink, l.face, s, size, spacing);
            if (box != null) {
                box[i] = b;
            }

            w[i] = i == l.keyWord ? b * l.keyScale : b;
        }

        return w;
    }

    @Environment(EnvType.CLIENT)
    public static final class Extras {
        public boolean stretch;
        public boolean wordTimed;
        public long[] startMs;
        public long[] endMs;
        public boolean[] endReal;
        public int keyWord = -1;
        public float keyScale = 1.0F;

        boolean on() {
            return this.stretch && this.wordTimed && this.startMs != null;
        }

        static boolean same(TextLayouts.Extras e, LyricText.Layout l) {
            return e == null
                ? !l.exStretch && l.exKey < 0
                : e.on() == l.exStretch && (!e.on() || e.startMs == l.exStart) && e.keyWord == l.exKey && e.keyScale == l.exKeyScale;
        }
    }
}

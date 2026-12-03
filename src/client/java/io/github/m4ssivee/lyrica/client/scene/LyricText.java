package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import io.github.m4ssivee.lyrica.client.pvp.FightDraw;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.Letters;
import io.github.m4ssivee.lyrica.core.Palette;
import io.github.m4ssivee.lyrica.core.motion.StretchLine;
import io.github.m4ssivee.lyrica.core.play.Caps;
import io.github.m4ssivee.lyrica.core.settings.Edge;
import io.github.m4ssivee.lyrica.core.settings.Look;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public final class LyricText {
    public static final float ROW_GAP = 1.15F;

    private LyricText() {
    }

    public static int sung(Look l) {
        return l.colorsFromCover ? 16777215 : l.sungColor & 16777215;
    }

    public static int highlight(Look l, Palette p) {
        return (l.colorsFromCover ? p.highlight() : l.highlightColor) & 16777215;
    }

    public static int unsung(Look l) {
        return l.colorsFromCover ? 16777215 : l.unsungColor & 16777215;
    }

    public static int wordColor(Look l, Palette p, double fill, float alpha) {
        if (fill >= 1.0) {
            return Theme.alpha(sung(l), alpha);
        } else {
            return fill > 0.0 ? Theme.alpha(highlight(l, p), alpha) : Theme.alpha(unsung(l), l.unsungAlpha / 255.0F * alpha);
        }
    }

    public static LyricText.Layout layout(
        LyricText.Layout old, LyricText.Sink sink, String text, Look look, float baseSize, float maxWidth, int maxRows, int envKey
    ) {
        return TextLayouts.layout(old, sink, text, look, baseSize, maxWidth, maxRows, envKey, null);
    }

    public static LyricText.Layout layout(
        LyricText.Layout old, LyricText.Sink sink, String text, Look look, float baseSize, float maxWidth, int maxRows, int envKey, TextLayouts.Extras extras
    ) {
        return TextLayouts.layout(old, sink, text, look, baseSize, maxWidth, maxRows, envKey, extras);
    }

    public static String upper(String s) {
        return Caps.upper(s);
    }

    public static String upper(String word, String line) {
        return Caps.upper(word, line);
    }

    public static void draw(LyricText.Sink sink, LyricText.Layout l, Look look, Palette p, double[] fills, float alpha, float centerX, float top) {
        MotionDraw.line(sink, l, look, p, fills, alpha, centerX, top, null);
    }

    public static float wordGap(LyricText.Sink sink, Fonts.Face face, float size, int letterSpacing) {
        return spaceWidth(sink, face, size) + 2.0F * spacing(size, letterSpacing);
    }

    public static float spaceWidth(LyricText.Sink sink, Fonts.Face face, float size) {
        return Math.max(sink.width(face, " ", size), size * 0.28F);
    }

    public static float spacing(float size, int letterSpacing) {
        return letterSpacing * size / 24.0F;
    }

    public static float width(LyricText.Sink sink, Fonts.Face face, String[] words, float size, int letterSpacing) {
        float w = wordGap(sink, face, size, letterSpacing) * (words.length - 1);

        for (String s : words) {
            w += wordWidth(sink, face, s, size, spacing(size, letterSpacing));
        }

        return w;
    }

    public static float wordWidth(LyricText.Sink sink, Fonts.Face face, String s, float size, float spacing) {
        if (spacing == 0.0F) {
            return sink.width(face, s, size);
        }

        float w = 0.0F;
        int i = 0;

        while (i < s.length()) {
            int cp = s.codePointAt(i);
            w += sink.width(face, new String(Character.toChars(cp)), size) + spacing;
            i += Character.charCount(cp);
        }

        return w - spacing;
    }

    public static void word(LyricText.Sink sink, Fonts.Face face, String s, float x, float y, float size, float spacing, int argb, Edge edge, int glowRgb) {
        if (spacing == 0.0F) {
            EdgeDraw.piece(sink, face, s, x, y, size, argb, edge, glowRgb);
        } else {
            for (String c : letters(s)) {
                EdgeDraw.piece(sink, face, c, x, y, size, argb, edge, glowRgb);
                x += sink.width(face, c, size) + spacing;
            }
        }
    }

    static String[] letters(String s) {
        return Letters.split(s);
    }

    @Environment(EnvType.CLIENT)
    public static final class GuiSink implements LyricText.Sink {
        public GuiGraphics g;
        private Fonts.Face face;
        private String s;
        private float x;
        private float y;
        private float size;

        @Override
        public float width(Fonts.Face face, String s, float size) {
            return Draw.width(face, s, size);
        }

        @Override
        public void begin(Fonts.Face face, String s, float x, float y, float size) {
            this.face = face;
            this.s = s;
            this.x = x;
            this.y = y;
            this.size = size;
        }

        @Override
        public void copy(float dx, float dy, int argb) {
            argb = FightDraw.fade(argb);
            if (argb >>> 24 >= 4) {
                Draw.text(this.g, this.face, this.s, this.x + dx, this.y + dy, this.size, argb);
            }
        }

        @Override
        public void end() {
        }

        @Override
        public void push(float tx, float ty, float px, float py, float sx, float sy, float tiltDeg) {
            Gui2D.push(this.g);
            Gui2D.translate(this.g, tx + px, ty + py);
            if (tiltDeg != 0.0F) {
                Gui2D.rotate(this.g, (float)Math.toRadians(tiltDeg));
            }

            Gui2D.scale(this.g, sx, sy);
            Gui2D.translate(this.g, -px, -py);
        }

        @Override
        public void pop() {
            Gui2D.pop(this.g);
        }
    }

    @Environment(EnvType.CLIENT)
    public static final class Layout {
        String text;
        int lookKey;
        boolean exStretch;
        long[] exStart;
        int exKey = -1;
        float exKeyScale = 1.0F;
        float baseSize;
        float maxWidth;
        int maxRows;
        int envKey;
        public Fonts.Face face;
        public String[] words;
        public float size;
        public float space;
        public float spacing;
        public float[] widths;
        public List<int[]> rows;
        public float[] rowWidths;
        public String[][] letters;
        public float[][] advances;
        public float[] boxW;
        public StretchLine stretch = StretchLine.NONE;
        public float[] variantW;
        public String[][] variantLetters;
        public float[][] variantAdvances;
        public int keyWord = -1;
        public float keyScale = 1.0F;
        MotionDraw.Pieces[] wordPieces;
        MotionDraw.Pieces[] variantPieces;

        public float height() {
            return this.rows.isEmpty() ? 0.0F : this.size + (this.rows.size() - 1) * this.size * 1.15F;
        }

        public float rowStep() {
            return this.size * 1.15F;
        }

        public float widest() {
            float w = 0.0F;

            for (float r : this.rowWidths) {
                w = Math.max(w, r);
            }

            return w;
        }
    }

    @Environment(EnvType.CLIENT)
    public interface Sink {
        float width(Fonts.Face face, String s, float size);

        void begin(Fonts.Face face, String s, float x, float y, float size);

        void copy(float dx, float dy, int argb);

        default void main(int argb) {
            this.copy(0.0F, 0.0F, argb);
        }

        void end();

        default boolean fewerCopies() {
            return false;
        }

        void push(float tx, float ty, float px, float py, float sx, float sy, float tiltDeg);

        void pop();
    }
}

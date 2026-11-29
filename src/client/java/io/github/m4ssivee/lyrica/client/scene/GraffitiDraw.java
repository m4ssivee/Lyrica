package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.fx.LineBox;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.Easing;
import io.github.m4ssivee.lyrica.core.Palette;
import io.github.m4ssivee.lyrica.core.motion.Exit;
import io.github.m4ssivee.lyrica.core.motion.InPlace;
import io.github.m4ssivee.lyrica.core.motion.LineMotion;
import io.github.m4ssivee.lyrica.core.motion.LinePhase;
import io.github.m4ssivee.lyrica.core.motion.Pose;
import io.github.m4ssivee.lyrica.core.motion.WordFill;
import io.github.m4ssivee.lyrica.core.scene.WordReveal;
import io.github.m4ssivee.lyrica.core.settings.Edge;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.surface.Canvas;
import io.github.m4ssivee.lyrica.core.surface.Contrast;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
final class GraffitiDraw {
    private final WorldText sink;

    GraffitiDraw(WorldText sink) {
        this.sink = sink;
    }

    static LyricText.Layout rewrap(LyricText.Layout base, List<int[]> rows) {
        LyricText.Layout l = new LyricText.Layout();
        l.text = base.text;
        l.face = base.face;
        l.words = base.words;
        l.size = base.size;
        l.space = base.space;
        l.spacing = base.spacing;
        l.widths = base.widths;
        l.letters = base.letters;
        l.advances = base.advances;
        l.boxW = base.boxW;
        l.stretch = base.stretch;
        l.variantW = base.variantW;
        l.variantLetters = base.variantLetters;
        l.variantAdvances = base.variantAdvances;
        l.keyWord = base.keyWord;
        l.keyScale = base.keyScale;
        l.rows = rows;
        l.rowWidths = new float[rows.size()];

        for (int r = 0; r < rows.size(); r++) {
            int[] row = rows.get(r);
            float w = l.space * (row.length - 1);

            for (int i : row) {
                w += l.widths[i];
            }

            l.rowWidths[r] = w;
        }

        return l;
    }

    void line(
        GraffitiDraw.Written w,
        Look look,
        Palette palette,
        double[] fills,
        long[] wordStartMs,
        long lineMs,
        long nowMs,
        long posMs,
        Quaternionf toWorld,
        double ex,
        double ey,
        double ez
    ) {
        float exitT = w.fadingMs < 0L ? 0.0F : (float)Easing.clamp01((double)(nowMs - w.fadingMs) / Math.max(1L, w.fadeMs));
        if (!(exitT >= 1.0F)) {
            LyricText.Layout l = w.layout;
            int highlight = highlight(w, look, palette);
            Edge edge = !look.colorFromBlocks && w.canvas != null ? Contrast.edgeOn(look.edge, w.canvas.avgColor()) : look.edge;
            int n = l.words.length;
            WordFill fillKind = LineMotion.pick(look.fill, w.seed);
            Exit exit = LineMotion.pick(look.exit, w.seed);
            this.sink.pxPerUnit = w.pxPerUnit;
            this.sink.beginPlane(toWorld, (float)(w.sx() - ex), (float)(w.sy() - ey), (float)(w.sz() - ez), w.right, w.up, w.blocksPerUnit, w.canvas != null);
            float y = -l.height() / 2.0F;

            for (int r = 0; r < l.rows.size(); r++) {
                float x = MotionDraw.rowStart(l, r, 0.0F, posMs, l.widest() / 2.0F);

                for (int i : l.rows.get(r)) {
                    long since = WordReveal.since(w.revealMs[i], w.holdUntilMs, nowMs);
                    if (since >= 0L && wordStartMs != null && i < wordStartMs.length) {
                        since = Math.max(0L, posMs - wordStartMs[i]);
                    }

                    float slotW = MotionDraw.slotWidth(l, i, posMs);
                    Pose in = WordReveal.spray(look.entrance, since, w.seed);
                    Pose out = InPlace.wordOut(exit, exitT, i, n, w.seed);
                    float a = in.alpha() * out.alpha();
                    if (a > 0.004F) {
                        double fill = fills == null ? 1.0 : (i < fills.length ? fills[i] : 0.0);
                        boolean singing = fill > 0.0 && fill < 1.0;
                        int sung = Theme.alpha(w.sungRgb, a);
                        int colorA = singing ? Theme.alpha(highlight, a) : sung;
                        int colorB = colorA;
                        double sweep = -1.0;
                        float dy = in.dy() + out.dy();
                        float halo = 0.0F;
                        if (singing && fillKind == WordFill.SWEEP) {
                            colorB = sung;
                            sweep = fill;
                        } else if (singing && fillKind == WordFill.BOUNCE) {
                            float ms = wordStartMs != null && i < wordStartMs.length
                                ? (float)(posMs - wordStartMs[i])
                                : (float)(fill * Math.max(1L, lineMs) / Math.max(1, n));
                            dy += LineMotion.fill(WordFill.BOUNCE, (float)fill, ms).dy();
                        } else if (singing && fillKind == WordFill.GLOW) {
                            halo = a;
                        }

                        MotionDraw.word(
                            this.sink,
                            l,
                            i,
                            x,
                            slotW,
                            y,
                            edge,
                            highlight,
                            0.0F,
                            dy,
                            in.scaleX() * out.scaleX(),
                            in.scaleY() * out.scaleY(),
                            in.tiltDeg() + out.tiltDeg(),
                            in.reveal(),
                            colorA,
                            colorB,
                            sweep,
                            halo,
                            posMs
                        );
                    }

                    x += slotW + l.space;
                }

                y += l.rowStep();
            }

            this.sink.endPlane();
        }
    }

    void box(GraffitiDraw.Written w, LineBox b, boolean live, int tint, long nowMs, long posMs, Quaternionf toWorld, double ex, double ey, double ez) {
        LyricText.Layout l = w.layout;
        this.sink.beginPlane(toWorld, (float)(w.sx() - ex), (float)(w.sy() - ey), (float)(w.sz() - ez), w.right, w.up, w.blocksPerUnit, w.canvas != null);
        b.plane.set(this.sink.pose.last().pose());
        this.sink.endPlane();
        b.depthTested = w.canvas != null;
        b.word = w.word;
        float now = 0.0F;

        for (int r = 0; r < l.rows.size(); r++) {
            now = Math.max(now, MotionDraw.rowWidth(l, r, posMs));
        }

        b.w = now;
        b.wideW = l.widest();
        b.wideX = -b.wideW / 2.0F;
        b.posMs = posMs;
        b.h = l.height();
        b.x = -b.w / 2.0F;
        b.y = -b.h / 2.0F;
        b.layout = l;
        b.layoutTop = b.y;
        b.cap = l.size * l.face.capHeight();
        b.pxPerUnit = w.pxPerUnit;
        b.alpha = w.fadingMs < 0L ? 1.0F : 1.0F - (float)Easing.clamp01((double)(nowMs - w.fadingMs) / Math.max(1L, w.fadeMs));
        b.startMs = w.startMs;
        b.text = w.text;
        b.current = live;
        b.stack = w.key;
        b.clipped = w.canvas != null;
        b.clipX0 = w.clipX0 - w.shift / w.blocksPerUnit;
        b.clipX1 = w.clipX1 - w.shift / w.blocksPerUnit;
        b.clipY0 = w.clipY0;
        b.clipY1 = w.clipY1;
        b.tint = tint;
    }

    private static int highlight(GraffitiDraw.Written w, Look look, Palette palette) {
        int h = LyricText.highlight(look, palette);
        if (look.colorFromBlocks && w.canvas != null) {
            if (h != w.highlightIn) {
                w.highlightIn = h;
                w.highlightOut = Contrast.highlightOn(h, w.canvas.avgColor());
            }

            return w.highlightOut;
        } else {
            return h;
        }
    }

    @Environment(EnvType.CLIENT)
    static final class Written {
        final int index;
        final String text;
        final Canvas canvas;
        final LyricText.Layout layout;
        final int word;
        final Object key;
        final float[] right;
        final float[] up;
        final double x;
        final double y;
        final double z;
        final float blocksPerUnit;
        final float pxPerUnit;
        final int sungRgb;
        final long startMs;
        final int seed;
        final long holdUntilMs;
        long fadeMs = 400L;
        final long[] revealMs;
        final float clipX0;
        final float clipY0;
        final float clipX1;
        final float clipY1;
        long fadingMs = -1L;
        int highlightIn = -1;
        int highlightOut;
        Object rowKey;
        float rowEnd;
        float rightEdge;
        float shift;

        double sx() {
            return this.x + this.right[0] * this.shift;
        }

        double sy() {
            return this.y + this.right[1] * this.shift;
        }

        double sz() {
            return this.z + this.right[2] * this.shift;
        }

        Written(
            int index,
            String text,
            Canvas canvas,
            LyricText.Layout layout,
            int word,
            Object key,
            float[] right,
            float[] up,
            double[] origin,
            float blocksPerUnit,
            float pxPerUnit,
            int sungRgb,
            long startMs,
            long holdUntilMs,
            long[] revealMs,
            float offX,
            float offY,
            float halfW,
            float halfH
        ) {
            this.startMs = startMs;
            this.seed = LinePhase.seed(index, startMs);
            this.holdUntilMs = holdUntilMs;
            this.index = index;
            this.text = text;
            this.canvas = canvas;
            this.layout = layout;
            this.word = word;
            this.key = key;
            this.right = right;
            this.up = up;
            this.x = origin[0];
            this.y = origin[1];
            this.z = origin[2];
            this.blocksPerUnit = blocksPerUnit;
            this.pxPerUnit = pxPerUnit;
            this.sungRgb = sungRgb;
            this.revealMs = revealMs;
            this.clipX0 = (-halfW - offX) / blocksPerUnit;
            this.clipX1 = (halfW - offX) / blocksPerUnit;
            this.clipY0 = (-halfH + offY) / blocksPerUnit;
            this.clipY1 = (halfH + offY) / blocksPerUnit;
        }

        void fade(long nowMs, long ms) {
            if (this.fadingMs < 0L) {
                this.fadingMs = nowMs;
                this.fadeMs = ms;
            }
        }

        boolean gone(long nowMs) {
            return this.fadingMs >= 0L && WordReveal.gone(nowMs - this.fadingMs, this.fadeMs);
        }
    }
}

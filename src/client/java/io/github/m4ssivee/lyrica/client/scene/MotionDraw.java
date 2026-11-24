package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.Letters;
import io.github.m4ssivee.lyrica.core.Palette;
import io.github.m4ssivee.lyrica.core.motion.Entrance;
import io.github.m4ssivee.lyrica.core.motion.Exit;
import io.github.m4ssivee.lyrica.core.motion.LineMotion;
import io.github.m4ssivee.lyrica.core.motion.LinePhase;
import io.github.m4ssivee.lyrica.core.motion.Pose;
import io.github.m4ssivee.lyrica.core.motion.StretchLine;
import io.github.m4ssivee.lyrica.core.motion.StretchMotion;
import io.github.m4ssivee.lyrica.core.motion.WordFill;
import io.github.m4ssivee.lyrica.core.scene.WordReveal;
import io.github.m4ssivee.lyrica.core.settings.Edge;
import io.github.m4ssivee.lyrica.core.settings.Look;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class MotionDraw {
    public static final float KEY_SCALE = 1.18F;

    private MotionDraw() {
    }

    public static void line(
        LyricText.Sink sink, LyricText.Layout l, Look look, Palette p, double[] fills, float alpha, float centerX, float top, MotionDraw.Motion m
    ) {
        if (!(alpha <= 0.004F) && !l.rows.isEmpty()) {
            int glow = LyricText.highlight(look, p);
            int n = l.words.length;
            float cap = l.size * l.face.capHeight();
            boolean lineMoved = m != null && (m.lineScale != 1.0F || m.swayDx != 0.0F || m.swayDy != 0.0F);
            if (lineMoved) {
                sink.push(m.swayDx * cap, m.swayDy * cap, centerX, top + l.height() / 2.0F, m.lineScale, m.lineScale, 0.0F);
            }

            long pos = m == null ? Long.MIN_VALUE : m.posMs;
            float y = top;

            for (int r = 0; r < l.rows.size(); r++) {
                float x = rowStart(l, r, centerX, pos, Float.NaN);

                for (int i : l.rows.get(r)) {
                    double fill = fills == null ? 1.0 : (i < fills.length ? fills[i] : 0.0);
                    float dx = 0.0F;
                    float dy = 0.0F;
                    float sx = 1.0F;
                    float sy = 1.0F;
                    float a = alpha;
                    float tilt = 0.0F;
                    float reveal = 1.0F;
                    float halo = 0.0F;
                    if (m != null && m.entranceT < 1.0F) {
                        Pose e = LineMotion.entrance(m.entrance, m.entranceT, i, n, m.seed);
                        dx += e.dx();
                        dy += e.dy() * m.riseShare;
                        sx *= e.scaleX();
                        sy *= e.scaleY();
                        a *= e.alpha();
                        tilt += e.tiltDeg();
                        reveal = e.reveal();
                    }

                    if (m != null && m.exitT > 0.0F) {
                        Pose e = LineMotion.exit(m.exit, m.exitT, i, n, m.seed);
                        dx += e.dx();
                        dy += e.dy();
                        sx *= e.scaleX();
                        sy *= e.scaleY();
                        a *= e.alpha();
                        tilt += e.tiltDeg();
                    }

                    if (m != null && m.revealMs != null) {
                        long since = i < m.revealMs.length ? WordReveal.since(m.revealMs[i], 0L, m.nowMs) : 0L;
                        Pose sp = WordReveal.spray(null, since, m.seed);
                        sx *= sp.scaleX();
                        sy *= sp.scaleY();
                        a *= sp.alpha();
                        if (a <= 0.004F) {
                            x += slotWidth(l, i, pos) + l.space;
                            continue;
                        }
                    }

                    double sweep = -1.0;
                    int colorB;
                    int colorA;
                    if (!(fill >= 1.0) && !(fill <= 0.0)) {
                        colorA = LyricText.wordColor(look, p, fill, a);
                        colorB = colorA;
                        WordFill kind = m == null ? null : m.fill;
                        if (kind == WordFill.SWEEP) {
                            colorB = LyricText.wordColor(look, p, 0.0, a);
                            sweep = fill;
                        }

                        if (kind != null) {
                            Pose f = LineMotion.fill(kind, (float)fill, msSince(m, i, fill, n));
                            dy += f.dy();
                            if (i != l.stretch.word()) {
                                sx *= f.scaleX();
                                sy *= f.scaleY();
                            }

                            if (kind == WordFill.GLOW) {
                                halo = f.alpha() * a;
                            }
                        }
                    } else {
                        colorA = LyricText.wordColor(look, p, fill, a);
                        colorB = colorA;
                    }

                    float slotW = slotWidth(l, i, pos);
                    word(sink, l, i, x, slotW, y, look, glow, dx, dy, sx, sy, tilt, reveal, colorA, colorB, sweep, halo, pos);
                    x += slotW + l.space;
                }

                y += l.rowStep();
            }

            if (lineMoved) {
                sink.pop();
            }
        }
    }

    public static float slotWidth(LyricText.Layout l, int i, long pos) {
        if (i != l.stretch.word()) {
            return l.widths[i];
        }

        float w = l.stretch.width(l.variantW, pos);
        return i == l.keyWord ? w * l.keyScale : w;
    }

    public static float rowStart(LyricText.Layout l, int r, float centerX, long pos, float maxRight) {
        return l.stretch.word() < 0
            ? centerX - l.rowWidths[r] / 2.0F
            : StretchLine.rowStart(centerX, rowWidth(l, r, Long.MIN_VALUE), rowWidth(l, r, pos), maxRight);
    }

    public static float rowWidth(LyricText.Layout l, int r, long pos) {
        int sw = l.stretch.word();
        if (sw < 0) {
            return l.rowWidths[r];
        }

        for (int i : l.rows.get(r)) {
            if (i == sw) {
                return l.stretch.rowWidth(l.rowWidths[r], l.widths[i], l.variantW, i == l.keyWord ? l.keyScale : 1.0F, pos);
            }
        }

        return l.rowWidths[r];
    }

    private static float msSince(MotionDraw.Motion m, int i, double fill, int n) {
        return m.wordStartMs != null && i < m.wordStartMs.length
            ? (float)(m.posMs - m.wordStartMs[i])
            : (float)(fill * Math.max(1L, m.lineEndMs - m.lineStartMs) / Math.max(1, n));
    }

    static void word(
        LyricText.Sink sink,
        LyricText.Layout l,
        int i,
        float slotX,
        float slotW,
        float y,
        Look look,
        int glowRgb,
        float dx,
        float dy,
        float sx,
        float sy,
        float tilt,
        float reveal,
        int colorA,
        int colorB,
        double sweep,
        float halo,
        long pos
    ) {
        word(sink, l, i, slotX, slotW, y, look.edge, glowRgb, dx, dy, sx, sy, tilt, reveal, colorA, colorB, sweep, halo, pos);
    }

    static void word(
        LyricText.Sink sink,
        LyricText.Layout l,
        int i,
        float slotX,
        float slotW,
        float y,
        Edge edge,
        int glowRgb,
        float dx,
        float dy,
        float sx,
        float sy,
        float tilt,
        float reveal,
        int colorA,
        int colorB,
        double sweep,
        float halo,
        long pos
    ) {
        if (colorA >>> 24 >= 4 || colorB >>> 24 >= 4) {
            boolean stretched = i == l.stretch.word() && l.variantW != null && l.stretch.letter() >= 0;
            String text = l.words[i];
            float k = i == l.keyWord ? l.keyScale : 1.0F;
            float boxW = stretched ? slotW / k : l.boxW[i];
            float boxX = slotX + (slotW - boxW) / 2.0F;
            float cap = l.size * l.face.capHeight();
            boolean moved = dx != 0.0F || dy != 0.0F || sx * k != 1.0F || sy * k != 1.0F || tilt != 0.0F;
            if (moved) {
                sink.push(dx * cap, dy * cap, slotX + slotW / 2.0F, y + l.size / 2.0F, sx * k, sy * k, tilt);
            }

            String[] letters = l.letters == null ? null : l.letters[i];
            if (stretched) {
                stretched(sink, l, i, boxX, y, edge, glowRgb, reveal, colorA, colorB, sweep, halo, pos);
            } else if (letters != null) {
                float[] adv = l.advances[i];
                int n = letters.length;
                int shown = reveal >= 1.0F ? n : LinePhase.revealedLetters(reveal, n);
                float lx = boxX;

                for (int j = 0; j < shown; j++) {
                    EdgeDraw.halo(sink, l.face, letters[j], lx, y, l.size, glowRgb, halo);
                    EdgeDraw.piece(sink, l.face, letters[j], lx, y, l.size, letterColor(j, n, sweep, colorA, colorB), edge, glowRgb);
                    lx += adv[j] + l.spacing;
                }
            } else if (!(reveal >= 1.0F) || !(sweep < 0.0) && colorA != colorB) {
                MotionDraw.Pieces pc = pieces(sink, l, i, false, 0);
                int n = pc.letters();
                int shown = reveal >= 1.0F ? n : LinePhase.revealedLetters(reveal, n);
                int split = sweep < 0.0 ? n : LinePhase.sungLetters(sweep, n);
                EdgeDraw.halo(sink, l.face, pc.prefix[shown], boxX, y, l.size, glowRgb, halo);
                if (shown >= n && sweep >= 0.0 && sweep < 1.0 && n > 0) {
                    int whole = (int)Math.clamp(Math.floor(sweep * n), 0.0, n - 1);
                    if (whole > 0) {
                        EdgeDraw.piece(sink, l.face, pc.prefix[whole], boxX, y, l.size, colorA, edge, glowRgb);
                    }

                    EdgeDraw.piece(
                        sink, l.face, pc.letter[whole], boxX + pc.prefixW[whole], y, l.size, letterColor(whole, n, sweep, colorA, colorB), edge, glowRgb
                    );
                    if (whole + 1 < n) {
                        EdgeDraw.piece(sink, l.face, pc.suffix[whole + 1], boxX + pc.prefixW[whole + 1], y, l.size, colorB, edge, glowRgb);
                    }
                } else if (shown >= n && split < n && split > 0) {
                    EdgeDraw.piece(sink, l.face, pc.prefix[split], boxX, y, l.size, colorA, edge, glowRgb);
                    EdgeDraw.piece(sink, l.face, pc.suffix[split], boxX + pc.prefixW[split], y, l.size, colorB, edge, glowRgb);
                } else {
                    int c = split >= shown ? colorA : colorB;
                    EdgeDraw.piece(sink, l.face, pc.prefix[shown], boxX, y, l.size, c, edge, glowRgb);
                }
            } else {
                EdgeDraw.halo(sink, l.face, text, boxX, y, l.size, glowRgb, halo);
                EdgeDraw.piece(sink, l.face, text, boxX, y, l.size, colorA, edge, glowRgb);
            }

            if (moved) {
                sink.pop();
            }
        }
    }

    static int letterColor(int j, int n, double sweep, int colorA, int colorB) {
        if (!(sweep < 0.0) && colorA != colorB) {
            double t = Math.clamp(sweep * n - j, 0.0, 1.0);
            return t >= 1.0 ? colorA : (t <= 0.0 ? colorB : mix(colorB, colorA, (float)t));
        } else {
            return colorA;
        }
    }

    private static int mix(int a, int b, float t) {
        int out = 0;

        for (int shift = 0; shift < 32; shift += 8) {
            int ca = a >>> shift & 0xFF;
            int cb = b >>> shift & 0xFF;
            out |= (Math.round(ca + (cb - ca) * t) & 0xFF) << shift;
        }

        return out;
    }

    private static void stretched(
        LyricText.Sink sink,
        LyricText.Layout l,
        int i,
        float boxX,
        float y,
        Edge edge,
        int glowRgb,
        float reveal,
        int colorA,
        int colorB,
        double sweep,
        float halo,
        long pos
    ) {
        StretchLine st = l.stretch;
        MotionDraw.Pieces pc = pieces(sink, l, i, true, 0);
        int n = pc.letters();
        int at = Math.clamp(st.letter(), 0, Math.max(n - 1, 0));
        int shown = reveal >= 1.0F ? n : LinePhase.revealedLetters(reveal, n);
        float copyW = st.copyWidth(l.variantW);
        float push = StretchMotion.following(copyW, st.grown(pos));
        float origX = boxX + pc.prefixW[at] + at * l.spacing;
        if (at < shown) {
            int c = letterColor(at, n, sweep, colorA, colorB);

            for (int kk = st.maxExtra(); kk >= 1; kk--) {
                float a = st.alpha(kk, pos);
                if (!(a <= 0.004F)) {
                    float cx = StretchMotion.copyX(origX, copyW, kk, st.out(kk, pos));
                    EdgeDraw.halo(sink, l.face, st.copy(), cx, y, l.size, glowRgb, halo * a);
                    EdgeDraw.piece(sink, l.face, st.copy(), cx, y, l.size, Theme.fade(c, a), edge, glowRgb);
                }
            }
        }

        for (int j = 0; j < shown; j++) {
            float lx = boxX + pc.prefixW[j] + j * l.spacing + (j > at ? push : 0.0F);
            EdgeDraw.halo(sink, l.face, pc.letter[j], lx, y, l.size, glowRgb, halo);
            EdgeDraw.piece(sink, l.face, pc.letter[j], lx, y, l.size, letterColor(j, n, sweep, colorA, colorB), edge, glowRgb);
        }
    }

    private static MotionDraw.Pieces pieces(LyricText.Sink sink, LyricText.Layout l, int i, boolean stretched, int v) {
        if (stretched) {
            if (l.variantPieces == null) {
                l.variantPieces = new MotionDraw.Pieces[l.stretch.variantCount()];
            }

            MotionDraw.Pieces p = l.variantPieces[v];
            if (p == null) {
                p = l.variantPieces[v] = new MotionDraw.Pieces(sink, l, l.stretch.variant(v));
            }

            return p;
        } else {
            if (l.wordPieces == null) {
                l.wordPieces = new MotionDraw.Pieces[l.words.length];
            }

            MotionDraw.Pieces p = l.wordPieces[i];
            if (p == null) {
                p = l.wordPieces[i] = new MotionDraw.Pieces(sink, l, l.words[i]);
            }

            return p;
        }
    }

    @Environment(EnvType.CLIENT)
    public static final class Motion {
        public Entrance entrance = Entrance.RISE;
        public float entranceT = 1.0F;
        public Exit exit = Exit.FADE;
        public float exitT = 0.0F;
        public WordFill fill = WordFill.SWEEP;
        public int seed;
        public float lineScale = 1.0F;
        public float swayDx;
        public float swayDy;
        public float riseShare = 1.0F;
        public long posMs;
        public long lineStartMs;
        public long lineEndMs;
        public long[] wordStartMs;
        public long[] revealMs;
        public long nowMs;
    }

    @Environment(EnvType.CLIENT)
    static final class Pieces {
        final String[] prefix;
        final String[] suffix;
        final String[] letter;
        final float[] prefixW;

        Pieces(LyricText.Sink sink, LyricText.Layout l, String s) {
            int[] b = Letters.bounds(s);
            int n = b.length - 1;
            this.prefix = new String[n + 1];
            this.suffix = new String[n + 1];
            this.prefixW = new float[n + 1];
            this.letter = new String[n];

            for (int k = 0; k < n; k++) {
                this.letter[k] = s.substring(b[k], b[k + 1]);
            }

            for (int k = 0; k <= n; k++) {
                this.prefix[k] = s.substring(0, b[k]);
                this.suffix[k] = s.substring(b[k]);
                this.prefixW[k] = sink.width(l.face, this.prefix[k], l.size);
            }
        }

        int letters() {
            return this.prefix.length - 1;
        }
    }
}

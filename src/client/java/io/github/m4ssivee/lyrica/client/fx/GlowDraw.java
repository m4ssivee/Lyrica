package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.client.scene.LyricText;
import io.github.m4ssivee.lyrica.client.scene.MotionDraw;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import io.github.m4ssivee.lyrica.core.fx.GlowCurve;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
final class GlowDraw {
    private static final float WIDE_CAPS = 2.2F;
    private static final Vector3f CENTRE = new Vector3f();
    private static String glowText;
    private static int glowWord = -1;
    private static int tailWord = -1;
    private static long tailFromMs;

    private GlowDraw() {
    }

    static void world(IconDraw d, LineBox b, double[] fills, float level, int rgb) {
        LyricText.Layout l = b.layout;
        if (!(level <= 0.0F) && l != null && fills != null) {
            long now = System.currentTimeMillis();
            int singing = -1;
            for (int i = 0; i < fills.length && i < l.words.length; i++) {
                if (fills[i] > 0.0 && fills[i] < 1.0) {
                    singing = i;
                    break;
                }
            }

            if (b.text != null && !b.text.equals(glowText)) {
                glowText = b.text;
                glowWord = -1;
                tailWord = -1;
            }

            if (glowWord >= 0 && glowWord != singing && glowWord < fills.length && fills[glowWord] >= 1.0) {
                tailWord = glowWord;
                tailFromMs = now;
            }

            glowWord = singing;
            if (singing >= 0) {
                one(d, b, singing, GlowCurve.strength(fills[singing], -1L), level, rgb);
            }

            if (tailWord >= 0 && tailWord != singing) {
                float s = GlowCurve.strength(1.0, now - tailFromMs);
                if (s > 0.0F) {
                    one(d, b, tailWord, s, level, rgb);
                } else {
                    tailWord = -1;
                }
            }
        }
    }

    private static void one(IconDraw d, LineBox b, int i, float strength, float level, int rgb) {
        LyricText.Layout l = b.layout;
        // a one-word box (Graffiti) glows only for its own word
        if (b.word >= 0 && b.word != i) {
            return;
        }

        Vector3f c = CENTRE;
        if (!wordCentre(b, i, c)) {
            return;
        }

        float a = GlowCurve.PEAK * level * b.alpha * strength;
        float h = WIDE_CAPS * b.cap;
        float w = Math.max(h, MotionDraw.slotWidth(l, i, b.posMs) + 1.2F * b.cap);
        d.world(b.plane, true, IconDraw.glow(w * b.pxPerUnit), c.x, c.y, w, h, 0.0F, IconDraw.argb(rgb, a));
    }

    static boolean wordCentre(LineBox b, int i, Vector3f out) {
        out.set(b.x + b.w / 2.0F, b.y + b.h / 2.0F, 0.0F);
        LyricText.Layout l = b.layout;
        if (l != null && l.rows != null && i >= 0 && i < l.words.length) {
            float y = b.layoutTop;

            for (int r = 0; r < l.rows.size(); r++) {
                float x = MotionDraw.rowStart(l, r, 0.0F, b.posMs, Float.NaN);

                for (int k : l.rows.get(r)) {
                    float w = MotionDraw.slotWidth(l, k, b.posMs);
                    if (k == i) {
                        out.set(x + w / 2.0F, y + l.size / 2.0F, 0.0F);
                        return true;
                    }

                    x += w + l.space;
                }

                y += l.rowStep();
            }

            return false;
        } else {
            return false;
        }
    }
}

package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.client.scene.LyricText;
import io.github.m4ssivee.lyrica.client.scene.MotionDraw;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
final class GlowDraw {
    private static final float PEAK = 0.3F;
    private static final float WIDE_CAPS = 2.2F;
    private static final Vector3f CENTRE = new Vector3f();

    private GlowDraw() {
    }

    static void world(IconDraw d, LineBox b, double[] fills, float level, int rgb) {
        LyricText.Layout l = b.layout;
        if (!(level <= 0.0F) && l != null && fills != null) {
            for (int i = 0; i < fills.length && i < l.words.length; i++) {
                double f = fills[i];
                if (!(f <= 0.0) && !(f >= 1.0)) {
                    float a = 0.3F * level * b.alpha * (float)Math.sqrt(Math.sin(Math.PI * f));
                    Vector3f c = CENTRE;
                    if (!wordCentre(b, i, c)) {
                        return;
                    }

                    float h = 2.2F * b.cap;
                    float w = Math.max(h, MotionDraw.slotWidth(l, i, b.posMs) + 1.2F * b.cap);
                    d.world(b.plane, true, IconDraw.glow(w * b.pxPerUnit), c.x, c.y, w, h, 0.0F, IconDraw.argb(rgb, a));
                    return;
                }
            }
        }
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

            return true;
        } else {
            return true;
        }
    }
}

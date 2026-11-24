package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.settings.Edge;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class EdgeDraw {
    private static final int OUTLINE = -804516332;
    private static final int[][] RING8 = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final float[] GLOW_COS = new float[12];
    private static final float[] GLOW_SIN = new float[12];

    private EdgeDraw() {
    }

    static void piece(LyricText.Sink sink, Fonts.Face face, String s, float x, float y, float size, int argb, Edge edge, int glowRgb) {
        float a = (float)Math.sqrt((argb >>> 24) / 255.0F);
        sink.begin(face, s, x, y, size);
        switch (edge) {
            case SHADOW:
                float d = Math.max(1.0F, size * 0.06F);
                sink.copy(d, d, Theme.alpha(0, 0.3F * a));
                sink.copy(d * 0.55F, d * 0.55F, Theme.alpha(0, 0.25F * a));
                break;
            case OUTLINE:
                float t = Math.max(1.0F, size * 0.035F);
                int c = Theme.fade(-804516332, a);

                for (int[] o : RING8) {
                    sink.copy(o[0] * t, o[1] * t, c);
                }
                break;
            case GLOW:
                float r = Math.max(1.5F, size * 0.08F);
                if (sink.fewerCopies()) {
                    int outer = Theme.alpha(glowRgb, 0.14F * a);
                    int inner = Theme.alpha(glowRgb, 0.16F * a);

                    for (int[] o : RING8) {
                        float k = o[0] != 0 && o[1] != 0 ? 0.7071F : 1.0F;
                        sink.copy(o[0] * r * k, o[1] * r * k, outer);
                    }

                    for (int i = 0; i < 4; i++) {
                        sink.copy(RING8[i][0] * r * 0.45F, RING8[i][1] * r * 0.45F, inner);
                    }
                } else {
                    int outer = Theme.alpha(glowRgb, 0.1F * a);
                    int inner = Theme.alpha(glowRgb, 0.12F * a);

                    for (int i = 0; i < 12; i++) {
                        sink.copy(GLOW_COS[i] * r, GLOW_SIN[i] * r, outer);
                    }

                    for (int[] o : RING8) {
                        sink.copy(o[0] * r * 0.45F, o[1] * r * 0.45F, inner);
                    }
                }
            case NONE:
        }

        sink.main(argb);
        sink.end();
    }

    static void halo(LyricText.Sink sink, Fonts.Face face, String s, float x, float y, float size, int rgb, float strength) {
        if (!(strength <= 0.01F)) {
            float r = Math.max(2.0F, size * 0.1F);
            int outer = Theme.alpha(rgb, 0.22F * strength);
            int inner = Theme.alpha(rgb, 0.3F * strength);
            sink.begin(face, s, x, y, size);
            if (sink.fewerCopies()) {
                for (int[] o : RING8) {
                    float k = o[0] != 0 && o[1] != 0 ? 0.7071F : 1.0F;
                    sink.copy(o[0] * r * k, o[1] * r * k, outer);
                }
            } else {
                for (int i = 0; i < 12; i++) {
                    sink.copy(GLOW_COS[i] * r, GLOW_SIN[i] * r, outer);
                }
            }

            for (int i = 0; i < 4; i++) {
                sink.copy(RING8[i][0] * r * 0.5F, RING8[i][1] * r * 0.5F, inner);
            }

            sink.end();
        }
    }

    static {
        for (int i = 0; i < 12; i++) {
            GLOW_COS[i] = (float)Math.cos(i * Math.PI / 6.0);
            GLOW_SIN[i] = (float)Math.sin(i * Math.PI / 6.0);
        }
    }
}

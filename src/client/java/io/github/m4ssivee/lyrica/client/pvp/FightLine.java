package io.github.m4ssivee.lyrica.client.pvp;

import io.github.m4ssivee.lyrica.client.scene.LyricText;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.pvp.ClearSpace;
import io.github.m4ssivee.lyrica.core.pvp.FightLayout;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class FightLine {
    private static final float SIZE = 9.0F;
    private static final float GAP_FROM_BOTTOM = 52.0F;
    private static final float TAG_MS = 2000.0F;
    private static final String[] NONE = new String[0];
    private static String tag;
    private static String[] cachedWords;
    private static Fonts.Face cachedFace;
    private static int cachedW = -1;
    private static float[] cachedWidths = new float[0];
    private static float cachedSpace;
    private static FightLayout.Layout cachedLayout = new FightLayout.Layout(FightLayout.BASE, new int[] {0});

    private FightLine() {
    }

    public static void draw(GuiGraphics g, PlaybackView v, Look look, float a, boolean line, int clearLevel, long fightAgeMs) {
        if (!(a <= 0.004F)) {
            int w = g.guiWidth();
            int h = g.guiHeight();
            String[] words = line ? v.words() : NONE;
            double[] fills = v.fills();
            Fonts.Face face = Fonts.of(look.font);
            if (words != cachedWords || face != cachedFace || w != cachedW) {
                // measured once per line, not every frame
                cachedWords = words;
                cachedFace = face;
                cachedW = w;
                cachedWidths = new float[words.length];
                for (int i = 0; i < words.length; i++) {
                    cachedWidths[i] = Draw.width(face, words[i], FightLayout.BASE);
                }
                cachedSpace = Draw.width(face, " ", FightLayout.BASE);
                cachedLayout = FightLayout.of(cachedWidths, cachedSpace, w - 20.0F);
            }

            FightLayout.Layout layout = cachedLayout;
            float size = layout.size();
            float k = size / FightLayout.BASE;
            int rows = layout.rowStarts().length;
            float rowH = size + 4.0F;
            float y = FightLayout.bottomY(h) - size - (rows - 1) * rowH;
            float widest = 0.0F;
            for (int r = 0; r < rows; r++) {
                widest = Math.max(widest, rowWidth(layout, r, words.length) * k);
            }

            int rad = ClearSpace.radius(clearLevel, h);
            float blockH = rows * rowH - 4.0F;
            if (words.length > 0 && !ClearSpace.hits(w / 2, h / 2, rad, (w - widest) / 2.0F - 3.0F, y - 2.0F, widest + 6.0F, blockH + 4.0F)) {
                Draw.rounded(g, new Rect((w - widest) / 2.0F - 6.0F, y - 3.0F, widest + 12.0F, blockH + 6.0F), 4.0F, Theme.alpha(0, 0.35F * a));

                for (int r = 0; r < rows; r++) {
                    int from = layout.rowStarts()[r];
                    int to = r + 1 < rows ? layout.rowStarts()[r + 1] : words.length;
                    float x = (w - rowWidth(layout, r, words.length) * k) / 2.0F;
                    float ry = y + r * rowH;
                    for (int i = from; i < to; i++) {
                        double f = fills != null && i < fills.length ? fills[i] : 1.0;
                        Draw.text(g, face, words[i], x, ry, size, LyricText.wordColor(look, v.palette(), f, a));
                        x += (cachedWidths[i] + cachedSpace) * k;
                    }
                }
            }

            if ((float)fightAgeMs < 2000.0F) {
                drawTag(g, w, y, a * Math.min(1.0F, (2000.0F - (float)fightAgeMs) / 300.0F), words.length > 0 ? widest : 0.0F);
            }
        }
    }

    private static float rowWidth(FightLayout.Layout layout, int r, int n) {
        int from = layout.rowStarts()[r];
        int to = r + 1 < layout.rowStarts().length ? layout.rowStarts()[r + 1] : n;
        float total = 0.0F;
        for (int i = from; i < to && i < cachedWidths.length; i++) {
            total += cachedWidths[i] + (i > from ? cachedSpace : 0.0F);
        }
        return total;
    }

    private static void drawTag(GuiGraphics g, int w, float lineY, float a, float lineW) {
        if (tag == null) {
            tag = I18n.get("lyrica.pvp.tag");
        }

        float tw = Draw.width(Fonts.Face.UI_BOLD, tag, 7.0F) + 8.0F;
        float x = lineW > 0.0F ? (w - lineW) / 2.0F - 10.0F - tw : (w - tw) / 2.0F;
        Rect box = new Rect(x, lineY - 1.0F, tw, 11.0F);
        Draw.rounded(g, box, 3.0F, Theme.alpha(-34235, 0.85F * a));
        Draw.text(g, Fonts.Face.UI_BOLD, tag, x + 4.0F, lineY + 1.0F, 7.0F, Theme.alpha(-15069946, a));
    }
}

package io.github.m4ssivee.lyrica.client.pvp;

import io.github.m4ssivee.lyrica.client.scene.LyricText;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.pvp.ClearSpace;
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

    private FightLine() {
    }

    public static void draw(GuiGraphics g, PlaybackView v, Look look, float a, boolean line, int clearLevel, long fightAgeMs) {
        if (!(a <= 0.004F)) {
            int w = g.guiWidth();
            int h = g.guiHeight();
            float y = h - 52.0F - 9.0F;
            String[] words = line ? v.words() : NONE;
            double[] fills = v.fills();
            Fonts.Face face = Fonts.of(look.font);
            float total = 0.0F;
            float space = Draw.width(face, " ", 9.0F);

            for (int i = 0; i < words.length; i++) {
                total += Draw.width(face, words[i], 9.0F) + (i > 0 ? space : 0.0F);
            }

            float x = (w - total) / 2.0F;
            int r = ClearSpace.radius(clearLevel, h);
            if (words.length > 0 && !ClearSpace.hits(w / 2, h / 2, r, x - 3.0F, y - 2.0F, total + 6.0F, 13.0F)) {
                Draw.rounded(g, new Rect(x - 6.0F, y - 3.0F, total + 12.0F, 15.0F), 4.0F, Theme.alpha(0, 0.35F * a));

                for (int i = 0; i < words.length; i++) {
                    double f = fills != null && i < fills.length ? fills[i] : 1.0;
                    Draw.text(g, face, words[i], x, y, 9.0F, LyricText.wordColor(look, v.palette(), f, a));
                    x += Draw.width(face, words[i], 9.0F) + space;
                }
            }

            if ((float)fightAgeMs < 2000.0F) {
                drawTag(g, w, y, a * Math.min(1.0F, (2000.0F - (float)fightAgeMs) / 300.0F), words.length > 0 ? total : 0.0F);
            }
        }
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

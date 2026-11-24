package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.pvp.ClearSpace;
import io.github.m4ssivee.lyrica.core.pvp.FightStyle;
import io.github.m4ssivee.lyrica.core.settings.Settings;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class PvpPreview extends Widget {
    private static final float RADIUS = 16.0F;
    private static final float SLOT = 22.0F;
    private static final int DOTS = 48;
    private final String inFight = I18n.get("lyrica.pvp.inFight");
    private final String kept = I18n.get("lyrica.pvp.keptClear");
    private final String[] words = I18n.get("lyrica.pvp.sample").split(" ");

    PvpPreview(Rect bounds) {
        super(bounds);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        Settings s = Session.get().settings();
        float horizon = this.bounds.y() + this.bounds.h() * 0.56F;
        Draw.gradient(g, new Rect(this.bounds.x(), this.bounds.y(), this.bounds.w(), horizon - this.bounds.y()), 0.0F, -14930091, -11841654, false);
        Draw.gradient(g, new Rect(this.bounds.x(), horizon, this.bounds.w(), this.bounds.bottom() - horizon), 0.0F, -14207444, -15195621, false);
        Draw.ring(g, this.bounds, 16.0F, 1.0F, Theme.white(0.07F));
        float cx = this.bounds.centerX();
        float cy = this.bounds.y() + this.bounds.h() * 0.46F;
        int r = ClearSpace.radius(s.clearSpace, Math.round(this.bounds.h()));
        if (r > 0) {
            for (int i = 0; i < 48; i += 2) {
                double t = i * Math.PI * 2.0 / 48.0;
                Draw.fill(g, cx + (float)Math.cos(t) * r - 1.0F, cy + (float)Math.sin(t) * r - 1.0F, 2.0F, 2.0F, Theme.white(0.7F));
            }

            float kw = Draw.width(Fonts.Face.UI_BOLD, this.kept, 11.0F) + 16.0F;
            float ky = Math.max(this.bounds.y() + 40.0F, cy - r - 30.0F);
            Draw.rounded(g, new Rect(cx - kw / 2.0F, ky, kw, 20.0F), 5.0F, -1509949440);
            Draw.text(g, Fonts.Face.UI_BOLD, this.kept, cx - kw / 2.0F + 8.0F, ky + 4.5F, 11.0F, -789256);
        }

        Draw.fill(g, cx - 9.0F, cy - 1.0F, 18.0F, 2.0F, -789256);
        Draw.fill(g, cx - 1.0F, cy - 9.0F, 2.0F, 18.0F, -789256);
        float pw = Draw.width(Fonts.Face.UI_BOLD, this.inFight, 11.0F) + 18.0F;
        Rect pill = new Rect(this.bounds.x() + 14.0F, this.bounds.y() + 12.0F, pw, 22.0F);
        Draw.rounded(g, pill, 11.0F, -1207301102);
        Draw.text(g, Fonts.Face.UI_BOLD, this.inFight, pill.x() + 9.0F, pill.y() + 5.5F, 11.0F, -19569);
        float hotbarW = 222.0F;
        float hx = cx - hotbarW / 2.0F;
        float hy = this.bounds.bottom() - 14.0F - 22.0F;

        for (int i = 0; i < 9; i++) {
            Rect slot = new Rect(hx + i * 25.0F, hy, 22.0F, 22.0F);
            Draw.fill(g, slot.x(), slot.y(), 22.0F, 22.0F, Integer.MIN_VALUE);
            Draw.ring(g, slot, 0.0F, 2.0F, Theme.white(0.75F));
        }

        if (s.fightStyle == FightStyle.SMALL_LINE) {
            this.drawLine(g, cx, hy - 32.0F, 14.0F, 1.0F, nowMs);
        } else if (s.fightStyle == FightStyle.FADED) {
            this.drawLine(g, cx, this.bounds.y() + this.bounds.h() * 0.2F, 20.0F, 0.35F, nowMs);
        }
    }

    private void drawLine(GuiGraphics g, float cx, float y, float size, float a, long nowMs) {
        float space = Draw.width(Fonts.Face.BOLD, " ", size);
        float total = -space;

        for (String w : this.words) {
            total += Draw.width(Fonts.Face.BOLD, w, size) + space;
        }

        float x = cx - total / 2.0F;

        for (int i = 0; i < this.words.length; i++) {
            int rgb = i < 3 ? 16777215 : (i == 3 ? 16757647 : 16777215);
            float wa = i <= 3 ? a : a * 0.62F;
            Draw.text(g, Fonts.Face.BOLD, this.words[i], x, y, size, Theme.alpha(rgb, wa));
            x += Draw.width(Fonts.Face.BOLD, this.words[i], size) + space;
        }
    }
}

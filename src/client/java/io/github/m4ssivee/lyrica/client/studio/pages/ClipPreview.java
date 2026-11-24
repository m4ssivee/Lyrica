package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.clip.ClipHud;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.clip.FrameGuide;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class ClipPreview extends Widget {
    private static final float RADIUS = 16.0F;
    private final String sample = I18n.get("lyrica.clip.sample");

    ClipPreview(Rect bounds) {
        super(bounds);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        Draw.gradient(g, this.bounds, 16.0F, -14011568, -15460314, false);
        Draw.ring(g, this.bounds, 16.0F, 1.0F, Theme.white(0.07F));
        Rect screen = this.bounds.inset(12.0F);
        FrameGuide guide = Session.get().settings().clipGuide;
        Rect room = screen;
        if (guide != FrameGuide.OFF) {
            ClipHud.drawGuide(g, screen, guide, true, 11.0F);
            Rect safe = guide.safe(Math.round(screen.w()), Math.round(screen.h()));
            room = new Rect(screen.x() + safe.x(), screen.y() + safe.y(), safe.w(), safe.h());
        }

        float size = Math.min(22.0F, (room.w() - 24.0F) / Math.max(1.0F, Draw.width(Fonts.Face.BOLD, this.sample, 1.0F)));
        float w = Draw.width(Fonts.Face.BOLD, this.sample, size);
        Draw.text(g, Fonts.Face.BOLD, this.sample, room.centerX() - w / 2.0F, room.bottom() - size - 18.0F, size, -789256);
    }
}

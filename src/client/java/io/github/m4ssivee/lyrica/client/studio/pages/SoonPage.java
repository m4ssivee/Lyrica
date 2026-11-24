package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public final class SoonPage implements Page {
    private final String id;
    private final String title;
    private final String message;
    private final boolean available;

    public SoonPage(String id, String title, String message, boolean available) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.available = available;
    }

    @Override
    public String id() {
        return this.id;
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public boolean available() {
        return this.available;
    }

    @Override
    public void build(Rect area, List<Widget> out) {
        out.add(
            new Widget(area) {
                @Override
                public void render(GuiGraphics g, double mx, double my, long nowMs) {
                    Draw.text(g, Fonts.Face.BOLD, SoonPage.this.title, this.bounds.x(), this.bounds.y() + 9.5F, 17.0F, -789256);
                    Rect box = new Rect(this.bounds.x(), this.bounds.y() + 46.0F, this.bounds.w(), this.bounds.h() - 46.0F);
                    Draw.rounded(g, box, 16.0F, -15394521);
                    Draw.ring(g, box, 16.0F, 1.0F, Theme.white(0.07F));
                    Draw.text(
                        g,
                        Fonts.Face.UI_BOLD,
                        SoonPage.this.message,
                        box.centerX() - Draw.width(Fonts.Face.UI_BOLD, SoonPage.this.message, 14.0F) / 2.0F,
                        box.centerY() - 7.0F,
                        14.0F,
                        -5656899
                    );
                }
            }
        );
    }
}

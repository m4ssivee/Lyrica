package io.github.m4ssivee.lyrica.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public class Card extends Widget {
    private static final float RADIUS = 14.0F;
    private static final float PAD_X = 14.0F;
    private static final float PAD_Y = 12.0F;
    private final String title;
    private final String subtitle;
    private final BooleanSupplier selected;
    private final Runnable onClick;
    private final Anim chosen;
    private Fonts.Face sampleFace;
    private String sample;
    private float sampleSize;
    private String badge;

    public Card(Rect bounds, String title, String subtitle, BooleanSupplier selected, Runnable onClick) {
        super(bounds);
        this.title = title;
        this.subtitle = subtitle;
        this.selected = selected;
        this.onClick = onClick;
        this.chosen = new Anim(selected.getAsBoolean() ? 1.0F : 0.0F);
    }

    public Card sample(Fonts.Face face, String text, float size) {
        this.sampleFace = face;
        this.sample = text;
        this.sampleSize = size;
        return this;
    }

    public Card badge(String text) {
        this.badge = text;
        return this;
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        float h = this.hoverAmount(mx, my, nowMs);
        this.chosen.target(this.selected.getAsBoolean() ? 1.0F : 0.0F);
        float sel = this.chosen.get(nowMs);
        int base = Theme.mix(-15394521, -14933710, h);
        Draw.rounded(g, this.bounds, 14.0F, Theme.mix(base, -14016734, sel));
        Draw.ring(g, this.bounds, 14.0F, 2.0F, Theme.mix(Theme.white(0.08F + 0.08F * h), -34235, sel));
        if (this.sample != null) {
            Draw.text(g, this.sampleFace, this.sample, this.bounds.x() + 14.0F, this.bounds.y() + 12.0F + 2.0F, this.sampleSize, -789256);
        }

        float bottom = this.bounds.bottom() - 12.0F;
        Draw.text(g, Fonts.Face.UI, this.subtitle, this.bounds.x() + 14.0F, bottom - 12.5F, 12.0F, Theme.mix(-5656899, -19569, sel));
        Draw.text(g, Fonts.Face.UI_BOLD, this.title, this.bounds.x() + 14.0F, bottom - 32.0F, 13.5F, -789256);
        if (this.badge != null && sel > 0.0F) {
            float size = 10.5F;
            float w = Draw.width(Fonts.Face.UI_BOLD, this.badge, size) + 14.0F;
            Rect pill = new Rect(this.bounds.right() - 8.0F - w, this.bounds.y() + 8.0F, w, 19.0F);
            Draw.rounded(g, pill, pill.h() / 2.0F, Theme.fade(-34235, sel));
            Draw.text(g, Fonts.Face.UI_BOLD, this.badge, pill.x() + 7.0F, pill.centerY() - size / 2.0F, size, Theme.fade(-15069946, sel));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
            this.onClick.run();
            return true;
        } else {
            return false;
        }
    }
}

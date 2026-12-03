package io.github.m4ssivee.lyrica.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public class Button extends Widget {
    private final String label;
    private final Runnable action;
    private final Button.Style style;
    private final Anim press = new Anim(0.0F);
    private boolean held;

    public Button(Rect bounds, String label, Button.Style style, Runnable action) {
        super(bounds);
        this.label = label;
        this.style = style;
        this.action = action;
    }

    public Button(Rect bounds, String label, Runnable action) {
        this(bounds, label, Button.Style.SECONDARY, action);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        float h = this.hoverAmount(mx, my, nowMs);
        this.press.target(this.held && this.contains(mx, my) ? 1.0F : 0.0F);
        float p = this.press.get(nowMs);
        float sink = 1.0F - 0.035F * p;
        Rect r = new Rect(
            this.bounds.centerX() - this.bounds.w() * sink / 2.0F,
            this.bounds.centerY() - this.bounds.h() * sink / 2.0F,
            this.bounds.w() * sink,
            this.bounds.h() * sink
        );
        int text = -789256;
        switch (this.style) {
            case PRIMARY:
                Draw.rounded(g, r, 12.0F, Theme.mix(-34235, -27546, h * 0.6F - p * 0.4F));
                text = -15069946;
                break;
            case SECONDARY:
                Draw.rounded(g, r, 12.0F, Theme.white(0.04F + 0.05F * h + 0.03F * p));
                Draw.ring(g, r, 12.0F, 1.0F, Theme.white(0.12F + 0.1F * h));
                break;
            case QUIET:
                Draw.rounded(g, r, 12.0F, Theme.white(0.06F * h + 0.04F * p));
        }

        float size = 13.0F;
        Fonts.Face face = Fonts.Face.UI_BOLD;
        Draw.text(g, face, this.label, r.centerX() - Draw.width(face, this.label, size) / 2.0F, r.centerY() - size / 2.0F, size, text);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
            this.held = true;
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (!this.held) {
            return false;
        }

        this.held = false;
        if (this.contains(mx, my)) {
            this.action.run();
        }

        return true;
    }

    @Environment(EnvType.CLIENT)
    public enum Style {
        PRIMARY,
        SECONDARY,
        QUIET;
    }
}

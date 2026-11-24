package io.github.m4ssivee.lyrica.client.ui;

import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public final class Tooltip {
    private static final long DELAY_MS = 450L;
    private static final float SIZE = 12.0F;
    private static final float PAD_X = 9.0F;
    private static final float H = 26.0F;
    private static final float GAP = 6.0F;
    private final Anim shown = new Anim(0.0F);
    private Widget target;
    private long since;
    private String text = "";
    private Rect anchor = new Rect(0.0F, 0.0F, 0.0F, 0.0F);

    public void update(Widget hovered, long nowMs) {
        Widget withTip = hovered != null && hovered.hint() != null ? hovered : null;
        if (withTip != this.target) {
            this.target = withTip;
            this.since = nowMs;
        }

        boolean show = this.target != null && nowMs - this.since >= 450L;
        if (show) {
            this.text = this.target.hint();
            this.anchor = this.target.bounds;
        }

        this.shown.target(show ? 1.0F : 0.0F);
    }

    public void render(GuiGraphics g, long nowMs) {
        float a = this.shown.get(nowMs);
        if (!(a <= 0.0F) && !this.text.isEmpty()) {
            float w = Draw.width(Fonts.Face.UI, this.text, 12.0F) + 18.0F;
            float x = Math.max(8.0F, Math.min(1272.0F - w, this.anchor.centerX() - w / 2.0F));
            float y = this.anchor.bottom() + 6.0F + 4.0F * (1.0F - a);
            if (y + 26.0F > 712.0F) {
                y = this.anchor.y() - 6.0F - 26.0F - 4.0F * (1.0F - a);
            }

            Rect r = new Rect(x, y, w, 26.0F);
            Draw.rounded(g, r, 8.0F, Theme.fade(-232643017, a));
            Draw.ring(g, r, 8.0F, 1.0F, Theme.fade(Theme.white(0.12F), a));
            Draw.text(g, Fonts.Face.UI, this.text, x + 9.0F, r.centerY() - 6.0F, 12.0F, Theme.fade(-789256, a));
        }
    }
}

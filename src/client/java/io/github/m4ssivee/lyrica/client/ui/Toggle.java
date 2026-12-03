package io.github.m4ssivee.lyrica.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public class Toggle extends Widget {
    private static final float TRACK_W = 40.0F;
    private static final float TRACK_H = 24.0F;
    private static final float KNOB = 18.0F;
    private final String label;
    private final BooleanSupplier get;
    private final Consumer<Boolean> set;
    private final Anim on;
    private String[] lines;

    public Toggle(Rect bounds, String label, BooleanSupplier get, Consumer<Boolean> set) {
        super(bounds);
        this.label = label;
        this.get = get;
        this.set = set;
        this.on = new Anim(get.getAsBoolean() ? 1.0F : 0.0F);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        float h = this.hoverAmount(mx, my, nowMs);
        this.on.target(this.get.getAsBoolean() ? 1.0F : 0.0F);
        float t = this.on.get(nowMs);
        String[] lines = this.lines();
        float top = this.bounds.centerY() - 6.5F - (lines.length - 1) * 8.0F;

        for (int i = 0; i < lines.length; i++) {
            Draw.text(g, Fonts.Face.UI_BOLD, lines[i], this.bounds.x(), top + i * 16.0F, 13.0F, -789256);
        }

        Rect track = new Rect(this.bounds.right() - 40.0F, this.bounds.centerY() - 12.0F, 40.0F, 24.0F);
        int off = Theme.white(0.14F + 0.06F * h);
        int onColor = Theme.mix(-34235, -27546, h * 0.5F);
        Draw.rounded(g, track, 12.0F, Theme.mix(off, onColor, t));
        float pad = 3.0F;
        float kx = track.x() + pad + (22.0F - 2.0F * pad) * t;
        Draw.rounded(g, new Rect(kx, track.y() + pad + 1.0F, 18.0F, 18.0F), 9.0F, 855638016);
        Draw.rounded(g, new Rect(kx, track.y() + pad, 18.0F, 18.0F), 9.0F, -1);
    }

    private String[] lines() {
        if (this.lines == null) {
            float room = this.bounds.w() - 40.0F - 12.0F;
            this.lines = new String[]{this.label};
            if (Draw.width(Fonts.Face.UI_BOLD, this.label, 13.0F) > room) {
                int i = this.label.length() / 2;

                for (int j = i; i > 0 || j < this.label.length(); j++) {
                    int at = i > 0 && this.label.charAt(i) == ' ' ? i : (j < this.label.length() && this.label.charAt(j) == ' ' ? j : -1);
                    if (at > 0) {
                        this.lines = new String[]{this.label.substring(0, at), this.label.substring(at + 1)};
                        break;
                    }

                    i--;
                }
            }
        }

        return this.lines;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
            this.set.accept(!this.get.getAsBoolean());
            return true;
        } else {
            return false;
        }
    }
}

package io.github.m4ssivee.lyrica.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public class Slider extends Widget {
    private static final float TRACK_H = 4.0F;
    private static final float KNOB = 16.0F;
    private final String label;
    private final int min;
    private final int max;
    private final IntSupplier get;
    private final IntConsumer set;
    private final IntFunction<String> show;
    private final Anim fill;
    private final Anim grip = new Anim(0.0F);
    private boolean dragging;
    private boolean following;

    public Slider(Rect bounds, String label, int min, int max, IntSupplier get, IntConsumer set, IntFunction<String> show) {
        super(bounds);
        this.label = label;
        this.min = min;
        this.max = Math.max(min + 1, max);
        this.get = get;
        this.set = set;
        this.show = show;
        this.fill = new Anim(this.fraction(get.getAsInt()));
    }

    private float fraction(int v) {
        return Math.max(0.0F, Math.min(1.0F, (float)(v - this.min) / (this.max - this.min)));
    }

    private Rect track() {
        float cy = this.bounds.bottom() - 8.0F - 3.0F;
        return new Rect(this.bounds.x() + 8.0F, cy - 2.0F, this.bounds.w() - 16.0F, 4.0F);
    }

    private int valueAt(double mx) {
        Rect t = this.track();
        double f = Math.max(0.0, Math.min(1.0, (mx - t.x()) / t.w()));
        return (int)Math.round(this.min + f * (this.max - this.min));
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        float h = this.hoverAmount(mx, my, nowMs);
        int v = this.get.getAsInt();
        this.fill.target(this.fraction(v));
        if (this.following) {
            this.fill.snap(this.fraction(v));
        }

        float f = this.fill.get(nowMs);
        this.grip.target(this.dragging ? 1.0F : h);
        float gr = this.grip.get(nowMs);
        Draw.text(g, Fonts.Face.UI_BOLD, this.label, this.bounds.x(), this.bounds.y(), 13.0F, -789256);
        String value = this.show.apply(v);
        Draw.text(g, Fonts.Face.UI_BOLD, value, this.bounds.right() - Draw.width(Fonts.Face.UI_BOLD, value, 13.0F), this.bounds.y(), 13.0F, -19569);
        Rect t = this.track();
        Draw.rounded(g, t, 2.0F, Theme.white(0.12F + 0.04F * h));
        float kx = t.x() + t.w() * f;
        Draw.rounded(g, new Rect(t.x(), t.y(), kx - t.x(), 4.0F), 2.0F, -34235);
        float halo = 16.0F + 10.0F * gr;
        Draw.rounded(g, new Rect(kx - halo / 2.0F, t.centerY() - halo / 2.0F, halo, halo), halo / 2.0F, Theme.alpha(-34235, 0.22F * gr));
        float knob = 16.0F + 2.0F * gr;
        Draw.rounded(g, new Rect(kx - knob / 2.0F, t.centerY() - knob / 2.0F + 1.0F, knob, knob), knob / 2.0F, 855638016);
        Draw.rounded(g, new Rect(kx - knob / 2.0F, t.centerY() - knob / 2.0F, knob, knob), knob / 2.0F, -1);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
            this.dragging = true;
            this.following = false;
            this.set.accept(this.valueAt(mx));
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        if (!this.dragging) {
            return false;
        }

        this.following = true;
        this.set.accept(this.valueAt(mx));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean was = this.dragging;
        this.dragging = false;
        this.following = false;
        return was;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (this.contains(mx, my) && amount != 0.0) {
            this.step(amount > 0.0 ? 1 : -1);
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (!this.focused) {
            return false;
        }

        int dir = switch (key) {
            case 262, 265 -> 1;
            case 263, 264 -> -1;
            default -> 0;
        };
        if (dir == 0) {
            return false;
        }

        this.step(dir);
        return true;
    }

    private void step(int dir) {
        int stepSize = Math.max(1, Math.round((this.max - this.min) / 100.0F));
        this.set.accept(Math.max(this.min, Math.min(this.max, this.get.getAsInt() + dir * stepSize)));
    }
}

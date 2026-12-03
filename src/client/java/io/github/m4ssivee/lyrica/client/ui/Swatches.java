package io.github.m4ssivee.lyrica.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public class Swatches extends Widget {
    private static final float GAP = 8.0F;
    private final int[] colors;
    private final IntSupplier get;
    private final IntConsumer set;
    private final Anim[] chosen;
    private final Anim[] hovers;

    public Swatches(Rect bounds, int[] colors, IntSupplier get, IntConsumer set) {
        super(bounds);
        this.colors = (int[])colors.clone();
        this.get = get;
        this.set = set;
        this.chosen = new Anim[colors.length];
        this.hovers = new Anim[colors.length];

        for (int i = 0; i < colors.length; i++) {
            this.chosen[i] = new Anim(colors[i] == get.getAsInt() ? 1.0F : 0.0F);
            this.hovers[i] = new Anim(0.0F);
        }
    }

    private Rect chip(int i) {
        float d = this.bounds.h();
        return new Rect(this.bounds.x() + i * (d + 8.0F), this.bounds.y(), d, d);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        int current = this.get.getAsInt();

        for (int i = 0; i < this.colors.length; i++) {
            Rect c = this.chip(i);
            this.chosen[i].target(this.colors[i] == current ? 1.0F : 0.0F);
            float sel = this.chosen[i].get(nowMs);
            this.hovers[i].target(c.contains(mx, my) ? 1.0F : 0.0F);
            float grow = 1.5F * this.hovers[i].get(nowMs) * (1.0F - sel);
            Rect r = c.inset(-grow);
            Draw.rounded(g, r, r.w() / 2.0F, this.colors[i]);
            if (sel > 0.0F) {
                Rect ring = r.inset(-2.0F * (1.0F - sel));
                Draw.ring(g, ring, ring.w() / 2.0F, 3.0F, Theme.alpha(16777215, sel));
            }
        }
    }

    @Override
    public boolean contains(double mx, double my) {
        for (int i = 0; i < this.colors.length; i++) {
            if (this.chip(i).contains(mx, my)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }

        for (int i = 0; i < this.colors.length; i++) {
            if (this.chip(i).contains(mx, my)) {
                this.set.accept(this.colors[i]);
                return true;
            }
        }

        return false;
    }
}

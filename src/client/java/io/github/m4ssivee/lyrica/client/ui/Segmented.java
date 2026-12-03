package io.github.m4ssivee.lyrica.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public class Segmented<T> extends Widget {
    private final List<T> options;
    private final Function<T, String> name;
    private final Supplier<T> get;
    private final Consumer<T> set;
    private final Segmented.Style style;
    private final Anim slide;
    private final Anim[] chosen;
    private final Anim[] hovers;

    public Segmented(Rect bounds, List<T> options, Function<T, String> name, Supplier<T> get, Consumer<T> set) {
        this(bounds, options, name, get, set, Segmented.Style.PILL);
    }

    public Segmented(Rect bounds, List<T> options, Function<T, String> name, Supplier<T> get, Consumer<T> set, Segmented.Style style) {
        super(bounds);
        this.options = List.copyOf(options);
        this.name = name;
        this.get = get;
        this.set = set;
        this.style = style;
        int current = Math.max(0, this.options.indexOf(get.get()));
        this.slide = new Anim(current);
        this.chosen = new Anim[this.options.size()];
        this.hovers = new Anim[this.options.size()];

        for (int i = 0; i < this.chosen.length; i++) {
            this.chosen[i] = new Anim(i == current ? 1.0F : 0.0F);
            this.hovers[i] = new Anim(0.0F);
        }
    }

    private Rect[] cells() {
        return this.style == Segmented.Style.PILL ? this.bounds.inset(3.0F).columns(this.options.size(), 4.0F) : this.bounds.columns(this.options.size(), 6.0F);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        int current = this.options.indexOf(this.get.get());
        Rect[] cells = this.cells();
        if (this.style == Segmented.Style.PILL) {
            Draw.rounded(g, this.bounds, 10.0F, Theme.white(0.05F));
            if (current >= 0) {
                this.slide.target(current);
            }

            float s = this.slide.get(nowMs);
            int i0 = (int)Math.floor(s);
            int i1 = Math.min(cells.length - 1, i0 + 1);
            float x = cells[i0].x() + (cells[i1].x() - cells[i0].x()) * (s - i0);
            Draw.rounded(g, new Rect(x, cells[0].y(), cells[0].w(), cells[0].h()), 8.0F, Theme.white(0.12F));
        }

        for (int i = 0; i < cells.length; i++) {
            Rect c = cells[i];
            this.chosen[i].target(i == current ? 1.0F : 0.0F);
            float sel = this.chosen[i].get(nowMs);
            this.hovers[i].target(c.contains(mx, my) ? 1.0F : 0.0F);
            float h = this.hovers[i].get(nowMs);
            int text;
            if (this.style == Segmented.Style.PILL) {
                Draw.rounded(g, c, 8.0F, Theme.white(0.05F * h * (1.0F - sel)));
                text = Theme.mix(Theme.mix(-4933176, -789256, h * 0.6F), -789256, sel);
            } else {
                Draw.rounded(g, c, 10.0F, Theme.mix(Theme.white(0.04F * h), Theme.alpha(-34235, 0.12F), sel));
                Draw.ring(g, c, 10.0F, 2.0F, Theme.mix(Theme.white(0.1F + 0.1F * h), -34235, sel));
                text = Theme.mix(-3551782, -789256, Math.max(sel, h * 0.6F));
            }

            String s = this.name.apply(this.options.get(i));
            float size = this.style == Segmented.Style.PILL ? 12.0F : 12.5F;
            Draw.text(g, Fonts.Face.UI_BOLD, s, c.centerX() - Draw.width(Fonts.Face.UI_BOLD, s, size) / 2.0F, c.centerY() - size / 2.0F, size, text);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
            Rect[] cells = this.cells();

            for (int i = 0; i < cells.length; i++) {
                if (cells[i].contains(mx, my)) {
                    this.set.accept(this.options.get(i));
                    break;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    @Environment(EnvType.CLIENT)
    public enum Style {
        PILL,
        CHIPS;
    }
}

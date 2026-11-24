package io.github.m4ssivee.lyrica.client.ui;

import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public class Panel extends Widget {
    private static final float DIM = 0.62F;
    private static final float DIM_RADIUS = 10.0F;
    private final List<Widget> children = new ArrayList<>();
    private final float radius;
    private final int fill;
    private final int border;

    public Panel(Rect bounds, float radius, int fill, int border) {
        super(bounds);
        this.radius = radius;
        this.fill = fill;
        this.border = border;
    }

    public static Panel window(Rect bounds) {
        return new Panel(bounds, 24.0F, -435154144, Theme.white(0.1F));
    }

    public <W extends Widget> W add(W child) {
        this.children.add(child);
        return child;
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        Draw.rounded(g, this.bounds, this.radius, this.fill);
        Draw.ring(g, this.bounds, this.radius, 1.0F, this.border);

        for (Widget w : this.children) {
            if (w.enabled()) {
                w.render(g, mx, my, nowMs);
            } else {
                w.render(g, Double.NaN, Double.NaN, nowMs);
                Draw.rounded(g, w.bounds, 10.0F, Theme.alpha(-15394521, 0.62F));
            }
        }
    }

    public Widget childAt(double mx, double my) {
        for (int i = this.children.size() - 1; i >= 0; i--) {
            Widget w = this.children.get(i);
            if (w.contains(mx, my)) {
                Widget inner = w instanceof Panel p ? p.childAt(mx, my) : null;
                return inner != null ? inner : w;
            }
        }

        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        Widget taker = null;

        for (int i = this.children.size() - 1; i >= 0 && taker == null; i--) {
            Widget c = this.children.get(i);
            if (!c.enabled()) {
                if (c.contains(mx, my)) {
                    return true;
                }
            } else if (c.mouseClicked(mx, my, button)) {
                taker = c;
            }
        }

        for (Widget w : this.children) {
            if (w != taker) {
                w.setFocused(false);
            }
        }

        if (taker != null) {
            taker.setFocused(true);
        }

        return taker != null || this.contains(mx, my);
    }

    @Override
    public void setFocused(boolean focused) {
        if (!focused) {
            for (Widget w : this.children) {
                w.setFocused(false);
            }
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        for (Widget w : this.children) {
            if (w.enabled() && w.mouseDragged(mx, my, button)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean any = false;

        for (Widget w : this.children) {
            any |= w.mouseReleased(mx, my, button);
        }

        return any;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        for (int i = this.children.size() - 1; i >= 0; i--) {
            if (this.children.get(i).enabled() && this.children.get(i).mouseScrolled(mx, my, amount)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        for (Widget w : this.children) {
            if (w.enabled() && w.keyPressed(key, scancode, modifiers)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean charTyped(int codepoint, int modifiers) {
        for (Widget w : this.children) {
            if (w.enabled() && w.charTyped(codepoint, modifiers)) {
                return true;
            }
        }

        return false;
    }
}

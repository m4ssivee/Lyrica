package io.github.m4ssivee.lyrica.client.ui;

import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public abstract class Widget {
    public Rect bounds;
    protected final Anim hover = new Anim(0.0F);
    protected boolean focused;
    private String tooltip;
    private Supplier<String> disabledWhen;

    protected Widget(Rect bounds) {
        this.bounds = bounds;
    }

    public abstract void render(GuiGraphics g, double mx, double my, long nowMs);

    public boolean mouseClicked(double mx, double my, int button) {
        return false;
    }

    public boolean mouseDragged(double mx, double my, int button) {
        return false;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double amount) {
        return false;
    }

    public boolean keyPressed(int key, int scancode, int modifiers) {
        return false;
    }

    public boolean charTyped(int codepoint, int modifiers) {
        return false;
    }

    public boolean contains(double mx, double my) {
        return this.bounds.contains(mx, my);
    }

    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    public Widget tooltip(String text) {
        this.tooltip = text;
        return this;
    }

    public String tooltip() {
        return this.tooltip;
    }

    public Widget disabledWhen(Supplier<String> reason) {
        this.disabledWhen = reason;
        return this;
    }

    public String disabledReason() {
        return this.disabledWhen == null ? null : this.disabledWhen.get();
    }

    public boolean enabled() {
        return this.disabledReason() == null;
    }

    public String hint() {
        String reason = this.disabledReason();
        return reason != null ? reason : this.tooltip();
    }

    protected float hoverAmount(double mx, double my, long nowMs) {
        this.hover.target(this.contains(mx, my) ? 1.0F : 0.0F);
        return this.hover.get(nowMs);
    }
}

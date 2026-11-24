package io.github.m4ssivee.lyrica.client.ui;

import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public class Label extends Widget {
    private final Supplier<String> text;
    private final Fonts.Face face;
    private final float size;
    private final int color;
    private final Label.Align align;
    private String measured;
    private float measuredW;

    public Label(Rect bounds, Supplier<String> text, Fonts.Face face, float size, int color, Label.Align align) {
        super(bounds);
        this.text = text;
        this.face = face;
        this.size = size;
        this.color = color;
        this.align = align;
    }

    public Label(Rect bounds, String text, Fonts.Face face, float size, int color) {
        this(bounds, () -> text, face, size, color, Label.Align.LEFT);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        String s = this.text.get();

        float x = switch (this.align) {
            case LEFT -> this.bounds.x();
            case CENTER -> this.bounds.centerX() - this.width(s) / 2.0F;
            case RIGHT -> this.bounds.right() - this.width(s);
        };
        Draw.text(g, this.face, s, x, this.bounds.centerY() - this.size / 2.0F, this.size, this.color);
    }

    private float width(String s) {
        if (!s.equals(this.measured)) {
            this.measured = s;
            this.measuredW = Draw.width(this.face, s, this.size);
        }

        return this.measuredW;
    }

    @Environment(EnvType.CLIENT)
    public enum Align {
        LEFT,
        CENTER,
        RIGHT;
    }
}

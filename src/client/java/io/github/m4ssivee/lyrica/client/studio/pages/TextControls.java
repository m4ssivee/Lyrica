package io.github.m4ssivee.lyrica.client.studio.pages;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.ColorPopover;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Segmented;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Toggle;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.Edge;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class TextControls extends Panel {
    private static final float PAD = 16.0F;
    private static final float GAP = 12.0F;
    private static final float SLIDER_H = 42.0F;
    private static final float ROW_H = 40.0F;
    private static final float ROW_GAP = 6.0F;
    private final float edgeY;
    private final float dividerY;
    private final float colorsY;

    TextControls(Rect bounds, ColorPopover popover) {
        super(bounds, 16.0F, -15394521, Theme.white(0.07F));
        float x = bounds.x() + 16.0F;
        float w = bounds.w() - 32.0F;
        float y = bounds.y() + 16.0F;
        this.add(
                new Slider(
                    new Rect(x, y, w, 42.0F),
                    I18n.get("lyrica.text.size"),
                    50,
                    200,
                    () -> look().sizePercent,
                    v -> edit(look().sizePercent != v, l -> l.sizePercent = v),
                    v -> v + "%"
                )
            )
            .disabledWhen(DisabledReasons.MINIMAL);
        y += 54.0F;
        this.add(
                new Slider(
                    new Rect(x, y, w, 42.0F),
                    I18n.get("lyrica.text.spacing"),
                    -2,
                    8,
                    () -> look().letterSpacing,
                    v -> edit(look().letterSpacing != v, l -> l.letterSpacing = v),
                    TextControls::spacingName
                )
            )
            .disabledWhen(DisabledReasons.MINIMAL);
        y += 54.0F;
        this.edgeY = y;
        this.add(
                new Segmented<>(
                    new Rect(x, y + 13.0F + 6.0F, w, 44.0F),
                    List.of(Edge.values()),
                    e -> I18n.get("lyrica.text.edge." + e.name().toLowerCase(Locale.ROOT)),
                    () -> look().edge,
                    e -> edit(look().edge != e, l -> l.edge = e),
                    Segmented.Style.CHIPS
                )
            )
            .disabledWhen(DisabledReasons.MINIMAL);
        y += 75.0F;
        this.dividerY = y;
        y += 13.0F;
        this.colorsY = y;
        y += 21.0F;
        ColorPopover.Target[] targets = new ColorPopover.Target[]{
            new ColorPopover.Target(I18n.get("lyrica.text.sung"), l -> l.sungColor, (l, c) -> l.sungColor = c, false),
            new ColorPopover.Target(I18n.get("lyrica.text.highlight"), l -> l.highlightColor, (l, c) -> l.highlightColor = c, false),
            new ColorPopover.Target(I18n.get("lyrica.text.unsung"), l -> l.unsungColor, (l, c) -> l.unsungColor = c, true)
        };
        IntSupplier[] shown = new IntSupplier[]{
            () -> 0xFF000000 | TextPreview.sung(look()),
            () -> 0xFF000000 | TextPreview.highlight(look(), Session.get().view().palette()),
            () -> Theme.alpha(TextPreview.unsung(look()), look().unsungAlpha / 255.0F)
        };

        for (int i = 0; i < 3; i++) {
            ColorPopover.Target t = targets[i];
            Rect row = new Rect(x, y, w, 40.0F);
            Widget colorRow = this.add(new TextControls.ColorRow(row, t.label(), shown[i], () -> {
                if (popover.isOpen() && popover.target() == t) {
                    popover.close();
                } else {
                    popover.open(t, row);
                }
            }));
            if (i != 1) {
                colorRow.disabledWhen(DisabledReasons.MINIMAL);
            }

            y += 46.0F;
        }

        y += 2.0F;
        this.add(
            new Toggle(
                new Rect(x, y, w, 40.0F),
                I18n.get("lyrica.text.from_cover"),
                () -> look().colorsFromCover,
                v -> edit(look().colorsFromCover != v, l -> l.colorsFromCover = v)
            )
        );
        this.add(
            new Toggle(
                new Rect(x, bounds.bottom() - 16.0F - 40.0F, w, 40.0F),
                I18n.get("lyrica.text.caps"),
                () -> look().allCaps,
                v -> edit(look().allCaps != v, l -> l.allCaps = v)
            )
        );
    }

    private static Look look() {
        return Session.get().look();
    }

    static void edit(boolean changes, Consumer<Look> change) {
        if (changes) {
            Session.get().edit(change);
        }
    }

    static String spacingName(int v) {
        return v < 0 ? I18n.get("lyrica.text.tight", v) : (v == 0 ? I18n.get("lyrica.text.normal") : I18n.get("lyrica.text.wide", "+" + v));
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        super.render(g, mx, my, nowMs);
        float x = this.bounds.x() + 16.0F;
        String minimal = DisabledReasons.MINIMAL.get();
        Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.text.edge"), x, this.edgeY, 13.0F, minimal != null ? Theme.fade(-789256, 0.4F) : -789256);
        if (minimal != null) {
            Draw.text(g, Fonts.Face.UI, minimal, this.bounds.right() - 16.0F - Draw.width(Fonts.Face.UI, minimal, 11.5F), this.edgeY + 1.0F, 11.5F, -19569);
        }

        Draw.rounded(g, new Rect(x, this.dividerY, this.bounds.w() - 32.0F, 1.0F), 0.0F, Theme.white(0.08F));
        Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.text.colors"), x, this.colorsY, 13.0F, -789256);
    }

    @Environment(EnvType.CLIENT)
    private static final class ColorRow extends Widget {
        private final String label;
        private final IntSupplier color;
        private final Runnable onClick;
        private final Anim dim;

        ColorRow(Rect bounds, String label, IntSupplier color, Runnable onClick) {
            super(bounds);
            this.label = label;
            this.color = color;
            this.onClick = onClick;
            this.dim = new Anim(TextControls.look().colorsFromCover ? 1.0F : 0.0F);
            this.tooltip(I18n.get("lyrica.text.cover_tip"));
        }

        @Override
        public String tooltip() {
            return TextControls.look().colorsFromCover ? super.tooltip() : null;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            this.dim.target(TextControls.look().colorsFromCover ? 1.0F : 0.0F);
            float d = 1.0F - 0.35F * this.dim.get(nowMs);
            Draw.text(g, Fonts.Face.UI, this.label, this.bounds.x(), this.bounds.centerY() - 6.5F, 13.0F, Theme.fade(-3551782, d));
            Rect sw = new Rect(this.bounds.right() - 72.0F, this.bounds.centerY() - 18.0F, 72.0F, 36.0F);
            Draw.rounded(g, sw.inset(1.0F), 9.0F, -15789541);
            Draw.rounded(g, sw.inset(1.0F), 9.0F, Theme.fade(this.color.getAsInt(), d));
            Draw.ring(g, sw, 10.0F, 2.0F, Theme.white((0.25F + 0.2F * h) * d));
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
}

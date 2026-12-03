package io.github.m4ssivee.lyrica.client.studio.pages;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Segmented;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Toggle;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.settings.NothingFits;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class SurfacesControls extends Panel {
    private static final float PAD = 16.0F;
    private static final float SLIDER_H = 42.0F;
    private static final float ROW_H = 40.0F;
    private static final float CHIP_H = 40.0F;
    private static final float STEP_H = 32.0F;
    private static final float HINT_H = 17.0F;
    private static final float CONTENT_H = 353.0F;
    private static final int RANGE_MIN = 8;
    private static final int RANGE_MAX = 32;
    private static final int LONG_RANGE = 24;
    private static final long LAST_SIDE_HINT_MS = 1800L;
    private final float writeY;
    private final float hintY;
    private final float areaY;
    private final float dividerY;
    private final float fitsY;
    private final float chipsBottom;
    private final String lastSide = I18n.get("lyrica.surfaces.lastSide");
    private long lastSideAtMs = -1L;
    private final String[] rangeText = new String[33];
    private final String[] linesText = new String[13];
    private final String writeOn = I18n.get("lyrica.surfaces.writeOn");
    private final String smallest = I18n.get("lyrica.surfaces.smallest");
    private final String nothingFits = I18n.get("lyrica.surfaces.nothingFits");
    private final String longRange = I18n.get("lyrica.surfaces.long");
    private String areaText;
    private float areaW;
    private int areaKey = -1;
    private final String floatText = I18n.get("lyrica.surfaces.float");
    private final String waitText = I18n.get("lyrica.surfaces.wait");

    SurfacesControls(Rect bounds) {
        super(bounds, 16.0F, -15394521, Theme.white(0.07F));

        for (int v = 8; v <= 32; v++) {
            this.rangeText[v] = I18n.get("lyrica.surfaces.blocks", v);
        }

        for (int v = 1; v <= 12; v++) {
            this.linesText[v] = v == 1 ? I18n.get("lyrica.surfaces.lines_one") : I18n.get("lyrica.surfaces.lines", v);
        }

        float x = bounds.x() + 16.0F;
        float w = bounds.w() - 32.0F;
        float y = bounds.y() + 16.0F;
        float gap = Math.max(8.0F, (bounds.h() - 32.0F - 353.0F) / 6.0F);
        this.writeY = y;
        Rect[] chips = new Rect(x, y + 13.0F + 6.0F, w, 40.0F).columns(3, 6.0F);
        this.add(
            new SurfacesControls.Chip(
                chips[0], I18n.get("lyrica.surfaces.walls"), () -> look().writeWalls, v -> this.side(v, look().writeWalls, l -> l.writeWalls = v)
            )
        );
        this.add(
            new SurfacesControls.Chip(
                chips[1], I18n.get("lyrica.surfaces.floors"), () -> look().writeFloors, v -> this.side(v, look().writeFloors, l -> l.writeFloors = v)
            )
        );
        this.add(
            new SurfacesControls.Chip(
                chips[2], I18n.get("lyrica.surfaces.ceilings"), () -> look().writeCeilings, v -> this.side(v, look().writeCeilings, l -> l.writeCeilings = v)
            )
        );
        this.chipsBottom = y + 13.0F + 6.0F + 40.0F;
        y += 59.0F + gap;
        this.add(
            new Slider(
                new Rect(x, y, w, 42.0F),
                I18n.get("lyrica.surfaces.range"),
                8,
                32,
                () -> look().scanRange,
                v -> edit(look().scanRange != v, l -> l.scanRange = v),
                v -> this.rangeText[v]
            )
        );
        this.hintY = y + 42.0F + 3.0F;
        y += 59.0F + gap;
        this.areaY = y;
        Rect[] steps = new Rect(x, y + 13.0F + 6.0F, w, 32.0F).columns(2, 10.0F);
        this.add(
            new SurfacesControls.Stepper(
                steps[0], I18n.get("lyrica.surfaces.width"), 2, 8, () -> look().minCanvasW, v -> edit(look().minCanvasW != v, l -> l.minCanvasW = v)
            )
        );
        this.add(
            new SurfacesControls.Stepper(
                steps[1], I18n.get("lyrica.surfaces.height"), 1, 6, () -> look().minCanvasH, v -> edit(look().minCanvasH != v, l -> l.minCanvasH = v)
            )
        );
        y += 51.0F + gap;
        this.add(
            new Slider(
                new Rect(x, y, w, 42.0F),
                I18n.get("lyrica.surfaces.stay"),
                1,
                12,
                () -> look().stayLines,
                v -> edit(look().stayLines != v, l -> l.stayLines = v),
                v -> this.linesText[v]
            )
        );
        y += 42.0F + gap;
        this.dividerY = y;
        y += 1.0F + gap - 4.0F;
        this.add(
            new Toggle(
                new Rect(x, y, w, 40.0F),
                I18n.get("lyrica.surfaces.colorFromBlocks"),
                () -> look().colorFromBlocks,
                v -> edit(look().colorFromBlocks != v, l -> l.colorFromBlocks = v)
            )
        );
        y += 42.0F;
        this.add(
            new Toggle(
                new Rect(x, y, w, 40.0F),
                I18n.get("lyrica.surfaces.skip"),
                () -> look().skipSeeThrough,
                v -> edit(look().skipSeeThrough != v, l -> l.skipSeeThrough = v)
            )
        );
        float segY = bounds.bottom() - 16.0F - 40.0F;
        this.fitsY = segY - 6.0F - 13.0F;
        this.add(
            new Segmented<>(
                new Rect(x, segY, w, 40.0F),
                List.of(NothingFits.FLOAT, NothingFits.WAIT),
                f -> f == NothingFits.FLOAT ? this.floatText : this.waitText,
                () -> look().nothingFits,
                f -> edit(look().nothingFits != f, l -> l.nothingFits = f),
                Segmented.Style.CHIPS
            )
        );
    }

    @Override
    public <W extends Widget> W add(W child) {
        child.disabledWhen(DisabledReasons.NOT_GRAFFITI);
        return super.add(child);
    }

    private static Look look() {
        return Session.get().look();
    }

    private void side(boolean v, boolean was, Consumer<Look> change) {
        Look l = look();
        int on = (l.writeWalls ? 1 : 0) + (l.writeFloors ? 1 : 0) + (l.writeCeilings ? 1 : 0);
        if (!v && was && on <= 1) {
            this.lastSideAtMs = System.currentTimeMillis();
        } else {
            edit(was != v, change);
        }
    }

    private static void edit(boolean changes, Consumer<Look> change) {
        TextControls.edit(changes, change);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        super.render(g, mx, my, nowMs);
        float x = this.bounds.x() + 16.0F;
        float right = this.bounds.right() - 16.0F;
        boolean off = DisabledReasons.NOT_GRAFFITI.get() != null;
        int head = off ? Theme.fade(-789256, 0.4F) : -789256;
        Draw.text(g, Fonts.Face.UI_BOLD, this.writeOn, x, this.writeY, 13.0F, head);
        Draw.text(g, Fonts.Face.UI_BOLD, this.smallest, x, this.areaY, 13.0F, head);
        Look l = look();
        int key = l.minCanvasW * 16 + l.minCanvasH;
        if (key != this.areaKey) {
            this.areaKey = key;
            this.areaText = I18n.get("lyrica.surfaces.area", l.minCanvasW, l.minCanvasH);
            this.areaW = Draw.width(Fonts.Face.UI_BOLD, this.areaText, 13.0F);
        }

        Draw.text(g, Fonts.Face.UI_BOLD, this.areaText, right - this.areaW, this.areaY, 13.0F, off ? Theme.fade(-19569, 0.4F) : -19569);
        if (this.lastSideAtMs >= 0L) {
            long since = System.currentTimeMillis() - this.lastSideAtMs;
            if (since < 1800L) {
                float a = since > 1500L ? (float)(1800L - since) / 300.0F : 1.0F;
                Draw.text(g, Fonts.Face.UI, this.lastSide, x, this.chipsBottom + 3.0F, 11.5F, Theme.fade(-19569, a));
            } else {
                this.lastSideAtMs = -1L;
            }
        }

        if (l.scanRange > 24) {
            Draw.text(g, Fonts.Face.UI, this.longRange, x, this.hintY, 11.5F, -5656899);
        }

        Draw.fill(g, x, this.dividerY, this.bounds.w() - 32.0F, 1.0F, Theme.white(0.08F));
        Draw.text(g, Fonts.Face.UI_BOLD, this.nothingFits, x, this.fitsY, 13.0F, head);
    }

    @Environment(EnvType.CLIENT)
    private static final class Chip extends Widget {
        private final String label;
        private final float labelX;
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;
        private final Anim on;

        Chip(Rect bounds, String label, BooleanSupplier get, Consumer<Boolean> set) {
            super(bounds);
            this.label = label;
            this.labelX = bounds.centerX() - Draw.width(Fonts.Face.UI_BOLD, label, 13.0F) / 2.0F;
            this.get = get;
            this.set = set;
            this.on = new Anim(get.getAsBoolean() ? 1.0F : 0.0F);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            this.on.target(this.get.getAsBoolean() ? 1.0F : 0.0F);
            float t = this.on.get(nowMs);
            Draw.rounded(g, this.bounds, 10.0F, Theme.mix(Theme.white(0.04F * h), Theme.alpha(-34235, 0.12F), t));
            Draw.ring(g, this.bounds, 10.0F, 2.0F, Theme.mix(Theme.white(0.1F + 0.1F * h), -34235, t));
            int text = Theme.mix(-3551782, -789256, Math.max(t, h * 0.6F));
            Draw.text(g, Fonts.Face.UI_BOLD, this.label, this.labelX, this.bounds.centerY() - 6.5F, 13.0F, text);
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

    @Environment(EnvType.CLIENT)
    static final class Stepper extends Widget {
        private final String label;
        private final int min;
        private final int max;
        private final IntSupplier get;
        private final IntConsumer set;
        private static final String MINUS = "−";
        private static final String PLUS = "+";
        private final String[] numbers;
        private final float[] numberW;
        private final Rect minus;
        private final Rect plus;
        private final Rect minusKey;
        private final Rect plusKey;
        private final float minusX;
        private final float plusX;
        private final float mid;

        Stepper(Rect bounds, String label, int min, int max, IntSupplier get, IntConsumer set) {
            super(bounds);
            this.label = label;
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.numbers = new String[max + 1];
            this.numberW = new float[max + 1];

            for (int v = min; v <= max; v++) {
                this.numbers[v] = Integer.toString(v);
                this.numberW[v] = Draw.width(Fonts.Face.UI_BOLD, this.numbers[v], 13.0F);
            }

            this.minus = new Rect(bounds.right() - 3.0F * bounds.h() + 6.0F, bounds.y(), bounds.h(), bounds.h());
            this.plus = new Rect(bounds.right() - bounds.h(), bounds.y(), bounds.h(), bounds.h());
            this.minusKey = this.minus.inset(3.0F);
            this.plusKey = this.plus.inset(3.0F);
            this.minusX = this.minusKey.centerX() - Draw.width(Fonts.Face.UI_BOLD, "−", 15.0F) / 2.0F;
            this.plusX = this.plusKey.centerX() - Draw.width(Fonts.Face.UI_BOLD, "+", 15.0F) / 2.0F;
            this.mid = (this.minus.right() + this.plus.x()) / 2.0F;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            this.hoverAmount(mx, my, nowMs);
            int v = Math.max(this.min, Math.min(this.max, this.get.getAsInt()));
            Draw.rounded(g, this.bounds, 10.0F, Theme.white(0.04F));
            Draw.text(g, Fonts.Face.UI, this.label, this.bounds.x() + 10.0F, this.bounds.centerY() - 6.25F, 12.5F, -3551782);
            button(g, this.minusKey, "−", this.minusX, v > this.min, mx, my);
            button(g, this.plusKey, "+", this.plusX, v < this.max, mx, my);
            Draw.text(g, Fonts.Face.UI_BOLD, this.numbers[v], this.mid - this.numberW[v] / 2.0F, this.bounds.centerY() - 6.5F, 13.0F, -789256);
        }

        private static void button(GuiGraphics g, Rect b, String sign, float x, boolean can, double mx, double my) {
            boolean over = can && b.contains(mx, my);
            Draw.rounded(g, b, 7.0F, Theme.white(over ? 0.16F : (can ? 0.09F : 0.03F)));
            Draw.text(g, Fonts.Face.UI_BOLD, sign, x, b.centerY() - 7.5F, 15.0F, can ? -789256 : Theme.fade(-789256, 0.35F));
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                int v = this.get.getAsInt();
                if (this.minus.contains(mx, my) && v > this.min) {
                    this.set.accept(v - 1);
                } else if (this.plus.contains(mx, my) && v < this.max) {
                    this.set.accept(v + 1);
                }

                return true;
            } else {
                return false;
            }
        }
    }
}

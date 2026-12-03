package io.github.m4ssivee.lyrica.client.studio.pages;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Label;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Segmented;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.fx.IconPlace;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class EffectsRows extends Panel {
    private static final float PAD_X = 16.0F;
    private static final float PAD_Y = 4.0F;
    private static final float ICON_SUB_H = 62.0F;
    private static final int ROWS = 7;
    private final float[] lines = new float[7];
    private final EffectsRows.Row[] rows = new EffectsRows.Row[7];

    EffectsRows(Rect bounds) {
        super(bounds, 16.0F, -15394521, Theme.white(0.07F));
        float x = bounds.x() + 16.0F;
        float w = bounds.w() - 32.0F;
        float y = bounds.y() + 4.0F;
        float rowH = (bounds.h() - 8.0F - 62.0F) / 7.0F;
        Supplier<String> minimal = DisabledReasons.MINIMAL;
        this.rows[0] = this.add(row(x, y, w, rowH, "icons", () -> look().wordIcons, v -> edit(look().wordIcons != v, l -> l.wordIcons = v), minimal));
        y += rowH;
        float placeW = Math.min(360.0F, w * 0.62F);
        this.add(new Label(new Rect(x, y, placeW, 14.0F), I18n.get("lyrica.effects.iconPlace"), Fonts.Face.UI_BOLD, 12.0F, -3551782)).disabledWhen(minimal);
        this.add(
                new Segmented<>(
                    new Rect(x, y + 20.0F, placeW, 34.0F),
                    List.of(IconPlace.values()),
                    placeName(),
                    () -> look().iconPlace,
                    p -> edit(look().iconPlace != p, l -> l.iconPlace = p)
                )
            )
            .disabledWhen(minimal);
        String[] percent = new String[101];

        for (int v = 10; v <= 100; v++) {
            percent[v] = I18n.get("lyrica.effects.percent", v);
        }

        float sliderX = x + placeW + 24.0F;
        this.add(
                new Slider(
                    new Rect(sliderX, y + 12.0F, x + w - sliderX, 42.0F),
                    I18n.get("lyrica.effects.iconOpacity"),
                    10,
                    100,
                    () -> look().iconOpacity,
                    v -> edit(look().iconOpacity != v, l -> l.iconOpacity = v),
                    v -> percent[Math.max(10, Math.min(100, v))]
                )
            )
            .disabledWhen(minimal);
        y += 62.0F;
        this.lines[0] = y;
        String[] keys = new String[]{"pulse", "burst", "blockGlow", "cameraKick", "water", "particles"};

        for (int i = 0; i < keys.length; i++) {
            EffectsRows.Row r = switch (keys[i]) {
                case "pulse" -> row(x, y, w, rowH, "pulse", () -> look().screenPulse, v -> edit(look().screenPulse != v, l -> l.screenPulse = v), minimal);
                case "burst" -> row(
                    x, y, w, rowH, "burst", () -> look().chorusBurst, v -> edit(look().chorusBurst != v, l -> l.chorusBurst = v), DisabledReasons.BURST
                );
                case "blockGlow" -> row(
                    x, y, w, rowH, "blockGlow", () -> look().blockGlow, v -> edit(look().blockGlow != v, l -> l.blockGlow = v), DisabledReasons.BLOCK_GLOW
                );
                case "cameraKick" -> row(
                    x, y, w, rowH, "cameraKick", () -> look().cameraKick, v -> edit(look().cameraKick != v, l -> l.cameraKick = v), DisabledReasons.LATER
                );
                case "water" -> row(x, y, w, rowH, "water", () -> false, v -> {}, DisabledReasons.SHADER);
                default -> row(
                    x, y, w, rowH, "particles", () -> look().classicParticles, v -> edit(look().classicParticles != v, l -> l.classicParticles = v), minimal
                );
            };
            this.rows[i + 1] = this.add(r);
            y += rowH;
            this.lines[i + 1] = y;
        }
    }

    private static Function<IconPlace, String> placeName() {
        String[] names = new String[IconPlace.values().length];

        for (IconPlace p : IconPlace.values()) {
            names[p.ordinal()] = I18n.get("lyrica.effects.place." + p.name().toLowerCase(Locale.ROOT));
        }

        return px -> names[px.ordinal()];
    }

    private static EffectsRows.Row row(float x, float y, float w, float h, String key, BooleanSupplier get, Consumer<Boolean> set, Supplier<String> reason) {
        EffectsRows.Row r = new EffectsRows.Row(new Rect(x, y, w, h), I18n.get("lyrica.effects." + key), I18n.get("lyrica.effects." + key + "Help"), get, set);
        r.disabledWhen(reason);
        return r;
    }

    private static Look look() {
        return Session.get().look();
    }

    private static void edit(boolean changes, Consumer<Look> change) {
        TextControls.edit(changes, change);
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        super.render(g, mx, my, nowMs);
        float x = this.bounds.x() + 16.0F;
        float w = this.bounds.w() - 32.0F;

        for (int i = 0; i < 6; i++) {
            Draw.fill(g, x, this.lines[i] - 0.5F, w, 1.0F, Theme.white(0.07F));
        }

        for (EffectsRows.Row r : this.rows) {
            String reason = r.disabledReason();
            if (reason != null) {
                Draw.text(g, Fonts.Face.UI, reason, r.bounds.x(), r.helperY(), 12.5F, -19569);
            }
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Row extends Widget {
        private static final float TRACK_W = 40.0F;
        private static final float TRACK_H = 24.0F;
        private static final float KNOB = 18.0F;
        private final String name;
        private final String helper;
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;
        private final Anim on;
        private Rect track;
        private Rect knob;
        private Rect shadow;

        Row(Rect bounds, String name, String helper, BooleanSupplier get, Consumer<Boolean> set) {
            super(bounds);
            this.name = name;
            this.helper = helper;
            this.get = get;
            this.set = set;
            this.on = new Anim(get.getAsBoolean() ? 1.0F : 0.0F);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            this.on.target(this.get.getAsBoolean() ? 1.0F : 0.0F);
            float t = this.on.get(nowMs);
            Draw.text(g, Fonts.Face.UI_BOLD, this.name, this.bounds.x(), this.helperY() - 18.0F, 14.0F, -789256);
            if (this.enabled()) {
                Draw.text(g, Fonts.Face.UI, this.helper, this.bounds.x(), this.helperY(), 12.5F, -5656899);
            }

            if (this.track == null || this.track.x() != this.bounds.right() - 40.0F || this.track.y() != this.bounds.centerY() - 12.0F) {
                this.track = new Rect(this.bounds.right() - 40.0F, this.bounds.centerY() - 12.0F, 40.0F, 24.0F);
            }

            int off = Theme.white(0.14F + 0.06F * h);
            Draw.rounded(g, this.track, 12.0F, Theme.mix(off, Theme.mix(-34235, -27546, h * 0.5F), t));
            float pad = 3.0F;
            float kx = this.track.x() + pad + (22.0F - 2.0F * pad) * t;
            if (this.knob == null || this.knob.x() != kx || this.knob.y() != this.track.y() + pad) {
                this.knob = new Rect(kx, this.track.y() + pad, 18.0F, 18.0F);
                this.shadow = new Rect(kx, this.track.y() + pad + 1.0F, 18.0F, 18.0F);
            }

            Draw.rounded(g, this.shadow, 9.0F, 855638016);
            Draw.rounded(g, this.knob, 9.0F, -1);
        }

        float helperY() {
            return this.bounds.centerY() - 15.25F + 18.0F;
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
}

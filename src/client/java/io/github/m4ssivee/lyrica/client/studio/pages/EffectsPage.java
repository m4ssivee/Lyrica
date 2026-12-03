package io.github.m4ssivee.lyrica.client.studio.pages;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.fx.FxTheme;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public final class EffectsPage implements Page {
    private static final float CONTROLS_W = 320.0F;
    private static final float GAP = 20.0F;
    private static final float DIAL_W = 360.0F;
    private static final float DIAL_H = 74.0F;
    private static final float BODY_TOP = 84.0F;
    private static final FxTheme[] THEMES = new FxTheme[]{
        FxTheme.FIRE, FxTheme.LOVE, FxTheme.RAIN, FxTheme.STARS, FxTheme.SNOW, FxTheme.NIGHT, FxTheme.MONEY, FxTheme.MUSIC, FxTheme.LIGHTNING, FxTheme.FLOWERS
    };
    private final String title;

    public EffectsPage(String title) {
        this.title = title;
    }

    @Override
    public String id() {
        return "effects";
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public boolean showsSongCard() {
        return false;
    }

    @Override
    public void build(Rect area, List<Widget> out) {
        TextPage.heading(new Rect(area.x(), area.y(), area.w() - 360.0F - 20.0F, area.h()), this.title, I18n.get("lyrica.effects.desc"), out);
        out.add(new EffectsPage.Dial(new Rect(area.right() - 360.0F, area.y() - 4.0F, 360.0F, 74.0F)));
        Rect body = new Rect(area.x(), area.y() + 84.0F, area.w(), area.h() - 84.0F);
        out.add(new EffectsRows(new Rect(body.x(), body.y(), body.w() - 20.0F - 320.0F, body.h())));
        out.add(new EffectsPage.Themes(new Rect(body.right() - 320.0F, body.y(), 320.0F, body.h())));
    }

    @Environment(EnvType.CLIENT)
    private static final class Chip extends Widget {
        private static final float ICON = 18.0F;
        private final int bit;
        private final String name;
        private final Identifier icon;
        private final float startX;
        private final Anim on;

        Chip(Rect bounds, FxTheme theme) {
            super(bounds);
            String id = theme.name().toLowerCase(Locale.ROOT);
            this.bit = 1 << theme.ordinal();
            this.name = I18n.get("lyrica.theme." + id);
            this.icon = Identifier.fromNamespaceAndPath("lyrica", "textures/fx/" + id + "_32.png");
            this.startX = bounds.centerX() - (26.0F + Draw.width(Fonts.Face.UI_BOLD, this.name, 12.5F)) / 2.0F;
            this.on = new Anim(this.isOn() ? 1.0F : 0.0F);
        }

        private boolean isOn() {
            return (Session.get().look().themeMask & this.bit) != 0;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            this.on.target(this.isOn() ? 1.0F : 0.0F);
            float t = this.on.get(nowMs);
            Draw.rounded(g, this.bounds, 10.0F, Theme.mix(Theme.white(0.04F * h), Theme.alpha(-34235, 0.12F), t));
            Draw.ring(g, this.bounds, 10.0F, 2.0F, Theme.mix(Theme.white(0.1F + 0.1F * h), -34235, t));
            int text = Theme.mix(-3551782, -789256, Math.max(t, h * 0.6F));
            Gui2D.push(g);
            Gui2D.translate(g, this.startX, this.bounds.centerY() - 9.0F);
            Gui2D.scale(g, 0.5625F, 0.5625F);
            g.blit(Gui2D.TEXTURED, this.icon, 0, 0, 0.0F, 0.0F, 32, 32, 32, 32, Theme.mix(Theme.white(0.55F), -19569, t));
            Gui2D.pop(g);
            Draw.text(g, Fonts.Face.UI_BOLD, this.name, this.startX + 18.0F + 8.0F, this.bounds.centerY() - 6.25F, 12.5F, text);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                TextControls.edit(true, l -> l.themeMask = l.themeMask ^ this.bit);
                return true;
            } else {
                return false;
            }
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Dial extends Panel {
        private final String help;
        private final float helpSize;

        Dial(Rect bounds) {
            super(bounds, 14.0F, Theme.alpha(-34235, 0.12F), Theme.alpha(-34235, 0.4F));
            String low = I18n.get("lyrica.quick.low");
            String medium = I18n.get("lyrica.quick.medium");
            String high = I18n.get("lyrica.quick.high");
            this.add(
                    new Slider(
                        new Rect(bounds.x() + 14.0F, bounds.y() + 9.0F, bounds.w() - 28.0F, 42.0F),
                        I18n.get("lyrica.effects.intensity"),
                        0,
                        100,
                        () -> Session.get().look().showIntensity,
                        v -> TextControls.edit(Session.get().look().showIntensity != v, l -> l.showIntensity = v),
                        v -> v < 34 ? low : (v <= 66 ? medium : high)
                    )
                )
                .disabledWhen(DisabledReasons.MINIMAL);
            this.help = I18n.get("lyrica.effects.intensityHelp");
            float room = bounds.w() - 28.0F;
            float w = Draw.width(Fonts.Face.UI, this.help, 11.5F);
            this.helpSize = w <= room ? 11.5F : Math.max(10.0F, 11.5F * room / w);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            super.render(g, mx, my, nowMs);
            Draw.text(g, Fonts.Face.UI, this.help, this.bounds.x() + 14.0F, this.bounds.y() + 56.0F, this.helpSize, -5656899);
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Themes extends Panel {
        private static final float PAD = 16.0F;
        private static final float CHIP_H = 44.0F;
        private static final float LINE_H = 17.0F;
        private final String head = I18n.get("lyrica.effects.themes");
        private final String help = I18n.get("lyrica.effects.themesHelp");
        private final String[] footer;
        private final Rect footerBox;

        Themes(Rect bounds) {
            super(bounds, 16.0F, -15394521, Theme.white(0.07F));
            float x = bounds.x() + 16.0F;
            float w = bounds.w() - 32.0F;
            Rect grid = new Rect(x, bounds.y() + 16.0F + 44.0F, w, 244.0F);
            Rect[] rows = grid.rows(5, 6.0F);

            for (int i = 0; i < EffectsPage.THEMES.length; i++) {
                this.add(new EffectsPage.Chip(rows[i / 2].columns(2, 6.0F)[i % 2], EffectsPage.THEMES[i])).disabledWhen(DisabledReasons.MINIMAL);
            }

            this.footer = MotionPage.wrap(Fonts.Face.UI, I18n.get("lyrica.effects.footer"), 12.5F, w - 24.0F);
            float fh = 20.0F + this.footer.length * 17.0F;
            this.footerBox = new Rect(x, bounds.bottom() - 16.0F - fh, w, fh);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            super.render(g, mx, my, nowMs);
            float x = this.bounds.x() + 16.0F;
            boolean off = DisabledReasons.MINIMAL.get() != null;
            Draw.text(g, Fonts.Face.UI_BOLD, this.head, x, this.bounds.y() + 16.0F, 14.0F, off ? Theme.fade(-789256, 0.4F) : -789256);
            Draw.text(g, Fonts.Face.UI, this.help, x, this.bounds.y() + 16.0F + 20.0F, 12.5F, -5656899);
            Draw.rounded(g, this.footerBox, 12.0F, Theme.white(0.04F));

            for (int i = 0; i < this.footer.length; i++) {
                Draw.text(g, Fonts.Face.UI, this.footer[i], this.footerBox.x() + 12.0F, this.footerBox.y() + 10.0F + i * 17.0F, 12.5F, -3551782);
            }
        }
    }
}

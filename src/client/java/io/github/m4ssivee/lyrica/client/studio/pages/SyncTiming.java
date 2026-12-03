package io.github.m4ssivee.lyrica.client.studio.pages;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Keys;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.ui.Button;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.play.ViewText;
import io.github.m4ssivee.lyrica.core.ui.Anim;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class SyncTiming extends Panel {
    private static final float PAD = 18.0F;
    private static final float GAP = 14.0F;
    private static final float STEP_H = 56.0F;
    private static final float TAP_H = 48.0F;
    private static final float CHIP_H = 30.0F;
    private static final int STEP_MS = 100;
    private static final int SOFT = -2762526;
    private static final int ACCENT_TEXT = -12104;
    private final Rect readout;
    private final float hintY;
    private final String[] chips;

    SyncTiming(Rect bounds) {
        super(bounds, 16.0F, -15394521, Theme.white(0.07F));
        float x = bounds.x() + 18.0F;
        float w = bounds.w() - 36.0F;
        float y = bounds.y() + 18.0F + 18.0F + 14.0F;
        String earlier = I18n.get("lyrica.sync.earlier");
        String later = I18n.get("lyrica.sync.later");
        float ew = Draw.width(Fonts.Face.UI_BOLD, earlier, 13.0F) + 36.0F;
        float lw = Draw.width(Fonts.Face.UI_BOLD, later, 13.0F) + 36.0F;
        this.add(new Button(new Rect(x, y, ew, 56.0F), earlier, () -> Session.get().nudgeOffset(100)))
            .tooltip(I18n.get("lyrica.studio.earlier"))
            .disabledWhen(DisabledReasons.NO_TRACK);
        this.add(new Button(new Rect(x + w - lw, y, lw, 56.0F), later, () -> Session.get().nudgeOffset(-100)))
            .tooltip(I18n.get("lyrica.studio.later"))
            .disabledWhen(DisabledReasons.NO_TRACK);
        this.readout = new Rect(x + ew + 12.0F, y, w - ew - lw - 24.0F, 56.0F);
        y += 70.0F;
        this.hintY = y;
        this.add(new SyncTiming.Tap(new Rect(x, y + 15.0F + 6.0F, w, 48.0F))).disabledWhen(DisabledReasons.NO_TRACK);
        this.chips = new String[]{
            chip("lyrica.sync.key_earlier", Keys.EARLIER),
            chip("lyrica.sync.key_later", Keys.LATER),
            chip("lyrica.sync.key_open", Keys.STUDIO),
            chip("lyrica.sync.key_hide", Keys.HIDE)
        };
    }

    private static String chip(String labelKey, KeyMapping key) {
        return I18n.get(labelKey) + "\t" + key.getTranslatedKeyMessage().getString();
    }

    @Override
    public void render(GuiGraphics g, double mx, double my, long nowMs) {
        super.render(g, mx, my, nowMs);
        float x = this.bounds.x() + 18.0F;
        float right = this.bounds.right() - 18.0F;
        Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.sync.timing_title"), x, this.bounds.y() + 18.0F + 1.5F, 15.0F, -789256);
        String note = I18n.get("lyrica.sync.remembered");
        Draw.text(g, Fonts.Face.UI, note, right - Draw.width(Fonts.Face.UI, note, 12.5F), this.bounds.y() + 18.0F + 3.0F, 12.5F, -5656899);
        Draw.rounded(g, this.readout, 14.0F, Theme.alpha(-34235, 0.12F));
        Draw.ring(g, this.readout, 14.0F, 1.0F, Theme.alpha(-34235, 0.4F));
        int offset = Session.get().offsetMs();
        String value = ViewText.offset(offset);
        String says = I18n.get(offset < 0 ? "lyrica.sync.show_later" : (offset > 0 ? "lyrica.sync.show_earlier" : "lyrica.sync.in_time"));
        float vw = Draw.width(Fonts.Face.BOLD, value, 26.0F);
        float sw = Draw.width(Fonts.Face.UI, says, 13.0F);
        float vx = this.readout.centerX() - (vw + 10.0F + sw) / 2.0F;
        Draw.text(g, Fonts.Face.BOLD, value, vx, this.readout.centerY() - 13.0F, 26.0F, -789256);
        Draw.text(g, Fonts.Face.UI, says, vx + vw + 10.0F, this.readout.centerY() - 6.0F, 13.0F, -12104);
        String reason = DisabledReasons.NO_TRACK.get();
        Draw.text(g, Fonts.Face.UI, reason != null ? reason : I18n.get("lyrica.sync.tap_hint"), x, this.hintY + 1.0F, 12.5F, reason != null ? -19569 : -5656899);
        float cx = x;
        float cy = this.bounds.bottom() - 18.0F - 30.0F;

        for (String c : this.chips) {
            int tab = c.indexOf(9);
            String label = c.substring(0, tab) + " ";
            String key = c.substring(tab + 1);
            float lw = Draw.width(Fonts.Face.UI, label, 12.5F);
            float kw = Draw.width(Fonts.Face.UI_BOLD, key, 12.5F);
            Rect r = new Rect(cx, cy, lw + kw + 20.0F, 30.0F);
            Draw.rounded(g, r, 8.0F, Theme.white(0.06F));
            Draw.text(g, Fonts.Face.UI, label, r.x() + 10.0F, r.centerY() - 6.25F, 12.5F, -2762526);
            Draw.text(g, Fonts.Face.UI_BOLD, key, r.x() + 10.0F + lw, r.centerY() - 6.25F, 12.5F, -1);
            cx = r.right() + 8.0F;
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Tap extends Widget {
        private final Anim flash = new Anim(0.0F);

        Tap(Rect bounds) {
            super(bounds);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            float f = this.flash.get(nowMs);
            if (f > 0.98F) {
                this.flash.target(0.0F);
            }

            Draw.rounded(g, this.bounds, 14.0F, Theme.mix(Theme.white(0.04F * h), Theme.alpha(-34235, 0.18F), f));
            StudioDraw.dashed(g, this.bounds, 14.0F, 2.0F, Theme.mix(Theme.white(0.25F + 0.12F * h), -34235, f));
            String label = I18n.get("lyrica.sync.tap");
            Draw.text(
                g,
                Fonts.Face.UI_BOLD,
                label,
                this.bounds.centerX() - Draw.width(Fonts.Face.UI_BOLD, label, 14.0F) / 2.0F,
                this.bounds.centerY() - 7.0F,
                14.0F,
                -789256
            );
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                Session.get().tapSync();
                this.flash.snap(0.0F);
                this.flash.target(1.0F);
                return true;
            } else {
                return false;
            }
        }
    }
}

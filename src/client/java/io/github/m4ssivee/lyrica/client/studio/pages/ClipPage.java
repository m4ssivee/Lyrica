package io.github.m4ssivee.lyrica.client.studio.pages;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.client.clip.ClipHud;
import io.github.m4ssivee.lyrica.client.Keys;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Segmented;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Toggle;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.clip.FrameGuide;
import io.github.m4ssivee.lyrica.core.settings.Settings;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class ClipPage implements Page {
    private static final float CONTROLS_W = 320.0F;
    private static final float GAP = 20.0F;
    private static final float START_H = 44.0F;
    private static final float FOOTER_H = 44.0F;
    private static final List<FrameGuide> GUIDES = List.of(FrameGuide.R9_16, FrameGuide.R1_1, FrameGuide.R16_9, FrameGuide.OFF);
    private static final int[] HIDE_BITS = new int[]{1, 2, 4, 8, 16, 32, 64, 128, 256, 512, 1024};
    private static final String[] HIDE_KEYS = new String[]{
        "hotbar", "hand", "chat", "nameTags", "crosshair", "songCard", "scoreboard", "effects", "bossBar", "subtitles", "titles"
    };
    private final String title;

    public ClipPage(String title) {
        this.title = title;
    }

    @Override
    public String id() {
        return "clip";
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

    private static Settings settings() {
        return Session.get().settings();
    }

    private static void edit(boolean changes, Consumer<Settings> change) {
        if (changes) {
            Session.get().editClip(change);
        }
    }

    @Override
    public void build(Rect area, List<Widget> out) {
        String start = I18n.get("lyrica.clip.start");
        String key = Keys.CLIP.getTranslatedKeyMessage().getString();
        float startW = Math.max(Draw.width(Fonts.Face.UI_BOLD, start, 13.0F), Draw.width(Fonts.Face.UI_BOLD, I18n.get("lyrica.clip.stop"), 13.0F))
            + Draw.width(Fonts.Face.UI_BOLD, key, 12.0F)
            + 64.0F;
        Rect body = TextPage.heading(new Rect(area.x(), area.y(), area.w() - startW - 20.0F, area.h()), this.title, I18n.get("lyrica.clip.desc"), out);
        body = new Rect(area.x(), body.y(), area.w(), area.bottom() - body.y());
        out.add(new ClipPage.StartButton(new Rect(area.right() - startW, area.y() + 2.0F, startW, 44.0F), start, key));
        float leftW = body.w() - 20.0F - 320.0F;
        out.add(new ClipPreview(new Rect(body.x(), body.y(), leftW, body.h() - 44.0F - 12.0F)));
        out.add(new ClipPage.Footer(new Rect(body.x(), body.bottom() - 44.0F, leftW, 44.0F)));
        out.add(new ClipPage.Controls(new Rect(body.right() - 320.0F, body.y(), 320.0F, body.h())));
    }

    @Environment(EnvType.CLIENT)
    private static final class Controls extends Panel {
        private static final float PAD = 16.0F;
        private static final float SEG_H = 36.0F;
        private static final float ROW_H = 34.0F;
        private static final float HEAD = 21.0F;
        private static final float LINE_H = 16.0F;
        private final String guideHead = I18n.get("lyrica.clip.guide");
        private final String hideHead = I18n.get("lyrica.clip.hide");
        private final String[] help;
        private final float hideY;
        private final float helpY;
        private final float dividerY;

        Controls(Rect bounds) {
            super(bounds, 16.0F, -15394521, Theme.white(0.07F));
            float x = bounds.x() + 16.0F;
            float w = bounds.w() - 32.0F;
            float y = bounds.y() + 16.0F;
            this.add(
                new Segmented<>(
                    new Rect(x, y + 21.0F, w, 36.0F),
                    ClipPage.GUIDES,
                    f -> I18n.get("lyrica.clip.guide." + f.name().toLowerCase(Locale.ROOT)),
                    () -> ClipPage.settings().clipGuide,
                    f -> ClipPage.edit(ClipPage.settings().clipGuide != f, s -> s.clipGuide = f)
                )
            );
            this.helpY = y + 21.0F + 36.0F + 6.0F;
            this.help = MotionPage.wrap(Fonts.Face.UI, I18n.get("lyrica.clip.guideHelp"), 11.5F, w);
            y = this.helpY + this.help.length * 16.0F + 12.0F;
            this.hideY = y;
            y += 21.0F;

            // two columns: eleven switches would not fit one under the other
            float colW = (w - 10.0F) / 2.0F;
            for (int i = 0; i < ClipPage.HIDE_BITS.length; i++) {
                int bit = ClipPage.HIDE_BITS[i];
                Toggle t = new Toggle(
                    new Rect(x + (i % 2) * (colW + 10.0F), y + (i / 2) * 34.0F, colW, 34.0F),
                    I18n.get("lyrica.clip.hide." + ClipPage.HIDE_KEYS[i]),
                    () -> (ClipPage.settings().clipHide & bit) != 0,
                    v -> ClipPage.edit((ClipPage.settings().clipHide & bit) != 0 != v, s -> s.clipHide ^= bit)
                );
                t.disabledWhen(() -> ClipHud.available(bit) ? null : I18n.get("lyrica.clip.hide.unavailable"));
                this.add(t);
            }

            y += (ClipPage.HIDE_BITS.length + 1) / 2 * 34.0F;

            this.dividerY = y + 6.0F;
            y += 12.0F;
            this.add(
                new Toggle(
                    new Rect(x, y, w, 34.0F),
                    I18n.get("lyrica.clip.countdown"),
                    () -> ClipPage.settings().clipCountdown,
                    v -> ClipPage.edit(ClipPage.settings().clipCountdown != v, s -> s.clipCountdown = v)
                )
            );
            this.add(
                new Toggle(
                    new Rect(x, y + 34.0F, w, 34.0F),
                    I18n.get("lyrica.clip.intensity"),
                    () -> ClipPage.settings().clipMaxIntensity,
                    v -> ClipPage.edit(ClipPage.settings().clipMaxIntensity != v, s -> s.clipMaxIntensity = v)
                )
            );
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            super.render(g, mx, my, nowMs);
            float x = this.bounds.x() + 16.0F;
            Draw.text(g, Fonts.Face.UI_BOLD, this.guideHead, x, this.bounds.y() + 16.0F, 13.0F, -789256);

            for (int i = 0; i < this.help.length; i++) {
                Draw.text(g, Fonts.Face.UI, this.help[i], x, this.helpY + i * 16.0F, 11.5F, -5656899);
            }

            Draw.text(g, Fonts.Face.UI_BOLD, this.hideHead, x, this.hideY, 13.0F, -789256);
            Draw.fill(g, x, this.dividerY, this.bounds.w() - 32.0F, 1.0F, 318767103);
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Footer extends Widget {
        private final String[] lines;

        Footer(Rect bounds) {
            super(bounds);
            this.lines = MotionPage.wrap(Fonts.Face.UI, I18n.get("lyrica.clip.footer"), 12.5F, bounds.w() - 28.0F);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            Draw.rounded(g, this.bounds, 12.0F, Theme.white(0.04F));
            float y = this.bounds.centerY() - this.lines.length * 17 / 2.0F + 2.0F;

            for (int i = 0; i < this.lines.length; i++) {
                Draw.text(g, Fonts.Face.UI, this.lines[i], this.bounds.x() + 14.0F, y + i * 17, 12.5F, -3551782);
            }
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class StartButton extends Widget {
        private final String label;
        private final String key;
        private final String stopLabel = I18n.get("lyrica.clip.stop");

        StartButton(Rect bounds, String label, String key) {
            super(bounds);
            this.label = label;
            this.key = key;
        }

        private String label() {
            return ClipMode.on() ? this.stopLabel : this.label;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            float h = this.hoverAmount(mx, my, nowMs);
            Draw.rounded(g, this.bounds, 12.0F, Theme.mix(-34235, -19569, h * 0.4F));
            float x = this.bounds.x() + 18.0F;
            Draw.text(g, Fonts.Face.UI_BOLD, this.label(), x, this.bounds.centerY() - 6.5F, 13.0F, -15069946);
            float kw = Draw.width(Fonts.Face.UI_BOLD, this.key, 12.0F) + 12.0F;
            Rect chip = new Rect(this.bounds.right() - 14.0F - kw, this.bounds.centerY() - 11.0F, kw, 22.0F);
            Draw.rounded(g, chip, 6.0F, Theme.alpha(-15069946, 0.18F));
            Draw.text(g, Fonts.Face.UI_BOLD, this.key, chip.x() + 6.0F, chip.centerY() - 6.0F, 12.0F, -15069946);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level == null) {
                    return true;
                }

                boolean wasOn = ClipMode.on();
                Mc.setScreen(null);
                if (wasOn) {
                    ClipMode.stop();
                } else {
                    ClipMode.toggle();
                }

                return true;
            } else {
                return false;
            }
        }
    }
}

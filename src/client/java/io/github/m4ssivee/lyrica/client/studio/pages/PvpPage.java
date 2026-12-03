package io.github.m4ssivee.lyrica.client.studio.pages;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Keys;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.pvp.PvpWatch;
import io.github.m4ssivee.lyrica.client.studio.Page;
import io.github.m4ssivee.lyrica.client.ui.Card;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Segmented;
import io.github.m4ssivee.lyrica.client.ui.Slider;
import io.github.m4ssivee.lyrica.client.ui.TextField;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Toggle;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.pvp.FightStyle;
import io.github.m4ssivee.lyrica.core.pvp.PvpMode;
import io.github.m4ssivee.lyrica.core.settings.Settings;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
public final class PvpPage implements Page {
    private static final float CONTROLS_W = 340.0F;
    private static final float GAP = 20.0F;
    private static final float MODE_W = 300.0F;
    private static final float CARD_H = 72.0F;
    private static final int[] TRIGGERS = new int[]{1, 2, 4, 8};
    private static final String[] TRIGGER_KEYS = new String[]{"hit", "weapon", "health", "server"};
    private final String title;

    public PvpPage(String title) {
        this.title = title;
    }

    @Override
    public String id() {
        return "pvp";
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

    private static String key(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public void build(Rect area, List<Widget> out) {
        Rect body = TextPage.heading(new Rect(area.x(), area.y(), area.w() - 300.0F - 20.0F, area.h()), this.title, I18n.get("lyrica.pvp.desc"), out);
        out.add(
            new Segmented<>(
                new Rect(area.right() - 300.0F, area.y() + 4.0F, 300.0F, 40.0F),
                List.of(PvpMode.values()),
                m -> I18n.get("lyrica.pvp.mode." + key(m)),
                () -> settings().pvpMode,
                m -> edit(settings().pvpMode != m, s -> s.pvpMode = m)
            )
        );
        body = new Rect(area.x(), body.y(), area.w(), area.bottom() - body.y());
        float leftW = body.w() - 20.0F - 340.0F;
        float cardsY = body.bottom() - 72.0F;
        out.add(new PvpPreview(new Rect(body.x(), body.y(), leftW, cardsY - 34.0F - body.y())));
        out.add(new PvpPage.Heading(new Rect(body.x(), cardsY - 26.0F, leftW, 16.0F), I18n.get("lyrica.pvp.style")));
        float cw = (leftW - 20.0F) / 3.0F;
        FightStyle[] styles = FightStyle.values();

        for (int i = 0; i < styles.length; i++) {
            FightStyle f = styles[i];
            out.add(
                new PvpPage.StyleCard(
                    new Rect(body.x() + i * (cw + 10.0F), cardsY, cw, 72.0F),
                    I18n.get("lyrica.pvp.style." + key(f)),
                    I18n.get("lyrica.pvp.style." + key(f) + ".sub"),
                    () -> settings().fightStyle == f,
                    () -> edit(settings().fightStyle != f, s -> s.fightStyle = f)
                )
            );
        }

        out.add(new PvpPage.Controls(new Rect(body.right() - 340.0F, body.y(), 340.0F, body.h())));
    }

    @Environment(EnvType.CLIENT)
    private static final class Controls extends Panel {
        private static final float PAD = 16.0F;
        private static final float ROW_H = 32.0F;
        private static final float HEAD = 21.0F;
        private final String trigHead = I18n.get("lyrica.pvp.triggers");
        private final String clearHead = I18n.get("lyrica.pvp.clear");
        private final String byHand = I18n.get("lyrica.pvp.byHand");
        private final float dividerY;
        private final float clearY;
        private final float keyY;
        private String draft = "";

        Controls(Rect bounds) {
            super(bounds, 16.0F, -15394521, Theme.white(0.07F));
            float x = bounds.x() + 16.0F;
            float w = bounds.w() - 32.0F;
            float y = bounds.y() + 16.0F + 21.0F;
            Supplier<String> onlyAuto = () -> PvpPage.settings().pvpMode != PvpMode.AUTOMATIC ? I18n.get("lyrica.pvp.onlyAuto") : null;

            for (int i = 0; i < PvpPage.TRIGGERS.length; i++) {
                int bit = PvpPage.TRIGGERS[i];
                this.add(
                        new Toggle(
                            new Rect(x, y, w, 32.0F),
                            I18n.get("lyrica.pvp.trigger." + PvpPage.TRIGGER_KEYS[i]),
                            () -> (PvpPage.settings().fightTriggers & bit) != 0,
                            v -> PvpPage.edit((PvpPage.settings().fightTriggers & bit) != 0 != v, s -> s.fightTriggers ^= bit)
                        )
                    )
                    .disabledWhen(onlyAuto);
                y += 32.0F;
            }

            this.add(new PvpPage.Controls.HostField(new Rect(x, y + 2.0F, w, 30.0F))).disabledWhen(onlyAuto);
            y += 36.0F;
            this.add(new PvpPage.ServerChips(new Rect(x, y, w, 46.0F))).disabledWhen(onlyAuto);
            y += 50.0F;
            this.dividerY = y;
            y += 10.0F;
            this.add(
                new Slider(
                    new Rect(x, y, w, 42.0F),
                    I18n.get("lyrica.pvp.calm"),
                    3,
                    30,
                    () -> PvpPage.settings().calmSeconds,
                    v -> PvpPage.edit(PvpPage.settings().calmSeconds != v, s -> s.calmSeconds = v),
                    v -> I18n.get("lyrica.pvp.calmValue", v)
                )
            );
            y += 50.0F;
            this.clearY = y;
            this.add(
                new Segmented<>(
                    new Rect(x, y + 21.0F, w, 32.0F),
                    List.of(0, 1, 2),
                    l -> I18n.get(l == 0 ? "lyrica.pvp.clear.off" : (l == 1 ? "lyrica.pvp.clear.small" : "lyrica.pvp.clear.wide")),
                    () -> PvpPage.settings().clearSpace,
                    l -> PvpPage.edit(PvpPage.settings().clearSpace != l, s -> s.clearSpace = l)
                )
            );
            y += 61.0F;
            this.add(
                new Toggle(
                    new Rect(x, y, w, 32.0F),
                    I18n.get("lyrica.pvp.effects"),
                    () -> PvpPage.settings().fightEffectsOff,
                    v -> PvpPage.edit(PvpPage.settings().fightEffectsOff != v, s -> s.fightEffectsOff = v)
                )
            );
            this.keyY = y + 32.0F + 6.0F;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            super.render(g, mx, my, nowMs);
            float x = this.bounds.x() + 16.0F;
            float w = this.bounds.w() - 32.0F;
            Draw.text(g, Fonts.Face.UI_BOLD, this.trigHead, x, this.bounds.y() + 16.0F, 13.0F, -789256);
            Draw.fill(g, x, this.dividerY, w, 1.0F, 318767103);
            Draw.text(g, Fonts.Face.UI_BOLD, this.clearHead, x, this.clearY, 13.0F, -789256);
            Draw.text(g, Fonts.Face.UI, this.byHand, x, this.keyY + 6.0F, 12.5F, -3551782);
            String key = Keys.PVP.getTranslatedKeyMessage().getString();
            float kw = Draw.width(Fonts.Face.UI_BOLD, key, 12.0F) + 14.0F;
            Rect chip = new Rect(x + w - kw, this.keyY, kw, 24.0F);
            Draw.rounded(g, chip, 6.0F, Theme.white(0.08F));
            Draw.text(g, Fonts.Face.UI_BOLD, key, chip.x() + 7.0F, chip.y() + 6.0F, 12.0F, -789256);
        }

        @Environment(EnvType.CLIENT)
        private final class HostField extends TextField {
            HostField(Rect bounds) {
                super(bounds, I18n.get("lyrica.pvp.addServer"), () -> Controls.this.draft, v -> Controls.this.draft = v);
            }

            @Override
            public boolean keyPressed(int key, int scancode, int modifiers) {
                if ((key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) && this.enabled()) {
                    String h = PvpWatch.hostOf(Controls.this.draft);
                    if (!h.isEmpty() && h.length() <= 253 && !PvpPage.settings().pvpServers.contains(h) && PvpPage.settings().pvpServers.size() < 32) {
                        PvpPage.edit(true, s -> s.pvpServers.add(h));
                    }

                    Controls.this.draft = "";
                }

                return super.keyPressed(key, scancode, modifiers);
            }
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Heading extends Widget {
        private final String text;

        Heading(Rect bounds, String text) {
            super(bounds);
            this.text = text;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            Draw.text(g, Fonts.Face.UI_BOLD, this.text, this.bounds.x(), this.bounds.y(), 13.0F, -789256);
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class ServerChips extends Widget {
        private static final float H = 20.0F;
        private static final float SIZE = 11.0F;

        ServerChips(Rect bounds) {
            super(bounds);
        }

        private int chipAt(double mx, double my, GuiGraphics g) {
            List<String> hosts = PvpPage.settings().pvpServers;
            float x = this.bounds.x();
            float y = this.bounds.y();

            for (int i = 0; i < hosts.size(); i++) {
                float w = Draw.width(Fonts.Face.UI, hosts.get(i), 11.0F) + 28.0F;
                if (x + w > this.bounds.right() && x > this.bounds.x()) {
                    x = this.bounds.x();
                    y += 24.0F;
                }

                if (y + 20.0F > this.bounds.bottom() + 0.5F) {
                    break;
                }

                Rect r = new Rect(x, y, Math.min(w, this.bounds.w()), 20.0F);
                if (g != null) {
                    Draw.rounded(g, r, 10.0F, Theme.alpha(-34235, 0.16F));
                    Draw.text(g, Fonts.Face.UI, hosts.get(i), r.x() + 9.0F, r.y() + 4.5F, 11.0F, -19569);
                    Draw.text(g, Fonts.Face.UI_BOLD, "x", r.right() - 13.0F, r.y() + 4.0F, 11.0F, -3551782);
                } else if (r.contains((float)mx, (float)my)) {
                    return i;
                }

                x += w + 6.0F;
            }

            return -1;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            this.chipAt(mx, my, g);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            int i = button == InputConstants.MOUSE_BUTTON_LEFT && this.enabled() ? this.chipAt(mx, my, null) : -1;
            if (i < 0) {
                return false;
            }

            String host = PvpPage.settings().pvpServers.get(i);
            PvpPage.edit(true, s -> s.pvpServers.remove(host));
            return true;
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class StyleCard extends Card {
        private final String name;
        private final String[] sub;
        private final BooleanSupplier chosen;

        StyleCard(Rect bounds, String name, String sub, BooleanSupplier chosen, Runnable click) {
            super(bounds, "", "", chosen, click);
            this.name = name;
            this.chosen = chosen;
            this.sub = MotionPage.wrap(Fonts.Face.UI, sub, 11.5F, bounds.w() - 28.0F);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            super.render(g, mx, my, nowMs);
            float x = this.bounds.x() + 14.0F;
            float y = this.bounds.y() + 12.0F;
            Draw.text(g, Fonts.Face.UI_BOLD, this.name, x, y, 13.5F, -789256);

            for (int i = 0; i < Math.min(2, this.sub.length); i++) {
                Draw.text(g, Fonts.Face.UI, this.sub[i], x, y + 20.0F + i * 15, 11.5F, this.chosen.getAsBoolean() ? -3551782 : -5656899);
            }
        }
    }
}

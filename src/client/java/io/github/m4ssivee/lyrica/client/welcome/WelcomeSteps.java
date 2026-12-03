package io.github.m4ssivee.lyrica.client.welcome;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.core.play.MusicSearch;
import com.mojang.blaze3d.platform.InputConstants.Key;
import io.github.m4ssivee.lyrica.client.Keys;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.play.ViewText;
import io.github.m4ssivee.lyrica.core.settings.SceneKind;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

@Environment(EnvType.CLIENT)
final class WelcomeSteps {
    static final List<KeyMapping> ROWS = List.of(Keys.STUDIO, Keys.HIDE, Keys.CLIP, Keys.PVP);

    private WelcomeSteps() {
    }

    static List<String> wrap(Fonts.Face face, String text, float size, float width) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();

        for (String w : text.split(" ")) {
            String next = cur.isEmpty() ? w : cur + " " + w;
            if (!cur.isEmpty() && Draw.width(face, next, size) > width) {
                lines.add(cur.toString());
                cur.setLength(0);
                cur.append(w);
            } else {
                cur.setLength(0);
                cur.append(next);
            }
        }

        if (!cur.isEmpty()) {
            lines.add(cur.toString());
        }

        return lines;
    }

    static WelcomeSteps.Music music(long openedMs, long nowMs) {
        Session s = Session.get();
        return switch (MusicSearch.of(s.hasTrack(), s.bridgeStatus(), s.bridgeAnswered())) {
            case FOUND -> WelcomeSteps.Music.FOUND;
            case LOOKING -> WelcomeSteps.Music.LOOKING;
            case NONE -> WelcomeSteps.Music.NONE;
            case UNSUPPORTED -> WelcomeSteps.Music.UNSUPPORTED;
            case FAILED -> WelcomeSteps.Music.FAILED;
        };
    }

    static String musicLine(WelcomeSteps.Music m) {
        if (m != WelcomeSteps.Music.FOUND) {
            return I18n.get(switch (m) {
                case LOOKING -> "lyrica.welcome.music.looking";
                case UNSUPPORTED -> "lyrica.welcome.music.unsupported";
                case FAILED -> "lyrica.welcome.music.failed";
                default -> "lyrica.welcome.music.none";
            });
        }

        PlaybackView v = Session.get().view();
        String app = ViewText.appName(Session.get().playerApp());
        String who = app.isEmpty() ? I18n.get("lyrica.welcome.music.player") : app;
        return v.artist().isBlank()
            ? I18n.get("lyrica.welcome.music.found_title", who, v.title())
            : I18n.get("lyrica.welcome.music.found", who, v.title(), v.artist());
    }

    static String conflict(KeyMapping m) {
        if (m.isUnbound()) {
            return null;
        }

        for (KeyMapping other : Minecraft.getInstance().options.keyMappings) {
            if (other != m && !Mc.debugKey(other) && other.same(m)) {
                return I18n.get(other.getName());
            }
        }

        return null;
    }

    static void bind(KeyMapping m, Key key) {
        m.setKey(key);
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    @Environment(EnvType.CLIENT)
    static final class KeyRow extends Widget {
        private final KeyMapping mapping;
        private final String label;
        private final Consumer<WelcomeSteps.KeyRow> listen;
        private final Predicate<WelcomeSteps.KeyRow> listening;

        KeyRow(Rect bounds, KeyMapping mapping, Consumer<WelcomeSteps.KeyRow> listen, Predicate<WelcomeSteps.KeyRow> listening) {
            super(bounds);
            this.mapping = mapping;
            this.label = I18n.get("lyrica.welcome.keys." + mapping.getName().substring("key.lyrica.".length()));
            this.listen = listen;
            this.listening = listening;
        }

        KeyMapping mapping() {
            return this.mapping;
        }

        private Rect keyBox() {
            return new Rect(this.bounds.right() - 150.0F, this.bounds.y() + 10.0F, 136.0F, 36.0F);
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            Draw.rounded(g, this.bounds, 14.0F, -15394521);
            Draw.ring(g, this.bounds, 14.0F, 1.0F, Theme.white(0.08F));
            Draw.text(g, Fonts.Face.UI_BOLD, this.label, this.bounds.x() + 18.0F, this.bounds.y() + 21.0F, 14.0F, -789256);
            String conflict = WelcomeSteps.conflict(this.mapping);
            if (conflict != null) {
                String w = I18n.get("lyrica.welcome.keys.conflict", conflict);
                float ww = Draw.width(Fonts.Face.UI, w, 12.5F);
                Draw.text(g, Fonts.Face.UI, w, this.keyBox().x() - 14.0F - ww, this.bounds.y() + 21.5F, 12.5F, -19569);
            }

            Rect k = this.keyBox();
            boolean on = this.listening.test(this);
            float h = this.hoverAmount(mx, my, nowMs);
            Draw.rounded(g, k, 10.0F, on ? Theme.alpha(-34235, 0.2F) : Theme.white(0.05F + 0.05F * h));
            Draw.ring(g, k, 10.0F, 1.0F, on ? -34235 : Theme.white(0.14F));
            String s = on ? I18n.get("lyrica.welcome.keys.press") : this.mapping.getTranslatedKeyMessage().getString();
            Fonts.Face f = StudioDraw.faceFor(Fonts.Face.UI_BOLD, s);
            Draw.text(g, f, s, k.centerX() - Draw.width(f, s, 13.0F) / 2.0F, k.centerY() - 6.5F, 13.0F, on ? -19569 : -789256);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                this.listen.accept(this);
                return true;
            } else {
                return false;
            }
        }
    }

    @Environment(EnvType.CLIENT)
    enum Music {
        FOUND,
        LOOKING,
        NONE,
        UNSUPPORTED,
        FAILED;
    }

    @Environment(EnvType.CLIENT)
    static final class MusicCard extends Widget {
        private final long openedMs;
        private WelcomeSteps.Music shown;
        private String trackKey = "";
        private List<String> lines = List.of();

        MusicCard(Rect bounds, long openedMs) {
            super(bounds);
            this.openedMs = openedMs;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            WelcomeSteps.Music m = WelcomeSteps.music(this.openedMs, nowMs);
            PlaybackView v = Session.get().view();
            String key = m == WelcomeSteps.Music.FOUND ? v.title() + v.artist() : "";
            if (m != this.shown || !key.equals(this.trackKey)) {
                this.shown = m;
                this.trackKey = key;
                String s = WelcomeSteps.musicLine(m);
                this.lines = WelcomeSteps.wrap(StudioDraw.faceFor(Fonts.Face.BOLD, s), s, 20.0F, this.bounds.w() - 80.0F);
            }

            Draw.rounded(g, this.bounds, 18.0F, -15394521);
            Draw.ring(g, this.bounds, 18.0F, 1.0F, Theme.white(0.08F));
            int dot = m == WelcomeSteps.Music.FOUND ? -10757748 : (m == WelcomeSteps.Music.LOOKING ? -19569 : -34235);
            float pulse = m == WelcomeSteps.Music.LOOKING ? 0.5F + 0.5F * (float)Math.sin(nowMs / 250.0) : 1.0F;
            Draw.rounded(g, new Rect(this.bounds.x() + 28.0F, this.bounds.y() + 36.0F, 14.0F, 14.0F), 7.0F, Theme.fade(dot, 0.4F + 0.6F * pulse));
            float y = this.bounds.y() + 30.0F;

            for (String l : this.lines) {
                Draw.text(g, StudioDraw.faceFor(Fonts.Face.BOLD, l), l, this.bounds.x() + 58.0F, y, 20.0F, -789256);
                y += 28.0F;
            }

            String hint = I18n.get(m == WelcomeSteps.Music.FOUND ? "lyrica.welcome.music.found_hint" : "lyrica.welcome.music.hint");

            for (String l : WelcomeSteps.wrap(Fonts.Face.UI, hint, 13.5F, this.bounds.w() - 80.0F)) {
                Draw.text(g, Fonts.Face.UI, l, this.bounds.x() + 58.0F, y + 8.0F, 13.5F, -5656899);
                y += 20.0F;
            }
        }
    }

    @Environment(EnvType.CLIENT)
    static final class SceneChoice extends Widget {
        private final SceneKind kind;
        private final String name;
        private final String desc;
        private final String best;
        private final Consumer<SceneKind> pick;
        private List<String> descLines;

        SceneChoice(Rect bounds, SceneKind kind, Consumer<SceneKind> pick) {
            super(bounds);
            this.kind = kind;
            this.pick = pick;
            String id = kind.name().toLowerCase(Locale.ROOT);
            this.name = I18n.get("lyrica.welcome.scene." + id);
            this.desc = I18n.get("lyrica.welcome.scene." + id + ".desc");
            this.best = I18n.get("lyrica.welcome.scene." + id + ".best");
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long nowMs) {
            if (this.descLines == null) {
                this.descLines = WelcomeSteps.wrap(Fonts.Face.UI, this.desc, 13.0F, this.bounds.w() - 32.0F);
            }

            boolean on = Session.get().sceneKind() == this.kind;
            float h = this.hoverAmount(mx, my, nowMs);
            Draw.rounded(g, this.bounds, 18.0F, -15394521);
            Rect pv = new Rect(this.bounds.x() + 2.0F, this.bounds.y() + 2.0F, this.bounds.w() - 4.0F, 150.0F);
            Gui2D.scissor(g, (int)pv.x(), (int)pv.y(), (int)pv.right(), (int)pv.bottom());
            this.preview(g, new Rect(pv.x(), pv.y(), pv.w(), pv.h() + 20.0F));
            g.disableScissor();
            Draw.ring(g, this.bounds, 18.0F, 2.0F, on ? -34235 : Theme.white(0.08F + 0.1F * h));
            float x = this.bounds.x() + 16.0F;
            float y = pv.bottom() + 14.0F;
            Draw.text(g, Fonts.Face.BOLD, this.name, x, y, 17.0F, -789256);
            y += 28.0F;

            for (String l : this.descLines) {
                Draw.text(g, Fonts.Face.UI, l, x, y, 13.0F, -3551782);
                y += 19.5F;
            }

            Draw.text(g, Fonts.Face.UI_BOLD, this.best, x, this.bounds.bottom() - 28.0F, 12.0F, -19569);
        }

        private void preview(GuiGraphics g, Rect r) {
            String demo = I18n.get("lyrica.welcome.preview.line");
            switch (this.kind) {
                case STAGE:
                    Draw.gradient(g, new Rect(r.x(), r.y(), r.w(), r.h() * 0.74F), 0.0F, -14535588, -10659180, false);
                    Draw.fill(g, r.x(), r.y() + r.h() * 0.74F, r.w(), r.h() * 0.26F, -14009808);
                    center(g, Fonts.Face.BOLD, I18n.get("lyrica.welcome.preview.stage"), r, r.y() + 46.0F, 20.0F, -789256);
                    center(g, Fonts.Face.UI, demo, r, r.y() + 80.0F, 12.0F, Theme.white(0.65F));
                    break;
                case GRAFFITI:
                    Draw.fill(g, r.x(), r.y(), r.w(), r.h(), -12959925);

                    for (float gx = r.x() + 28.0F; gx < r.right(); gx += 28.0F) {
                        Draw.fill(g, gx, r.y(), 1.0F, r.h(), 603979776);
                    }

                    for (float gy = r.y() + 28.0F; gy < r.bottom(); gy += 28.0F) {
                        Draw.fill(g, r.x(), gy, r.w(), 1.0F, 603979776);
                    }

                    Draw.text(g, Fonts.Face.BOLD, I18n.get("lyrica.welcome.preview.graffiti1"), r.x() + 22.0F, r.y() + 40.0F, 26.0F, -19569);
                    Draw.text(g, Fonts.Face.BOLD, I18n.get("lyrica.welcome.preview.graffiti2"), r.x() + 96.0F, r.y() + 84.0F, 20.0F, -789256);
                    break;
                default:
                    float bar = r.h() * 0.13F;
                    Draw.fill(g, r.x(), r.y(), r.w(), r.h(), -14472124);
                    Draw.fill(g, r.x(), r.y(), r.w(), bar, -16777216);
                    Draw.fill(g, r.x(), r.bottom() - bar, r.w(), bar, -16777216);
                    center(g, Fonts.Face.UI_BOLD, demo, r, r.bottom() - 56.0F, 14.0F, -789256);
            }
        }

        private static void center(GuiGraphics g, Fonts.Face f, String s, Rect r, float y, float size, int c) {
            Draw.text(g, f, s, r.centerX() - Draw.width(f, s, size) / 2.0F, y, size, c);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && this.contains(mx, my)) {
                this.pick.accept(this.kind);
                return true;
            } else {
                return false;
            }
        }
    }
}

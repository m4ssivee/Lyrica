package io.github.m4ssivee.lyrica.client.welcome;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import io.github.m4ssivee.lyrica.client.compat.Input;
import io.github.m4ssivee.lyrica.client.compat.InputScreen;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.Keys;
import io.github.m4ssivee.lyrica.client.PlayerPicker;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.ui.Button;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Label;
import io.github.m4ssivee.lyrica.client.ui.Panel;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.settings.SceneKind;
import io.github.m4ssivee.lyrica.core.ui.Fit;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public final class WelcomeScreen extends InputScreen {
    private static final int DIM = -1475802350;
    private static final int DONE = -10757748;
    private static final Rect WINDOW = new Rect(52.0F, 36.0F, 1176.0F, 648.0F);
    private static final float LX = 86.0F;
    private static final float LW = 332.0F;
    private static final float RX = 484.0F;
    private static final float RW = 712.0F;
    private static final float TOP = 66.0F;
    private static final float FOOT = 614.0F;
    private final long openedMs = Util.getMillis();
    private int step;
    private boolean dirty;
    private WelcomeSteps.KeyRow listening;
    private Panel root;
    private Fit fit = Fit.of(1, 1);
    private List<String> headline = List.of();
    private List<String> intro = List.of();
    private List<String> footer = List.of();
    private List<String> moreScenes = List.of();
    private static final float MORE_W = 372.0F;
    private static final float MORE_SIZE = 12.5F;

    public WelcomeScreen() {
        super(Component.translatable("lyrica.welcome.title"));
    }

    public static boolean isOpen() {
        return Mc.screen() instanceof WelcomeScreen;
    }

    @Override
    protected void init() {
        this.fit = Fit.of(this.width, this.height);
        this.headline = WelcomeSteps.wrap(Fonts.Face.BOLD, I18n.get("lyrica.welcome.headline"), 34.0F, 332.0F);
        this.intro = WelcomeSteps.wrap(Fonts.Face.UI, I18n.get("lyrica.welcome.intro"), 14.0F, 332.0F);
        this.footer = WelcomeSteps.wrap(Fonts.Face.UI, I18n.get("lyrica.welcome.later", Keys.STUDIO.getTranslatedKeyMessage().getString()), 12.5F, 332.0F);
        this.moreScenes = WelcomeSteps.wrap(Fonts.Face.UI, I18n.get("lyrica.welcome.more_scenes"), 12.5F, 372.0F);
        this.root = new Panel(WINDOW, 24.0F, -351268067, Theme.white(0.1F));
        String skip = I18n.get("lyrica.welcome.skip");
        float sw = Draw.width(Fonts.Face.UI_BOLD, skip, 13.0F) + 30.0F;
        this.root.add(new Button(new Rect(1196.0F - sw, 66.0F, sw, 44.0F), skip, Button.Style.SECONDARY, this::onClose));
        float top = 159.0F;
        float h = 596.0F - top;
        switch (this.step) {
            case 0:
                this.root.add(new WelcomeSteps.MusicCard(new Rect(484.0F, top, 712.0F, 140.0F), this.openedMs));
                this.root.add(new Label(new Rect(484.0F, top + 162.0F, 712.0F, 22.0F), I18n.get("lyrica.player.question"), Fonts.Face.UI_BOLD, 15.0F, -789256));
                this.root.add(new PlayerPicker(new Rect(484.0F, top + 194.0F, 712.0F, 96.0F), null, 150.0F, true));
                break;
            case 1:
                float cw = 228.0F;
                SceneKind[] kinds = new SceneKind[]{SceneKind.STAGE, SceneKind.GRAFFITI, SceneKind.CINEMA};

                for (int i = 0; i < 3; i++) {
                    this.root.add(new WelcomeSteps.SceneChoice(new Rect(484.0F + i * (cw + 14.0F), top, cw, h), kinds[i], k -> {
                        Session.get().activateScene(k.name().toLowerCase(Locale.ROOT));
                        this.dirty = true;
                    }));
                }
                break;
            default:
                float y = top;

                for (KeyMapping m : WelcomeSteps.ROWS) {
                    this.root.add(new WelcomeSteps.KeyRow(new Rect(484.0F, y, 712.0F, 56.0F), m, r -> this.listening = r, r -> r == this.listening));
                    y += 66.0F;
                }
        }
        String primary = switch (this.step) {
            case 0 -> I18n.get(Session.get().hasTrack() ? "lyrica.welcome.continue" : "lyrica.welcome.continue_anyway");
            case 1 -> I18n.get("lyrica.welcome.continue_with", sceneName());
            default -> I18n.get("lyrica.welcome.start");
        };
        float pw = Draw.width(Fonts.Face.UI_BOLD, primary, 13.0F) + 40.0F;
        this.root.add(new Button(new Rect(1196.0F - pw, 614.0F, pw, 44.0F), primary, Button.Style.PRIMARY, this::next));
        if (this.step > 0) {
            String back = I18n.get("lyrica.welcome.back");
            float bw = Draw.width(Fonts.Face.UI_BOLD, back, 13.0F) + 36.0F;
            this.root.add(new Button(new Rect(1196.0F - pw - 12.0F - bw, 614.0F, bw, 44.0F), back, Button.Style.QUIET, () -> this.go(this.step - 1)));
        }
    }

    private static String sceneName() {
        return I18n.get("lyrica.welcome.scene." + Session.get().sceneKind().name().toLowerCase(Locale.ROOT));
    }

    private void go(int s) {
        this.step = s;
        this.listening = null;
        this.dirty = true;
    }

    private void next() {
        if (this.step < 2) {
            this.go(this.step + 1);
        } else {
            this.onClose();
        }
    }

    @Override
    public void onClose() {
        Session s = Session.get();
        s.settings().welcomed = true;
        s.save();
        super.onClose();
    }

    @Override
    public void removed() {
        Session s = Session.get();
        if (!s.settings().welcomed) {
            s.settings().welcomed = true;
            s.save();
        }

        super.removed();
    }

    @Override
    //? if >=26.1 {
    /*public void extractBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    *///?} else {
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    //?}
        Draw.blurBehind(g);
        g.fill(0, 0, this.width, this.height, -1475802350);
    }

    @Override
    //? if >=26.1 {
    /*public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float delta) {
    *///?} else {
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
    //?}
        this.backgroundBeforeRender(g, mouseX, mouseY, delta);
        if (this.dirty) {
            this.dirty = false;
            this.rebuildWidgets();
        }

        if (this.width > 0 && this.height > 0 && !(this.fit.scale() <= 0.0F)) {
            long now = Util.getMillis();
            Minecraft mc = Minecraft.getInstance();
            double mx = this.fit.toDesignX(mc.mouseHandler.getScaledXPos(mc.getWindow()));
            double my = this.fit.toDesignY(mc.mouseHandler.getScaledYPos(mc.getWindow()));
            Gui2D.push(g);
            Gui2D.translate(g, this.fit.offsetX(), this.fit.offsetY());
            Gui2D.scale(g, this.fit.scale(), this.fit.scale());
            this.root.render(g, mx, my, now);
            this.left(g, now);
            this.header(g);
            Gui2D.pop(g);
        }
    }

    private void left(GuiGraphics g, long now) {
        Rect col = new Rect(WINDOW.x() + 1.0F, WINDOW.y() + 1.0F, 400.0F, WINDOW.h() - 2.0F);
        g.enableScissor((int)col.x(), (int)col.y(), (int)col.right(), (int)col.bottom());
        Draw.rounded(g, new Rect(col.x(), col.y(), col.w() + 30.0F, col.h()), 23.0F, 788494917);
        Draw.gradient(g, new Rect(col.x(), col.y() + col.h() * 0.4F, col.w(), col.h() * 0.6F), 0.0F, 0, 527982812, false);
        g.disableScissor();
        float y = 72.0F;
        Draw.rounded(g, new Rect(88.0F, y + 10.0F, 4.0F, 8.0F), 2.0F, -34235);
        Draw.rounded(g, new Rect(95.0F, y + 5.0F, 4.0F, 18.0F), 2.0F, -34235);
        Draw.rounded(g, new Rect(102.0F, y + 8.0F, 4.0F, 12.0F), 2.0F, -19569);
        Draw.rounded(g, new Rect(109.0F, y + 12.0F, 3.0F, 4.0F), 1.5F, -19569);
        Draw.text(g, Fonts.Face.BOLD, I18n.get("lyrica.studio.name"), 124.0F, y + 2.0F, 24.0F, -789256);
        y = 128.0F;

        for (String l : this.headline) {
            Draw.text(g, Fonts.Face.BOLD, l, 86.0F, y, 34.0F, -789256);
            y += 37.5F;
        }

        y += 10.0F;

        for (String l : this.intro) {
            Draw.text(g, Fonts.Face.UI, l, 86.0F, y, 14.0F, -2762526);
            y += 21.0F;
        }

        y += 26.0F;
        WelcomeSteps.Music m = WelcomeSteps.music(this.openedMs, now);

        for (int i = 0; i < 3; i++) {
            boolean cur = i == this.step;
            boolean done = i < this.step;
            Rect r = new Rect(86.0F, y, 332.0F, 56.0F);
            Draw.rounded(g, r, 14.0F, cur ? Theme.alpha(-34235, 0.2F) : 939524096);
            if (cur) {
                Draw.ring(g, r, 14.0F, 1.0F, Theme.alpha(-34235, 0.55F));
            }

            Rect c = new Rect(r.x() + 14.0F, r.y() + 13.0F, 30.0F, 30.0F);
            Draw.rounded(g, c, 15.0F, done ? -10757748 : (cur ? -34235 : Theme.white(0.12F)));
            String n = done ? "✓" : String.valueOf(i + 1);
            Fonts.Face nf = done ? StudioDraw.faceFor(Fonts.Face.UI_BOLD, n) : Fonts.Face.BOLD;
            Draw.text(g, nf, n, c.centerX() - Draw.width(nf, n, 14.0F) / 2.0F, c.centerY() - 7.0F, 14.0F, done ? -16375537 : (cur ? -15069946 : -789256));
            String sub = i == 0 && m == WelcomeSteps.Music.FOUND ? WelcomeSteps.musicLine(m) : I18n.get("lyrica.welcome.step" + (i + 1) + ".sub");
            Draw.text(g, Fonts.Face.UI_BOLD, I18n.get("lyrica.welcome.step" + (i + 1)), r.x() + 58.0F, r.y() + 11.0F, 14.0F, -789256);
            Fonts.Face sf = StudioDraw.faceFor(Fonts.Face.UI, sub);
            Draw.text(g, sf, StudioDraw.ellipsize(sf, sub, 12.5F, 260.0F), r.x() + 58.0F, r.y() + 31.0F, 12.5F, cur ? -7726 : -3551782);
            y += 66.0F;
        }

        float fy = WINDOW.bottom() - 28.0F - this.footer.size() * 19;

        for (String l : this.footer) {
            Draw.text(g, Fonts.Face.UI, l, 86.0F, fy, 12.5F, -3551782);
            fy += 19.0F;
        }
    }

    private void header(GuiGraphics g) {
        String cap = I18n.get("lyrica.welcome.step_of", this.step + 1);
        float x = 484.0F;

        for (int i = 0; i < cap.length(); i++) {
            String ch = cap.substring(i, i + 1);
            Draw.text(g, Fonts.Face.UI_BOLD, ch, x, 66.0F, 12.0F, -19569);
            x += Draw.width(Fonts.Face.UI_BOLD, ch, 12.0F) + 1.2F;
        }

        Draw.text(g, Fonts.Face.BOLD, I18n.get("lyrica.welcome.title" + (this.step + 1)), 484.0F, 86.0F, 24.0F, -789256);
        Draw.text(g, Fonts.Face.UI, I18n.get("lyrica.welcome.lead" + (this.step + 1)), 484.0F, 122.0F, 13.5F, -5656899);
        if (this.step == 1) {
            float y = 614.0F + (44.0F - this.moreScenes.size() * 17.0F) / 2.0F + 2.0F;

            for (String line : this.moreScenes) {
                Draw.text(g, Fonts.Face.UI, line, 484.0F, y, 12.5F, -5656899);
                y += 17.0F;
            }
        } else if (this.step == 2) {
            Draw.text(g, Fonts.Face.UI, I18n.get("lyrica.welcome.keys.note"), 484.0F, 629.0F, 13.0F, -5656899);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.fit.scale() <= 0.0F) {
            return false;
        }

        if (this.listening != null) {
            this.listening = null;
        }

        return this.root.mouseClicked(this.fit.toDesignX(event.x()), this.fit.toDesignY(event.y()), event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return this.fit.scale() <= 0.0F
            ? false
            : this.root.mouseReleased(this.fit.toDesignX(event.x()), this.fit.toDesignY(event.y()), event.button()) || super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.listening != null) {
            if (event.key() != InputConstants.KEY_ESCAPE) {
                WelcomeSteps.bind(this.listening.mapping(), Input.key(event));
                this.dirty = true;
            }

            this.listening = null;
            return true;
        } else {
            return super.keyPressed(event);
        }
    }

    @Override
    public boolean isPauseScreen() {
        // pauses singleplayer like any menu: it opens by itself, mobs must not attack while it is read
        return true;
    }
}

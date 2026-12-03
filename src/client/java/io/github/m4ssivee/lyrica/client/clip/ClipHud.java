package io.github.m4ssivee.lyrica.client.clip;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.client.Guard;
import io.github.m4ssivee.lyrica.client.LyricaMixinPlugin;
import io.github.m4ssivee.lyrica.client.ui.Draw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.clip.Countdown;
import io.github.m4ssivee.lyrica.core.clip.FrameGuide;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class ClipHud {
    private static final int DIM = 1493172224;
    private static final int EDGE = -1275068417;
    private static final int DASH = -855638017;
    private static final String[] NUMBERS = new String[]{"", "1", "2", "3"};
    private static FrameGuide tagFor;
    private static String tag = "";
    private static String tagLang = "";
    private static int unavailable;

    private ClipHud() {
    }

    public static void install() {
        hide(
            1,
            VanillaHudElements.HOTBAR,
            VanillaHudElements.ARMOR_BAR,
            VanillaHudElements.HEALTH_BAR,
            VanillaHudElements.FOOD_BAR,
            VanillaHudElements.AIR_BAR,
            VanillaHudElements.MOUNT_HEALTH,
            VanillaHudElements.INFO_BAR,
            VanillaHudElements.EXPERIENCE_LEVEL,
            VanillaHudElements.HELD_ITEM_TOOLTIP
        );
        hide(4, VanillaHudElements.CHAT);
        hide(16, VanillaHudElements.CROSSHAIR);
        // render-time only: the game keeps its state, the element is just not drawn while recording
        hide(64, VanillaHudElements.SCOREBOARD);
        //? if >=26.1 {
        /*hide(128, VanillaHudElements.MOB_EFFECTS);
        *///?} else {
        hide(128, VanillaHudElements.STATUS_EFFECTS);
        //?}
        hide(256, VanillaHudElements.BOSS_BAR);
        hide(512, VanillaHudElements.SUBTITLES);
        hide(1024, VanillaHudElements.TITLE_AND_SUBTITLE, VanillaHudElements.OVERLAY_MESSAGE);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("lyrica", "clip"), (g, d) -> Guard.run("clip.hud", () -> render(g, d)));
    }

    private static void hide(int bit, Identifier... ids) {
        for (Identifier id : ids) {
            try {
                HudElementRegistry.replaceElement(id, old -> (g, d) -> {
                    if (!Guard.test("clip.hide", () -> ClipMode.hides(bit), false)) {
                        //? if >=26.1 {
                        /*old.extractRenderState(g, d);
                        *///?} else {
                        old.render(g, d);
                        //?}
                    }
                });
            } catch (RuntimeException | LinkageError e) {
                unavailable |= bit;
                LoggerFactory.getLogger("lyrica").warn("Clip mode cannot hide {} on this version", id, e);
            }
        }
    }

    /** Whether clip mode can hide the elements of this bit on this game version. */
    public static boolean available(int bit) {
        if (bit == 2 && !LyricaMixinPlugin.handHooked() || bit == 8 && !LyricaMixinPlugin.nameTagHooked()) {
            return false;
        }

        return (unavailable & bit) == 0;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        int phase = ClipMode.phase();
        if (phase != 0 && Mc.screen() == null) {
            int w = g.guiWidth();
            int h = g.guiHeight();
            if (phase == 1) {
                long t = ClipMode.sinceStart();
                int n = Countdown.number(t);
                if (n > 0) {
                    float size = h * 0.3F;
                    String s = NUMBERS[n];
                    Draw.text(
                        g,
                        Fonts.Face.BOLD,
                        s,
                        (w - Draw.width(Fonts.Face.BOLD, s, size)) / 2.0F,
                        (h - size) / 2.0F,
                        size,
                        Theme.fade(-789256, Countdown.alpha(t))
                    );
                }
            } else {
                FrameGuide guide = ClipMode.guide();
                if (guide != null) {
                    drawGuide(g, new Rect(0.0F, 0.0F, w, h), guide, true, 8.0F);
                }
            }
        }
    }

    public static void drawGuide(GuiGraphics g, Rect area, FrameGuide guide, boolean dimOutside, float text) {
        Rect f = guide.rect(Math.round(area.w()), Math.round(area.h()));
        Rect r = new Rect(area.x() + f.x(), area.y() + f.y(), f.w(), f.h());
        float captionY = area.y() + f.y() + guide.safe(Math.round(area.w()), Math.round(area.h())).h();
        if (dimOutside) {
            Draw.fill(g, area.x(), area.y(), area.w(), r.y() - area.y(), 1493172224);
            Draw.fill(g, area.x(), r.bottom(), area.w(), area.bottom() - r.bottom(), 1493172224);
            Draw.fill(g, area.x(), r.y(), r.x() - area.x(), r.h(), 1493172224);
            Draw.fill(g, r.right(), r.y(), area.right() - r.right(), r.h(), 1493172224);
        }

        Draw.fill(g, r.x(), r.y(), r.w(), 1.0F, -1275068417);
        Draw.fill(g, r.x(), r.bottom() - 1.0F, r.w(), 1.0F, -1275068417);
        Draw.fill(g, r.x(), r.y(), 1.0F, r.h(), -1275068417);
        Draw.fill(g, r.right() - 1.0F, r.y(), 1.0F, r.h(), -1275068417);

        for (float x = r.x() + 4.0F; x < r.right() - 4.0F; x += 8.0F) {
            Draw.fill(g, x, captionY, Math.min(4.0F, r.right() - 4.0F - x), 1.0F, -855638017);
        }

        float pad = 4.0F;
        String cap = I18n.get("lyrica.clip.captionArea");
        float size = fit(cap, text, r.w() - 2.0F * pad - 8.0F);
        float cw = Draw.width(Fonts.Face.UI, cap, size);
        Draw.rounded(g, new Rect(r.x() + pad, captionY + 3.0F, cw + 8.0F, size + 5.0F), 3.0F, -1728053248);
        Draw.text(g, Fonts.Face.UI, cap, r.x() + pad + 4.0F, captionY + 5.5F, size, Theme.white(0.9F));
        String lang = Minecraft.getInstance().getLanguageManager().getSelected();
        if (guide != tagFor || !lang.equals(tagLang)) {
            tagFor = guide;
            tagLang = lang;
            tag = I18n.get("lyrica.clip.frameTag", I18n.get("lyrica.clip.guide." + guide.name().toLowerCase()));
        }

        float ts = fit(tag, text * 0.9F, r.w() - 4.0F * pad);
        float tw = Draw.width(Fonts.Face.UI_BOLD, tag, ts);
        Draw.rounded(g, new Rect(r.x() + pad, r.y() + pad, tw + 8.0F, ts + 6.0F), 3.0F, -1728053248);
        Draw.text(g, Fonts.Face.UI_BOLD, tag, r.x() + pad + 4.0F, r.y() + pad + 3.0F, ts, -789256);
    }

    private static float fit(String s, float size, float room) {
        float w = Draw.width(Fonts.Face.UI, s, size);
        return w <= room ? size : Math.max(3.0F, size * room / w);
    }
}

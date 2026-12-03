package io.github.m4ssivee.lyrica.client.clip;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import com.mojang.blaze3d.platform.Window;
import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.core.clip.ClipState;
import io.github.m4ssivee.lyrica.core.clip.FrameGuide;
import io.github.m4ssivee.lyrica.core.settings.Settings;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

@Environment(EnvType.CLIENT)
public final class ClipMode {
    private static final float MARGIN_BLOCKS = 1.0F;
    private static final float WIDTH_SHARE = 0.9F;
    private static final ClipState STATE = new ClipState();
    private static Object level;

    private ClipMode() {
    }

    private static Settings settings() {
        return Session.get().settings();
    }

    public static void toggle() {
        if (!STATE.toggle(System.currentTimeMillis(), settings().clipCountdown)) {
            offMessage();
        }
    }

    public static void stop() {
        if (STATE.on()) {
            STATE.stop();
            offMessage();
        }
    }

    public static boolean on() {
        return STATE.on();
    }

    private static void offMessage() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui != null) {
            Mc.actionBar(Component.translatable("lyrica.clip.off"));
        }
    }

    public static void tick(Minecraft mc) {
        if (mc.level != level) {
            level = mc.level;
            STATE.stop();
        }
    }

    public static int phase() {
        return STATE.phase(System.currentTimeMillis());
    }

    public static long sinceStart() {
        return STATE.sinceStart(System.currentTimeMillis());
    }

    public static boolean hides(int bit) {
        Session s = Session.get();
        return s != null && (STATE.hidden(s.settings().clipHide, System.currentTimeMillis()) & bit) != 0;
    }

    public static int intensity(int look) {
        return STATE.intensityOverride(settings().clipMaxIntensity, System.currentTimeMillis()) > 0.0F ? 100 : look;
    }

    public static FrameGuide guide() {
        FrameGuide g = settings().clipGuide;
        return phase() == 2 && g != FrameGuide.OFF ? g : null;
    }

    private static float pxPerBlockAtOne(Window w) {
        double fov = Math.toRadians(Minecraft.getInstance().options.fov().get().intValue());
        return (float)(w.getHeight() / (2.0 * Math.tan(fov / 2.0)));
    }

    public static float widthBlocks(float distance) {
        FrameGuide g = guide();
        Window w = Minecraft.getInstance().getWindow();
        if (g != null && w.getGuiScaledWidth() > 0) {
            Rect r = g.rect(w.getGuiScaledWidth(), w.getGuiScaledHeight());
            float px = r.w() / w.getGuiScaledWidth() * w.getWidth();
            return 0.9F * px * distance / pxPerBlockAtOne(w);
        } else {
            return Float.MAX_VALUE;
        }
    }

    public static int minHeight(int distance, int height) {
        FrameGuide g = guide();
        Window w = Minecraft.getInstance().getWindow();
        if (g != null && w.getGuiScaledHeight() > 0) {
            int gh = w.getGuiScaledHeight();
            Rect safe = g.safe(w.getGuiScaledWidth(), gh);
            float below = (safe.bottom() - gh / 2.0F) / gh * w.getHeight() * Math.max(1, distance) / pxPerBlockAtOne(w);
            return Math.max(height, (int)Math.ceil(-below + 1.0F));
        } else {
            return height;
        }
    }
}

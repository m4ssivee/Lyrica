package io.github.m4ssivee.lyrica.client.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.nio.file.Path;
import net.minecraft.network.chat.Component;

/** Game state accessors that moved between versions (26.2 moved screens and overlays into {@code Gui}). */
@Environment(EnvType.CLIENT)
public final class Mc {
    private Mc() {
    }

    public static Screen screen() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gui.screen();
        *///?} else {
        return Minecraft.getInstance().screen;
        //?}
    }

    public static void setScreen(Screen screen) {
        //? if >=26.2 {
        /*Minecraft.getInstance().gui.setScreen(screen);
        *///?} else {
        Minecraft.getInstance().setScreen(screen);
        //?}
    }

    /** Whether a loading overlay (resource reload, world load) covers the game. */
    public static boolean overlayShown() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gui.overlay() != null;
        *///?} else {
        return Minecraft.getInstance().getOverlay() != null;
        //?}
    }

    /** The action bar message above the hotbar. */
    public static void actionBar(Component message) {
        //? if >=26.2 {
        /*Minecraft.getInstance().gui.hud.setOverlayMessage(message, false);
        *///?} else {
        Minecraft.getInstance().gui.setOverlayMessage(message, false);
        //?}
    }

    public static Camera mainCamera() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gameRenderer.mainCamera();
        *///?} else {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
        //?}
    }

    /** The camera's yaw in degrees ({@code Camera.yRot()} from 1.21.11, {@code getYRot()} before). */
    public static float yaw(Camera camera) {
        //? if >=1.21.11 {
        return camera.yRot();
        //?} else {
        /*return camera.getYRot();
        *///?}
    }

    /** The camera's position ({@code Camera.position()} from 1.21.6, {@code getPosition()} before). */
    public static net.minecraft.world.phys.Vec3 position(Camera camera) {
        //? if >=1.21.6 {
        return camera.position();
        //?} else {
        /*return camera.getPosition();
        *///?}
    }

    /** The camera's pitch in degrees. */
    public static float pitch(Camera camera) {
        //? if >=1.21.11 {
        return camera.xRot();
        //?} else {
        /*return camera.getXRot();
        *///?}
    }

    /** Whether the key belongs to the debug (F3) category, which may share keys with others (1.21.11+ only). */
    public static boolean debugKey(KeyMapping key) {
        //? if >=1.21.11 {
        return key.getCategory() == KeyMapping.Category.DEBUG;
        //?} else {
        /*return false;
        *///?}
    }

    /** Mouse x in GUI-scaled coordinates ({@code MouseHandler.getScaledXPos} from 1.21.5). */
    public static double mouseX() {
        Minecraft mc = Minecraft.getInstance();
        //? if >=1.21.5 {
        return mc.mouseHandler.getScaledXPos(mc.getWindow());
        //?} else {
        /*return mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        *///?}
    }

    /** Mouse y in GUI-scaled coordinates. */
    public static double mouseY() {
        Minecraft mc = Minecraft.getInstance();
        //? if >=1.21.5 {
        return mc.mouseHandler.getScaledYPos(mc.getWindow());
        //?} else {
        /*return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
        *///?}
    }

    /** Lowest block y of the level ({@code getMinY} from 1.21.2, {@code getMinBuildHeight} before). */
    public static int minY(net.minecraft.world.level.LevelHeightAccessor level) {
        //? if >=1.21.2 {
        return level.getMinY();
        //?} else {
        /*return level.getMinBuildHeight();
        *///?}
    }

    /** Highest block y of the level, inclusive ({@code getMaxBuildHeight} before 1.21.2 is exclusive). */
    public static int maxY(net.minecraft.world.level.LevelHeightAccessor level) {
        //? if >=1.21.2 {
        return level.getMaxY();
        //?} else {
        /*return level.getMaxBuildHeight() - 1;
        *///?}
    }

    /** Whether the block state is an opaque full cube for rendering (took the level and position before 1.21.2). */
    public static boolean solidRender(
        net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos
    ) {
        //? if >=1.21.2 {
        return state.isSolidRender();
        //?} else {
        /*return state.isSolidRender(level, pos);
        *///?}
    }

    /** Sets an ARGB pixel ({@code setPixel} from 1.21.2; before, {@code setPixelRGBA} takes ABGR). */
    public static void setPixel(com.mojang.blaze3d.platform.NativeImage image, int x, int y, int argb) {
        //? if >=1.21.2 {
        image.setPixel(x, y, argb);
        //?} else {
        /*image.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb >> 16 & 0xFF) | (argb & 0xFF) << 16);
        *///?}
    }

    /** Opens a folder in the system file manager. */
    public static void openPath(Path dir) {
        //? if >=26.3 {
        /*com.mojang.blaze3d.Blaze3D.openPath(dir);
        *///?} else {
        net.minecraft.util.Util.getPlatform().openPath(dir);
        //?}
    }
}

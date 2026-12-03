package io.github.m4ssivee.lyrica.client.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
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

    /** Opens a folder in the system file manager. */
    public static void openPath(Path dir) {
        //? if >=26.3 {
        /*com.mojang.blaze3d.Blaze3D.openPath(dir);
        *///?} else {
        net.minecraft.util.Util.getPlatform().openPath(dir);
        //?}
    }
}

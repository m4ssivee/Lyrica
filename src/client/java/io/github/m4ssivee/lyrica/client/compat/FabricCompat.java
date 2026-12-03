package io.github.m4ssivee.lyrica.client.compat;

import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
*///?} else {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
//?}

/** Fabric API calls whose names changed between game versions. */
@Environment(EnvType.CLIENT)
public final class FabricCompat {
    private FabricCompat() {
    }

    /** Called once per frame while the world's entities are submitted, with what the scenes draw into. */
    public static void onWorld(Consumer<WorldPass> pass) {
        //? if >=26.1 {
        /*LevelRenderEvents.COLLECT_SUBMITS.register(c -> pass.accept(new WorldPass(c.poseStack(), c.submitNodeCollector(), c.levelState().cameraRenderState)));
        *///?} else {
        WorldRenderEvents.AFTER_ENTITIES.register(c -> pass.accept(new WorldPass(c.matrices(), c.commandQueue(), c.worldState().cameraRenderState)));
        //?}
    }

    public static KeyMapping registerKey(KeyMapping mapping) {
        //? if >=26.1 {
        /*return KeyMappingHelper.registerKeyMapping(mapping);
        *///?} else {
        return KeyBindingHelper.registerKeyBinding(mapping);
        //?}
    }

    /** Registers a client reload listener that runs after the fonts were reloaded. */
    public static void reloadAfterFonts(Identifier id, ResourceManagerReloadListener listener) {
        ResourceLoader loader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        //? if >=26.1 {
        /*loader.registerReloadListener(id, listener);
        loader.addListenerOrdering(ResourceReloaderKeys.Client.FONTS, id);
        *///?} else {
        loader.registerReloader(id, listener);
        loader.addReloaderOrdering(ResourceReloaderKeys.Client.FONTS, id);
        //?}
    }

    /** The screen's widget list; adding to it shows the widget. */
    public static List<AbstractWidget> widgets(Screen screen) {
        //? if >=26.1 {
        /*return Screens.getWidgets(screen);
        *///?} else {
        return Screens.getButtons(screen);
        //?}
    }
}

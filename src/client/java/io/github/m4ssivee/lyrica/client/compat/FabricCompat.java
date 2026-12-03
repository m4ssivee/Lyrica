package io.github.m4ssivee.lyrica.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
*///?} else if >=1.21.10 {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
//?} else if >=1.21.9 {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
*///?} else {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
*///?}
//? if >=1.21.9 {
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
//?} else {
/*import java.util.Collection;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourceReloadListenerKeys;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
*///?}

/** Fabric API calls whose names changed between game versions. */
@Environment(EnvType.CLIENT)
public final class FabricCompat {
    private static final Map<String, Object> CATEGORIES = new HashMap<>();
    private static Consumer<WorldPass> worldPass;

    private FabricCompat() {
    }

    /** Called once per frame while the world's entities are submitted, with what the scenes draw into. */
    public static void onWorld(Consumer<WorldPass> pass) {
        //? if =1.21.9 {
        /*worldPass = pass;
        *///?} else if >=26.1 {
        /*LevelRenderEvents.COLLECT_SUBMITS.register(c -> pass.accept(new WorldPass(c.poseStack(), c.submitNodeCollector(), c.levelState().cameraRenderState)));
        *///?} else if >=1.21.10 {
        WorldRenderEvents.AFTER_ENTITIES.register(c -> pass.accept(new WorldPass(c.matrices(), c.commandQueue(), c.worldState().cameraRenderState)));
        //?} else {
        /*// Before 1.21.9: draw straight into the event's buffers (compat.world.SubmitNodeCollector stands in).
        WorldRenderEvents.AFTER_ENTITIES.register(c -> {
            if (c.consumers() != null) {
                PoseStack pose = c.matrixStack() != null ? c.matrixStack() : new PoseStack();
                pass.accept(new WorldPass(pose, new SubmitNodeCollector(c.consumers()), CameraRenderState.of(c.camera())));
            }
        });
        *///?}
    }

    /** 1.21.9: called by WorldHookMixin after the entities were submitted (no Fabric world render event there). */
    public static void fireWorld(PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Consumer<WorldPass> pass = worldPass;
        if (pass != null) {
            pass.accept(new WorldPass(pose, collector, camera));
        }
    }

    /** A key mapping in Lyrica's category {@code key.category.lyrica.<category>} (a Category object from 1.21.9). */
    public static KeyMapping keyMapping(String name, int key, String category) {
        //? if >=1.21.9 {
        KeyMapping.Category c = (KeyMapping.Category)CATEGORIES.computeIfAbsent(
            category, k -> KeyMapping.Category.register(Identifier.fromNamespaceAndPath("lyrica", k))
        );
        return new KeyMapping(name, key, c);
        //?} else {
        /*return new KeyMapping(name, key, "key.category.lyrica." + category);
        *///?}
    }

    public static KeyMapping registerKey(KeyMapping mapping) {
        //? if >=26.1 {
        /*return KeyMappingHelper.registerKeyMapping(mapping);
        *///?} else {
        return KeyBindingHelper.registerKeyBinding(mapping);
        //?}
    }

    /** Runs {@code action} after a key press on the screen that matches {@code mapping}. */
    public static void afterKeyPress(Screen screen, KeyMapping mapping, Runnable action) {
        //? if >=1.21.9 {
        ScreenKeyboardEvents.afterKeyPress(screen).register((s, key) -> {
            if (mapping.matches(key)) {
                action.run();
            }
        });
        //?} else {
        /*ScreenKeyboardEvents.afterKeyPress(screen).register((s, key, scancode, modifiers) -> {
            if (mapping.matches(key, scancode)) {
                action.run();
            }
        });
        *///?}
    }

    /** Registers a client reload listener that runs after the fonts were reloaded. */
    public static void reloadAfterFonts(Identifier id, ResourceManagerReloadListener listener) {
        //? if >=26.1 {
        /*ResourceLoader loader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        loader.registerReloadListener(id, listener);
        loader.addListenerOrdering(ResourceReloaderKeys.Client.FONTS, id);
        *///?} else if >=1.21.9 {
        ResourceLoader loader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        loader.registerReloader(id, listener);
        loader.addReloaderOrdering(ResourceReloaderKeys.Client.FONTS, id);
        //?} else {
        /*ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public Identifier getFabricId() {
                return id;
            }

            @Override
            public Collection<Identifier> getFabricDependencies() {
                return List.of(ResourceReloadListenerKeys.FONTS);
            }

            @Override
            public void onResourceManagerReload(ResourceManager manager) {
                listener.onResourceManagerReload(manager);
            }
        });
        *///?}
    }

    /** Registers a built-in resource pack that is always on (its files are in {@code resourcepacks/<id path>}). */
    public static boolean registerAlwaysOnPack(Identifier id, ModContainer container, Component name) {
        //? if >=1.21.11 {
        return ResourceLoader.registerBuiltinPack(id, container, name, net.fabricmc.fabric.api.resource.v1.pack.PackActivationType.ALWAYS_ENABLED);
        //?} else {
        /*return net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
            id, container, name, net.fabricmc.fabric.api.resource.ResourcePackActivationType.ALWAYS_ENABLED);
        *///?}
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

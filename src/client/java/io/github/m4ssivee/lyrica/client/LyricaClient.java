package io.github.m4ssivee.lyrica.client;

import io.github.m4ssivee.lyrica.client.clip.ClipHud;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.pvp.PvpWatch;
import io.github.m4ssivee.lyrica.client.scene.SceneHost;
import io.github.m4ssivee.lyrica.client.studio.DisabledReasons;
import io.github.m4ssivee.lyrica.client.studio.StudioDraw;
import io.github.m4ssivee.lyrica.client.studio.StudioScreen;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.dev.DevLook;
import io.github.m4ssivee.lyrica.client.ui.dev.WidgetGallery;
import io.github.m4ssivee.lyrica.client.welcome.WelcomeScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys.Client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class LyricaClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    private static final int OFFSET_STEP_MS = 100;
    private static int welcomeTicks;

    @Override
    public void onInitializeClient() {
        LOGGER.info("Lyrica 2 build 1");
        Session session = Session.start();
        Fonts.loadCustomFont(session.fontFolder(), session.fontFolder().resolveSibling("fontpack"));
        Keys.init();
        SceneHost scenes = new SceneHost();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Guard.run("session.tick", () -> session.tick(client));
            Guard.run("scene.tick", () -> scenes.tick(client));
            Guard.run("welcome.tick", () -> welcomeTick(client, session));
            Guard.run("keys", () -> {
                while (Keys.STUDIO.consumeClick()) {
                    if (client.screen == null) {
                        openStudio(client);
                    }
                }

                while (Keys.EARLIER.consumeClick()) {
                    if (client.screen == null) {
                        session.nudgeOffset(100);
                    }
                }

                while (Keys.LATER.consumeClick()) {
                    if (client.screen == null) {
                        session.nudgeOffset(-100);
                    }
                }
            });
            Guard.run("clip.tick", () -> {
                ClipMode.tick(client);

                while (Keys.CLIP.consumeClick()) {
                    if (client.screen == null || ClipMode.on()) {
                        ClipMode.toggle();
                    }
                }
            });
            Guard.run("pvp.tick", () -> {
                PvpWatch.tick(client);

                while (Keys.PVP.consumeClick()) {
                    if (client.screen == null) {
                        PvpWatch.keyToggle(client);
                    }
                }
            });
            Guard.run("hide.key", () -> {
                while (Keys.HIDE.consumeClick()) {
                    if (client.screen == null) {
                        session.toggleLyricsShown();
                        showHiddenMessage(client, session.lyricsShown());
                    }
                }
            });
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> Guard.reset());
        ScreenEvents.AFTER_INIT
            .register(
                (client, screen, width, height) -> Guard.run("screen.init", () -> {
                    if (screen instanceof StudioScreen) {
                        ClipMode.stop();
                    }

                    ScreenKeyboardEvents.afterKeyPress(screen).register((s, key) -> Guard.run("clip.key", () -> {
                        if (Keys.CLIP.matches(key) && ClipMode.on()) {
                            ClipMode.stop();
                        }
                    }));
                    if (screen instanceof PauseScreen) {
                        Screens.getButtons(screen)
                            .add(Button.builder(Component.translatable("lyrica.studio.pause_button"), b -> openStudio(client)).bounds(6, 6, 60, 20).build());
                    }
                })
            );
        Identifier reload = Identifier.fromNamespaceAndPath("lyrica", "font_caches");
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(reload, (ResourceManagerReloadListener)manager -> {
            Fonts.clearCache();
            StudioDraw.clearCache();
            DisabledReasons.clearCache();
            scenes.clearCaches();
        });
        ResourceLoader.get(PackType.CLIENT_RESOURCES).addReloaderOrdering(Client.FONTS, reload);
        WorldRenderEvents.AFTER_ENTITIES.register(scenes::world);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("lyrica", "scene"), scenes::hud);
        ClipHud.install();
        PvpWatch.install();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> session.shutdown());
        WidgetGallery.install();
        DevLook.install();
    }

    private static void showHiddenMessage(Minecraft client, boolean shown) {
        Component msg = shown ? Component.translatable("lyrica.hide.shown") : Component.translatable("lyrica.hide.hidden", Keys.HIDE.getTranslatedKeyMessage());
        client.gui.setOverlayMessage(msg, false);
    }

    private static void openStudio(Minecraft client) {
        client.setScreen(new StudioScreen(StudioScreen.defaultPages().get(0)));
    }

    private static void welcomeTick(Minecraft client, Session session) {
        if (!session.settings().welcomed && client.level != null && client.player != null) {
            if (client.screen == null
                && client.getOverlay() == null
                && !(PvpWatch.blend() > 0.0F)
                && client.player.hurtTime <= 0
                && (client.player.tickCount - client.player.getLastHurtByMobTimestamp() >= 20 || client.player.getLastHurtByMob() == null)) {
                if (++welcomeTicks >= 30) {
                    welcomeTicks = 0;
                    client.setScreen(new WelcomeScreen());
                }
            } else {
                welcomeTicks = 0;
            }
        } else {
            welcomeTicks = 0;
        }
    }
}

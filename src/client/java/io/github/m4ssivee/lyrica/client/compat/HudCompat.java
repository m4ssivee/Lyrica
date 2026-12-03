package io.github.m4ssivee.lyrica.client.compat;

import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
*///?}

/**
 * HUD registration. From 1.21.6 Fabric has a HUD element registry with one id per vanilla element; 1.21.5 has the
 * coarser layered drawer (one layer holds the hotbar with all status bars), so the groups below map to fewer ids there.
 */
@Environment(EnvType.CLIENT)
public final class HudCompat {
    private HudCompat() {
    }

    /** Draws {@code hud} above the vanilla HUD. */
    public static void addLast(Identifier id, BiConsumer<GuiGraphics, DeltaTracker> hud) {
        //? if >=1.21.6 {
        HudElementRegistry.addLast(id, (g, d) -> hud.accept(g, d));
        //?} else {
        /*HudLayerRegistrationCallback.EVENT.register(layers -> layers.addLayer(IdentifiedLayer.of(id, (g, d) -> hud.accept(g, d))));
        *///?}
    }

    /** Skips the vanilla HUD element {@code id} while {@code hidden} says so. */
    public static void hideWhile(Identifier id, BooleanSupplier hidden) {
        //? if >=26.1 {
        /*HudElementRegistry.replaceElement(id, old -> (g, d) -> {
            if (!hidden.getAsBoolean()) {
                old.extractRenderState(g, d);
            }
        });
        *///?} else if >=1.21.6 {
        HudElementRegistry.replaceElement(id, old -> (g, d) -> {
            if (!hidden.getAsBoolean()) {
                old.render(g, d);
            }
        });
        //?} else {
        /*// The layers are replaced later, when the HUD is built: a missing layer must not break the HUD.
        HudLayerRegistrationCallback.EVENT.register(layers -> {
            try {
                layers.replaceLayer(id, old -> IdentifiedLayer.of(id, (g, d) -> {
                    if (!hidden.getAsBoolean()) {
                        old.render(g, d);
                    }
                }));
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger("lyrica").warn("Clip mode cannot hide {} on this version", id, e);
            }
        });
        *///?}
    }

    /** Hotbar, health/armor/food/air/mount bars, experience bar and level, held item name. */
    public static Identifier[] bars() {
        //? if >=1.21.6 {
        return new Identifier[]{
            VanillaHudElements.HOTBAR,
            VanillaHudElements.ARMOR_BAR,
            VanillaHudElements.HEALTH_BAR,
            VanillaHudElements.FOOD_BAR,
            VanillaHudElements.AIR_BAR,
            VanillaHudElements.MOUNT_HEALTH,
            VanillaHudElements.INFO_BAR,
            VanillaHudElements.EXPERIENCE_LEVEL,
            VanillaHudElements.HELD_ITEM_TOOLTIP
        };
        //?} else {
        /*return new Identifier[]{IdentifiedLayer.HOTBAR_AND_BARS, IdentifiedLayer.EXPERIENCE_LEVEL};
        *///?}
    }

    public static Identifier[] chat() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.CHAT};
        //?} else {
        /*return new Identifier[]{IdentifiedLayer.CHAT};
        *///?}
    }

    public static Identifier[] crosshair() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.CROSSHAIR};
        //?} else {
        /*return new Identifier[]{IdentifiedLayer.CROSSHAIR};
        *///?}
    }

    public static Identifier[] scoreboard() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.SCOREBOARD};
        //?} else {
        /*return new Identifier[]{IdentifiedLayer.SCOREBOARD};
        *///?}
    }

    public static Identifier[] effects() {
        //? if >=26.1 {
        /*return new Identifier[]{VanillaHudElements.MOB_EFFECTS};
        *///?} else if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.STATUS_EFFECTS};
        //?} else {
        /*return new Identifier[]{IdentifiedLayer.STATUS_EFFECTS};
        *///?}
    }

    public static Identifier[] bossBar() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.BOSS_BAR};
        //?} else {
        /*return new Identifier[]{IdentifiedLayer.BOSS_BAR};
        *///?}
    }

    public static Identifier[] subtitles() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.SUBTITLES};
        //?} else {
        /*return new Identifier[]{IdentifiedLayer.SUBTITLES};
        *///?}
    }

    public static Identifier[] titles() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.TITLE_AND_SUBTITLE, VanillaHudElements.OVERLAY_MESSAGE};
        //?} else {
        /*return new Identifier[]{IdentifiedLayer.TITLE_AND_SUBTITLE, IdentifiedLayer.OVERLAY_MESSAGE};
        *///?}
    }
}

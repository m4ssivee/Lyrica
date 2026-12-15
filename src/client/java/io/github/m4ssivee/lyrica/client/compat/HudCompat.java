package io.github.m4ssivee.lyrica.client.compat;

import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
//? if >=26.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
*///?}
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
//?} else if >=1.21.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
*///?} else {
/*import io.github.m4ssivee.lyrica.client.LyricaMixinPlugin;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * HUD registration. From 1.21.6 Fabric has a HUD element registry with one id per vanilla element; 1.21.4-1.21.5 have
 * the coarser layered drawer (one layer holds the hotbar with all status bars), so the groups below map to fewer ids
 * there. Before 1.21.4 Fabric only has HudRenderCallback: the same layers are skipped by HudHideMixin, with
 * Lyrica's own ids for them.
 */
@Environment(EnvType.CLIENT)
public final class HudCompat {
    //? if <1.21.4 {
    /*public static final Identifier HOTBAR_AND_BARS = layer("hotbar_and_bars");
    public static final Identifier EXPERIENCE_LEVEL = layer("experience_level");
    public static final Identifier CHAT = layer("chat");
    public static final Identifier CROSSHAIR = layer("crosshair");
    public static final Identifier SCOREBOARD = layer("scoreboard");
    public static final Identifier STATUS_EFFECTS = layer("status_effects");
    public static final Identifier BOSS_BAR = layer("boss_bar");
    public static final Identifier SUBTITLES = layer("subtitles");
    public static final Identifier TITLE_AND_SUBTITLE = layer("title_and_subtitle");
    public static final Identifier OVERLAY_MESSAGE = layer("overlay_message");
    private static final Map<Identifier, BooleanSupplier> HIDDEN = new ConcurrentHashMap<>();

    private static Identifier layer(String name) {
        return Identifier.fromNamespaceAndPath("lyrica", "hud/" + name);
    }

    /^* Called by HudHideMixin at the start of a vanilla HUD layer: skips it while it is hidden. ^/
    public static void skip(Identifier id, CallbackInfo ci) {
        BooleanSupplier hidden = HIDDEN.get(id);
        if (hidden != null && hidden.getAsBoolean()) {
            ci.cancel();
        }
    }
    *///?}

    private HudCompat() {
    }

    /** Whether vanilla HUD elements can be hidden on this version (before 1.21.4: whether HudHideMixin attached). */
    public static boolean hidingWorks() {
        //? if <1.21.4 {
        /*return LyricaMixinPlugin.hudHooked();
        *///?} else {
        return true;
        //?}
    }

    /** Draws {@code hud} above the vanilla HUD. */
    public static void addLast(Identifier id, BiConsumer<GuiGraphics, DeltaTracker> hud) {
        //? if >=26.4 {
        /*// 26.4: HUD elements only extract (the delta comes from the extractor).
        HudElementRegistry.addLast(id, g -> hud.accept(g, g.deltaTracker()));
        *///?} else if >=1.21.6 {
        HudElementRegistry.addLast(id, (g, d) -> hud.accept(g, d));
        //?} else if >=1.21.4 {
        /*HudLayerRegistrationCallback.EVENT.register(layers -> layers.addLayer(IdentifiedLayer.of(id, (g, d) -> hud.accept(g, d))));
        *///?} else {
        /*// Runs after every vanilla layer was drawn.
        HudRenderCallback.EVENT.register((g, d) -> hud.accept(g, d));
        *///?}
    }

    /** Skips the vanilla HUD element {@code id} while {@code hidden} says so. */
    public static void hideWhile(Identifier id, BooleanSupplier hidden) {
        //? if >=26.4 {
        /*// The wrapper keeps the element's per-tick update running while it is hidden.
        HudElementRegistry.replaceElement(id, old -> new HudElement() {
            @Override
            public void update(DeltaTracker delta) {
                old.update(delta);
            }

            @Override
            public void extractRenderState(GuiGraphics g) {
                if (!hidden.getAsBoolean()) {
                    old.extractRenderState(g);
                }
            }
        });
        *///?} else if >=26.1 {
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
        //?} else if >=1.21.4 {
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
        *///?} else {
        /*HIDDEN.put(id, hidden);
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
        //?} else if >=1.21.4 {
        /*return new Identifier[]{IdentifiedLayer.HOTBAR_AND_BARS, IdentifiedLayer.EXPERIENCE_LEVEL};
        *///?} else {
        /*return new Identifier[]{HOTBAR_AND_BARS, EXPERIENCE_LEVEL};
        *///?}
    }

    public static Identifier[] chat() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.CHAT};
        //?} else if >=1.21.4 {
        /*return new Identifier[]{IdentifiedLayer.CHAT};
        *///?} else {
        /*return new Identifier[]{CHAT};
        *///?}
    }

    public static Identifier[] crosshair() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.CROSSHAIR};
        //?} else if >=1.21.4 {
        /*return new Identifier[]{IdentifiedLayer.CROSSHAIR};
        *///?} else {
        /*return new Identifier[]{CROSSHAIR};
        *///?}
    }

    public static Identifier[] scoreboard() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.SCOREBOARD};
        //?} else if >=1.21.4 {
        /*return new Identifier[]{IdentifiedLayer.SCOREBOARD};
        *///?} else {
        /*return new Identifier[]{SCOREBOARD};
        *///?}
    }

    public static Identifier[] effects() {
        //? if >=26.1 {
        /*return new Identifier[]{VanillaHudElements.MOB_EFFECTS};
        *///?} else if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.STATUS_EFFECTS};
        //?} else if >=1.21.4 {
        /*return new Identifier[]{IdentifiedLayer.STATUS_EFFECTS};
        *///?} else {
        /*return new Identifier[]{STATUS_EFFECTS};
        *///?}
    }

    public static Identifier[] bossBar() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.BOSS_BAR};
        //?} else if >=1.21.4 {
        /*return new Identifier[]{IdentifiedLayer.BOSS_BAR};
        *///?} else {
        /*return new Identifier[]{BOSS_BAR};
        *///?}
    }

    public static Identifier[] subtitles() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.SUBTITLES};
        //?} else if >=1.21.4 {
        /*return new Identifier[]{IdentifiedLayer.SUBTITLES};
        *///?} else {
        /*return new Identifier[]{SUBTITLES};
        *///?}
    }

    public static Identifier[] titles() {
        //? if >=1.21.6 {
        return new Identifier[]{VanillaHudElements.TITLE_AND_SUBTITLE, VanillaHudElements.OVERLAY_MESSAGE};
        //?} else if >=1.21.4 {
        /*return new Identifier[]{IdentifiedLayer.TITLE_AND_SUBTITLE, IdentifiedLayer.OVERLAY_MESSAGE};
        *///?} else {
        /*return new Identifier[]{TITLE_AND_SUBTITLE, OVERLAY_MESSAGE};
        *///?}
    }
}

package io.github.m4ssivee.lyrica.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.4 {
/*import io.github.m4ssivee.lyrica.client.compat.HudCompat;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

/**
 * Clip mode's HUD hiding before 1.21.4, whose Fabric API cannot replace vanilla HUD layers: skips the same layers
 * (HudCompat ids) at the start of the Gui methods that draw them. From 1.21.4 Fabric's HUD layer API is used and this
 * mixin is not applied (see LyricaMixinPlugin).
 */
@Environment(EnvType.CLIENT)
//? if <1.21.4 {
/*@Mixin(Gui.class)
abstract class HudHideMixin {
    @Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudBars(CallbackInfo ci) {
        HudCompat.skip(HudCompat.HOTBAR_AND_BARS, ci);
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudLevel(CallbackInfo ci) {
        HudCompat.skip(HudCompat.EXPERIENCE_LEVEL, ci);
    }

    @Inject(method = "renderChat", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudChat(CallbackInfo ci) {
        HudCompat.skip(HudCompat.CHAT, ci);
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudCrosshair(CallbackInfo ci) {
        HudCompat.skip(HudCompat.CROSSHAIR, ci);
    }

    @Inject(method = "renderScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudScoreboard(CallbackInfo ci) {
        HudCompat.skip(HudCompat.SCOREBOARD, ci);
    }

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudEffects(CallbackInfo ci) {
        HudCompat.skip(HudCompat.STATUS_EFFECTS, ci);
    }

    @Inject(method = "renderTitle", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudTitle(CallbackInfo ci) {
        HudCompat.skip(HudCompat.TITLE_AND_SUBTITLE, ci);
    }

    @Inject(method = "renderOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudOverlayMessage(CallbackInfo ci) {
        HudCompat.skip(HudCompat.OVERLAY_MESSAGE, ci);
    }
}
*///?} else {
@Mixin(Minecraft.class)
abstract class HudHideMixin {
}
//?}

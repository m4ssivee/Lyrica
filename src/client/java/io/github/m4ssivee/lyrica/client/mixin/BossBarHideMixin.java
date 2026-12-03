package io.github.m4ssivee.lyrica.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.4 {
/*import io.github.m4ssivee.lyrica.client.compat.HudCompat;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

/**
 * Before 1.21.4: the boss bar layer is a lambda in Gui, so clip mode skips the overlay's render instead (see
 * HudHideMixin). Not applied from 1.21.4.
 */
@Environment(EnvType.CLIENT)
//? if <1.21.4 {
/*@Mixin(BossHealthOverlay.class)
abstract class BossBarHideMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudBossBar(CallbackInfo ci) {
        HudCompat.skip(HudCompat.BOSS_BAR, ci);
    }
}
*///?} else {
@Mixin(Minecraft.class)
abstract class BossBarHideMixin {
}
//?}

package io.github.m4ssivee.lyrica.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.4 {
/*import io.github.m4ssivee.lyrica.client.compat.HudCompat;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

/** Before 1.21.4: clip mode skips the subtitle overlay (see HudHideMixin). Not applied from 1.21.4. */
@Environment(EnvType.CLIENT)
//? if <1.21.4 {
/*@Mixin(SubtitleOverlay.class)
abstract class SubtitleHideMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHudSubtitles(CallbackInfo ci) {
        HudCompat.skip(HudCompat.SUBTITLES, ci);
    }
}
*///?} else {
@Mixin(Minecraft.class)
abstract class SubtitleHideMixin {
}
//?}

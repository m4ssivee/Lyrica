package io.github.m4ssivee.lyrica.client.mixin;

import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
abstract class HandMixin {
    // Name-only target: renderItemInHand's parameters differ per version (float, boolean, Matrix4f up to 1.21.11;
    // CameraRenderState, float, Matrix4fc in 26.1-26.2; CameraRenderState, PlayerRenderState, GpuTextureView in 26.3,
    // where it drives FirstPersonHandsAndItemsRenderer). Cancelling at HEAD skips the hand and held items on all.
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHand(CallbackInfo ci) {
        if (io.github.m4ssivee.lyrica.client.Guard.test("clip.hide", () -> ClipMode.hides(2), false)) {
            ci.cancel();
        }
    }
}

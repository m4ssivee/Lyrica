package io.github.m4ssivee.lyrica.client.mixin;

import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
abstract class HandMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void lyrica$hideHand(float partialTick, boolean sleeping, Matrix4f projection, CallbackInfo ci) {
        if (io.github.m4ssivee.lyrica.client.Guard.test("clip.hide", () -> ClipMode.hides(2), false)) {
            ci.cancel();
        }
    }
}

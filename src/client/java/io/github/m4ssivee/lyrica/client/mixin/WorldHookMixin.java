package io.github.m4ssivee.lyrica.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.spongepowered.asm.mixin.Mixin;
//? if =1.21.9 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import io.github.m4ssivee.lyrica.client.compat.FabricCompat;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

/**
 * World render hook for 1.21.9, whose Fabric API has no world render event: runs Lyrica's world pass right after the
 * entities were submitted, which is where {@code WorldRenderEvents.AFTER_ENTITIES} fires on 1.21.10+. On every other
 * version the Fabric event is used and this mixin is not applied (see LyricaMixinPlugin).
 */
@Environment(EnvType.CLIENT)
//? if =1.21.9 {
/*@Mixin(LevelRenderer.class)
abstract class WorldHookMixin {
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void lyrica$afterEntities(PoseStack pose, LevelRenderState state, SubmitNodeCollector collector, CallbackInfo ci) {
        FabricCompat.fireWorld(pose, collector, state.cameraRenderState);
    }
}
*///?} else {
@Mixin(Minecraft.class)
abstract class WorldHookMixin {
}
//?}

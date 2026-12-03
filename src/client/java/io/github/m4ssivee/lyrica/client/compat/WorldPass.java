package io.github.m4ssivee.lyrica.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;

/**
 * What the scenes need from one world render pass, independent of the Fabric event that delivered it
 * ({@code WorldRenderEvents.AFTER_ENTITIES} up to 1.21.11, {@code LevelRenderEvents.COLLECT_SUBMITS} from 26.1).
 */
@Environment(EnvType.CLIENT)
public record WorldPass(PoseStack matrices, SubmitNodeCollector commandQueue, CameraRenderState camera) {
}

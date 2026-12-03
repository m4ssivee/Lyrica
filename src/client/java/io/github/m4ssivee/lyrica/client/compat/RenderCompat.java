package io.github.m4ssivee.lyrica.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Quaternionfc;

/** World-render helpers whose game API changed between versions. */
@Environment(EnvType.CLIENT)
public final class RenderCompat {
    private RenderCompat() {
    }

    /** The game's line render type (moved to {@code rendertype.RenderTypes} in 1.21.11). */
    //? if >=1.21.11 {
    public static net.minecraft.client.renderer.rendertype.RenderType lines() {
        return net.minecraft.client.renderer.rendertype.RenderTypes.lines();
    }
    //?} else {
    /*public static net.minecraft.client.renderer.RenderType lines() {
        return net.minecraft.client.renderer.RenderType.lines();
    }
    *///?}

    /** Line width of a line vertex (a vertex attribute from 1.21.11; older lines keep the render type's width). */
    public static void lineWidth(VertexConsumer vertex, float width) {
        //? if >=1.21.11 {
        vertex.setLineWidth(width);
        //?}
    }

    /** Rotates the pose (26.3 removed {@code PoseStack.mulPose(Quaternionf)} in favour of {@code rotate}). */
    public static void rotate(PoseStack pose, Quaternionfc q) {
        //? if >=26.3 {
        /*pose.rotate(q);
        *///?} else {
        pose.mulPose(q);
        //?}
    }
}

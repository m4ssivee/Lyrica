package io.github.m4ssivee.lyrica.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;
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

    /** A text style using one of Lyrica's fonts ({@code FontDescription} from 1.21.9, a plain id before). */
    public static net.minecraft.network.chat.Style fontStyle(Identifier font) {
        //? if >=1.21.9 {
        return net.minecraft.network.chat.Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(font));
        //?} else {
        /*return net.minecraft.network.chat.Style.EMPTY.withFont(font);
        *///?}
    }

    /** Rotates the pose (26.3 removed {@code PoseStack.mulPose(Quaternionf)} in favour of {@code rotate}). */
    public static void rotate(PoseStack pose, Quaternionfc q) {
        //? if >=26.3 {
        /*pose.rotate(q);
        *///?} else if >=1.21.5 {
        pose.mulPose(q);
        //?} else {
        /*pose.mulPose(new org.joml.Quaternionf(q));
        *///?}
    }
}

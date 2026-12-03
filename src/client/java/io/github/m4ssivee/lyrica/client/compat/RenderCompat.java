package io.github.m4ssivee.lyrica.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Quaternionfc;

/** World-render helpers whose game API changed between versions. */
@Environment(EnvType.CLIENT)
public final class RenderCompat {
    private RenderCompat() {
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

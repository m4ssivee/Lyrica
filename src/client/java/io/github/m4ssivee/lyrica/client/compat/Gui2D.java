package io.github.m4ssivee.lyrica.client.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2f;
//? if >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
*///?} else if >=1.21.6 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
*///?}

/**
 * 2D GUI drawing that changed in 1.21.6: from then on {@code GuiGraphics.pose()} is a 2D {@code Matrix3x2fStack}, the GUI
 * is collected into strata and textures are drawn with a pipeline. Before (1.21.5) the pose is a {@code PoseStack},
 * drawing is immediate (a new stratum = flush what was drawn) and blit takes a render type factory.
 */
@Environment(EnvType.CLIENT)
public final class Gui2D {
    /** First argument of {@code GuiGraphics.blit} for plain translucent textured quads. */
    //? if >=1.21.6 {
    public static final RenderPipeline TEXTURED = RenderPipelines.GUI_TEXTURED;
    //?} else {
    /*public static final Function<Identifier, RenderType> TEXTURED = RenderType::guiTextured;
    *///?}

    private Gui2D() {
    }

    public static void push(GuiGraphics g) {
        //? if >=1.21.6 {
        g.pose().pushMatrix();
        //?} else {
        /*g.pose().pushPose();
        *///?}
    }

    public static void pop(GuiGraphics g) {
        //? if >=1.21.6 {
        g.pose().popMatrix();
        //?} else {
        /*g.pose().popPose();
        *///?}
    }

    public static void translate(GuiGraphics g, float x, float y) {
        //? if >=1.21.6 {
        g.pose().translate(x, y);
        //?} else {
        /*g.pose().translate(x, y, 0.0F);
        *///?}
    }

    public static void scale(GuiGraphics g, float x, float y) {
        //? if >=1.21.6 {
        g.pose().scale(x, y);
        //?} else {
        /*g.pose().scale(x, y, 1.0F);
        *///?}
    }

    /** Rotates by {@code radians} in the screen plane (same direction on every version). */
    public static void rotate(GuiGraphics g, float radians) {
        //? if >=1.21.6 {
        g.pose().rotate(radians);
        //?} else {
        /*g.pose().last().pose().rotateZ(radians);
        *///?}
    }

    /** The current 2D transform (a copy before 1.21.6, taken from the PoseStack's 4x4 matrix). */
    public static Matrix3x2f matrix(GuiGraphics g) {
        //? if >=1.21.6 {
        return g.pose();
        //?} else {
        /*Matrix4f m = g.pose().last().pose();
        return new Matrix3x2f(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
        *///?}
    }

    /** Draws what follows above everything drawn so far in this frame (1.21.6+ strata; a flush before). */
    public static void nextStratum(GuiGraphics g) {
        //? if >=1.21.6 {
        g.nextStratum();
        //?} else {
        /*g.flush();
        *///?}
    }

    /** Blurs what was drawn before (the world) behind what follows. */
    public static void blurBehind(GuiGraphics g) {
        //? if >=1.21.6 {
        g.blurBeforeThisStratum();
        //?} else {
        /*g.flush();
        Minecraft.getInstance().gameRenderer.processBlurEffect();
        *///?}
    }

    /**
     * Whether text in this colour shows at all. Up to 1.21.5 the font draws colours with an alpha below 4 fully
     * opaque (it took them for RGB without alpha), so such nearly invisible text is skipped there.
     */
    public static boolean textVisible(int argb) {
        //? if >=1.21.6 {
        return argb >>> 24 != 0;
        //?} else {
        /*return argb >>> 24 >= 4;
        *///?}
    }

    /**
     * Clips what follows to the rectangle, given in the current (transformed) GUI coordinates. From 1.21.4 the game
     * applies the pose to the scissor rectangle itself; before, it is transformed here the same way.
     */
    public static void scissor(GuiGraphics g, int x1, int y1, int x2, int y2) {
        //? if >=1.21.4 {
        g.enableScissor(x1, y1, x2, y2);
        //?} else {
        /*Matrix4f m = g.pose().last().pose();
        org.joml.Vector3f a = m.transformPosition(x1, y1, 0.0F, new org.joml.Vector3f());
        org.joml.Vector3f b = m.transformPosition(x2, y2, 0.0F, new org.joml.Vector3f());
        g.enableScissor((int)Math.floor(Math.min(a.x, b.x)), (int)Math.floor(Math.min(a.y, b.y)),
            (int)Math.floor(Math.max(a.x, b.x)), (int)Math.floor(Math.max(a.y, b.y)));
        *///?}
    }

    /** The GUI scale factor (an int from 1.21.6, a double before). */
    public static int guiScale() {
        //? if >=1.21.6 {
        return Minecraft.getInstance().getWindow().getGuiScale();
        //?} else {
        /*return (int)Math.round(Minecraft.getInstance().getWindow().getGuiScale());
        *///?}
    }
}

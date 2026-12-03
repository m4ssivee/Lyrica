package io.github.m4ssivee.lyrica.client.compat.world;

//? if <1.21.9 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FormattedCharSequence;

/^*
 * Before 1.21.9 the game draws the world immediately into a {@link MultiBufferSource}; there is no submit-node
 * collector. This stands in for the game's {@code SubmitNodeCollector} with the same method names, drawing each
 * call straight into the world render event's buffers, so the scenes need no version code. Order layers cannot be
 * kept: everything is drawn in call order (the buffers sort by render type).
 ^/
@Environment(EnvType.CLIENT)
public final class SubmitNodeCollector implements OrderedSubmitNodeCollector {
    private final MultiBufferSource buffers;

    public SubmitNodeCollector(MultiBufferSource buffers) {
        this.buffers = buffers;
    }

    /^* Same shape as the game's {@code SubmitNodeCollector.CustomGeometryRenderer}. ^/
    @FunctionalInterface
    public interface CustomGeometryRenderer {
        void render(PoseStack.Pose pose, VertexConsumer out);
    }

    public OrderedSubmitNodeCollector order(int order) {
        return this;
    }

    @Override
    public void submitText(
        PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int light, int color, int background, int outline
    ) {
        // Up to 1.21.5 the font draws an alpha below 4 fully opaque; such text is invisible anyway.
        if (color >>> 24 >= 4) {
            Minecraft.getInstance().font.drawInBatch(text, x, y, color, shadow, pose.last().pose(), this.buffers, mode, background, light);
        }
    }

    @Override
    public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer renderer) {
        renderer.render(pose.last(), this.buffers.getBuffer(type));
    }
}
*///?}

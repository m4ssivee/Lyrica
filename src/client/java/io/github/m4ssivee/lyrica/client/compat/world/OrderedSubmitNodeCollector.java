package io.github.m4ssivee.lyrica.client.compat.world;

//? if <1.21.9 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FormattedCharSequence;

/^*
 * Before 1.21.9 (no submit nodes): the part of the game's {@code OrderedSubmitNodeCollector} that Lyrica uses.
 * Stonecutter points the scenes' imports here on those versions; see {@link SubmitNodeCollector}.
 ^/
@Environment(EnvType.CLIENT)
public interface OrderedSubmitNodeCollector {
    void submitText(
        PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int light, int color, int background, int outline
    );

    void submitCustomGeometry(PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer);
}
*///?}

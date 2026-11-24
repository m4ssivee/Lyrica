package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.fx.LineBox;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.settings.Look;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.gui.GuiGraphics;

@Environment(EnvType.CLIENT)
public interface SceneRenderer {
    default void world(WorldRenderContext ctx, PlaybackView v, Look look, long nowMs) {
    }

    default void reset() {
    }

    default void clearCaches() {
    }

    default void hud(GuiGraphics g, PlaybackView v, Look look, long nowMs) {
    }

    default LineBox.Set lines() {
        return null;
    }
}

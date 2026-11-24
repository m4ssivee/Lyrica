package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.fx.LineBox;
import io.github.m4ssivee.lyrica.client.surface.SurfaceScanner;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.surface.Canvas;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;

@Environment(EnvType.CLIENT)
final class RemixScene implements SceneRenderer {
    private final GraffitiScene graffiti;

    RemixScene(SurfaceScanner scanner) {
        this.graffiti = new GraffitiScene(scanner, true);
    }

    Canvas inUse() {
        return this.graffiti.inUse();
    }

    boolean floating() {
        return this.graffiti.floating();
    }

    @Override
    public void world(WorldRenderContext ctx, PlaybackView v, Look look, long nowMs) {
        this.graffiti.world(ctx, v, look, nowMs);
    }

    @Override
    public void reset() {
        this.graffiti.reset();
    }

    @Override
    public void clearCaches() {
        this.graffiti.clearCaches();
    }

    @Override
    public LineBox.Set lines() {
        return this.graffiti.lines();
    }
}

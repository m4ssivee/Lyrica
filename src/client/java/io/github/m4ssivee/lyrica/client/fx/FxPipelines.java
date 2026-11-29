package io.github.m4ssivee.lyrica.client.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
final class FxPipelines {
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    private static final RenderPipeline SEE_THROUGH;
    private static final RenderPipeline ON_WALL;
    private static final RenderPipeline ON_WALL_ADD;
    private static final Map<Identifier, RenderType> WALL_ADD = new HashMap<>();
    private static final Map<Identifier, RenderType> SEE = new HashMap<>();
    private static final Map<Identifier, RenderType> WALL = new HashMap<>();
    private static volatile boolean broken;

    private FxPipelines() {
    }

    private static boolean irisLoaded() {
        try {
            FabricLoader f = FabricLoader.getInstance();
            return f.isModLoaded("iris") || f.isModLoaded("oculus");
        } catch (Throwable t) {
            return false;
        }
    }

    /** Glow textures are added to the wall's light (alpha-weighted additive), not blended over it. */
    private static boolean additive(Identifier texture, boolean onWall) {
        return onWall && ON_WALL_ADD != null && texture.getPath().startsWith("textures/fx/glow");
    }

    private static Builder base(String name) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("lyrica", "pipeline/" + name))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withSampler("Sampler0")
            .withBlend(BlendFunction.TRANSLUCENT)
            .withCull(false)
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS);
    }

    static void init() {
    }

    static boolean vanilla() {
        return broken;
    }

    static void fail(Throwable t) {
        if (!broken) {
            broken = true;
            LOGGER.warn("Lyrica effects: own render pipelines failed, using the game's text render types", t);
        }
    }

    static RenderType of(Identifier texture, boolean onWall) {
        if (broken) {
            return onWall ? RenderTypes.textPolygonOffset(texture) : RenderTypes.textSeeThrough(texture);
        }

        boolean add = additive(texture, onWall);
        Map<Identifier, RenderType> m = add ? WALL_ADD : (onWall ? WALL : SEE);
        RenderType t = m.get(texture);
        if (t == null) {
            try {
                t = RenderType.create(
                    "lyrica_fx_" + (add ? "add_" : (onWall ? "wall_" : "see_")) + texture.getPath(),
                    RenderSetup.builder(add ? ON_WALL_ADD : (onWall ? ON_WALL : SEE_THROUGH)).withTexture("Sampler0", texture).createRenderSetup()
                );
            } catch (Throwable e) {
                fail(e);
                return of(texture, onWall);
            }

            m.put(texture, t);
        }

        return t;
    }

    static {
        RenderPipeline see = null;
        RenderPipeline wall = null;
        RenderPipeline wallAdd = null;
        if (irisLoaded()) {
            broken = true;
            LOGGER.info("Lyrica effects: a shader mod (Iris) is loaded, using the game's text render types");
        } else {
            try {
                see = RenderPipelines.register(base("fx_see_through").withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).build());
                wall = RenderPipelines.register(base("fx_on_wall").withDepthBias(-1.0F, -10.0F).build());
                wallAdd = RenderPipelines.register(
                    base("fx_on_wall_add").withBlend(BlendFunction.LIGHTNING).withDepthBias(-1.0F, -10.0F).build()
                );
            } catch (Throwable t) {
                fail(t);
            }
        }

        SEE_THROUGH = see;
        ON_WALL = wall;
        ON_WALL_ADD = wallAdd;
    }
}

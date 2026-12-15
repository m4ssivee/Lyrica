package io.github.m4ssivee.lyrica.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.util.HashMap;
import java.util.Map;
//? if >=26.4 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import java.util.Optional;
*///?} else if >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder;
import java.util.Optional;
*///?} else if >=26.2 {
/*import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.platform.CompareOp;
import java.util.Optional;
*///?} else if >=26.1 {
/*import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Optional;
*///?} else if >=1.21.5 {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
//?} else {
/*import com.mojang.blaze3d.vertex.VertexFormat.Mode;
*///?}
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
//? if >=26.4 {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?} else if >=1.21.5 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
*///?}
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
final class FxPipelines {
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    //? if >=1.21.5 {
    private static final RenderPipeline SEE_THROUGH;
    private static final RenderPipeline ON_WALL;
    private static final RenderPipeline ON_WALL_ADD;
    //?}
    /** Whether the additive wall effect can be drawn (its pipeline was registered). */
    private static final boolean ADD_READY;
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
        return onWall && ADD_READY && texture.getPath().startsWith("textures/fx/glow");
    }

    // The pipelines: translucent textured quads (position_tex_color), no culling, no depth writes.
    // SEE_THROUGH ignores depth, ON_WALL keeps the depth test with a polygon offset, ON_WALL_ADD also adds light.
    //? if >=26.4 {
    /*// 26.4 has no GUI_TEXTURED_SNIPPET (GUI pipelines are built from variants): the same state as the game's textured GUI
    // pipeline, spelled out - position_tex_color with projection, transforms and Sampler0, translucent quads.
    private static Builder base(String name) {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withLocation(Identifier.fromNamespaceAndPath("lyrica", "pipeline/" + name))
            .withCull(false);
    }
    *///?} else if >=26.2 {
    /*// 26.2-26.3 (renderpearl from 26.3): GUI_TEXTURED_SNIPPET is exactly position_tex_color + projection/transforms +
    // Sampler0, translucent, quads.
    private static Builder base(String name) {
        return RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("lyrica", "pipeline/" + name))
            .withCull(false);
    }
    *///?}

    //? if >=26.2 {
    /*// Only the depth state differs. 26.2 switched to reversed Z: the wall test is GREATER_THAN_OR_EQUAL and the bias is
    // positive, exactly as the game's own text_polygon_offset.

    private static RenderPipeline seeThrough() {
        return base("fx_see_through").withDepthStencilState(Optional.empty()).build();
    }

    private static RenderPipeline onWall(boolean add) {
        Builder b = base(add ? "fx_on_wall_add" : "fx_on_wall")
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false, 1.0F, 10.0F));
        return (add ? b.withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)) : b).build();
    }
    *///?} else if >=26.1 {
    /*private static Builder base(String name) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("lyrica", "pipeline/" + name))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS);
    }

    private static RenderPipeline seeThrough() {
        return base("fx_see_through").withDepthStencilState(Optional.empty()).build();
    }

    private static RenderPipeline onWall(boolean add) {
        Builder b = base(add ? "fx_on_wall_add" : "fx_on_wall")
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false, -1.0F, -10.0F));
        return (add ? b.withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)) : b).build();
    }
    *///?} else if >=1.21.5 {
    private static Builder base(String name) {
        // 1.21.5 declares the matrices and the colour modulator in one snippet (as its own GUI_TEXTURED_SNIPPET does).
        //? if >=1.21.6 {
        return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
        //?} else {
        /*return RenderPipeline.builder(RenderPipelines.MATRICES_COLOR_SNIPPET)
        *///?}
            .withLocation(Identifier.fromNamespaceAndPath("lyrica", "pipeline/" + name))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withSampler("Sampler0")
            .withBlend(BlendFunction.TRANSLUCENT)
            .withCull(false)
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS);
    }

    private static RenderPipeline seeThrough() {
        return base("fx_see_through").withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).build();
    }

    private static RenderPipeline onWall(boolean add) {
        Builder b = base(add ? "fx_on_wall_add" : "fx_on_wall");
        return (add ? b.withBlend(BlendFunction.LIGHTNING) : b).withDepthBias(-1.0F, -10.0F).build();
    }
    //?}

    //? if <1.21.5 {
    /*// Before 1.21.5 there are no render pipelines: the same states as a RenderType composite state, with the game's
    // own position_tex_color shader (a CoreShaders program from 1.21.2, a ShaderInstance supplier before). The wall
    // layering is the game's polygon offset (-1, -10), the same bias as the pipelines above.
    private static RenderType create(String name, Identifier texture, boolean onWall, boolean add) {
        RenderType.CompositeState.CompositeStateBuilder b = RenderType.CompositeState.builder()
            .setShaderState(shader())
            .setTextureState(texture(texture))
            .setTransparencyState(add ? RenderStateShard.LIGHTNING_TRANSPARENCY : RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setCullState(RenderStateShard.NO_CULL)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setDepthTestState(onWall ? RenderStateShard.LEQUAL_DEPTH_TEST : RenderStateShard.NO_DEPTH_TEST);
        if (onWall) {
            b.setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING);
        }

        return RenderType.create(name, DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS, 1536, false, true, b.createCompositeState(false));
    }
    *///?}
    //? if >=1.21.2 && <1.21.5 {
    /*private static RenderStateShard.ShaderStateShard shader() {
        return RenderStateShard.POSITION_TEXTURE_COLOR_SHADER;
    }

    private static RenderStateShard.TextureStateShard texture(Identifier texture) {
        return new RenderStateShard.TextureStateShard(texture, net.minecraft.util.TriState.DEFAULT, false);
    }
    *///?} else if <1.21.2 {
    /*private static RenderStateShard.ShaderStateShard shader() {
        return new RenderStateShard.ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader);
    }

    private static RenderStateShard.TextureStateShard texture(Identifier texture) {
        return new RenderStateShard.TextureStateShard(texture, false, false);
    }
    *///?}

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

    //? if >=26.3 {
    /*/^*
     * Submits an effect quad. With improved transparency (order-independent transparency, 26.3+) every blended custom
     * geometry goes to the OIT passes, which need OIT variants of the pipeline and would throw for these plain ones (and
     * for the vanilla text fallback types). There the quads go into the phases that are still drawn without OIT: the
     * solid phase for depth-tested quads on walls (after the opaque terrain they lie on) and the always-on-top phase
     * for see-through ones. Without improved transparency this is the normal submitCustomGeometry, as on 26.1-26.2.
     ^/
    static void submit(net.minecraft.client.renderer.OrderedSubmitNodeCollector out, com.mojang.blaze3d.vertex.PoseStack pose,
        Identifier texture, boolean onWall, net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer geometry) {
        RenderType type = of(texture, onWall);
        if (out instanceof net.minecraft.client.renderer.SubmitNodeCollection c && c.translucentCustomGeometry == c.oitTranslucent) {
            (onWall ? c.solid : c.alwaysOnTopGizmos)
                .submit(new net.minecraft.client.renderer.feature.CustomFeatureRenderer.Submit(pose.last().copy(), type, geometry));
        } else {
            out.submitCustomGeometry(pose, type, geometry);
        }
    }
    *///?}

    static RenderType of(Identifier texture, boolean onWall) {
        if (broken) {
            //? if >=1.21.11 {
            return onWall ? RenderTypes.textPolygonOffset(texture) : RenderTypes.textSeeThrough(texture);
            //?} else {
            /*return onWall ? RenderType.textPolygonOffset(texture) : RenderType.textSeeThrough(texture);
            *///?}
        }

        boolean add = additive(texture, onWall);
        Map<Identifier, RenderType> m = add ? WALL_ADD : (onWall ? WALL : SEE);
        RenderType t = m.get(texture);
        if (t == null) {
            try {
                String name = "lyrica_fx_" + (add ? "add_" : (onWall ? "wall_" : "see_")) + texture.getPath();
                //? if >=1.21.5 {
                RenderPipeline pipeline = add ? ON_WALL_ADD : (onWall ? ON_WALL : SEE_THROUGH);
                //?}
                //? if >=26.4 {
                /*// Plain (non-OIT) pipelines; submit() keeps them out of the improved-transparency passes.
                t = RenderType.create(name, RenderSetup.nonOitBuilder(pipeline).withTexture("Sampler0", texture).createRenderSetup());
                *///?} else if >=1.21.11 {
                t = RenderType.create(name, RenderSetup.builder(pipeline).withTexture("Sampler0", texture).createRenderSetup());
                //?} else if >=1.21.6 {
                /*t = RenderType.create(name, 1536, pipeline,
                    RenderType.CompositeState.builder().setTextureState(new RenderStateShard.TextureStateShard(texture, false)).createCompositeState(false));
                *///?} else if >=1.21.5 {
                /*t = RenderType.create(name, 1536, pipeline, RenderType.CompositeState.builder()
                    .setTextureState(new RenderStateShard.TextureStateShard(texture, net.minecraft.util.TriState.DEFAULT, false)).createCompositeState(false));
                *///?} else {
                /*t = create(name, texture, onWall, add);
                *///?}
            } catch (Throwable e) {
                fail(e);
                return of(texture, onWall);
            }

            m.put(texture, t);
        }

        return t;
    }

    static {
        //? if >=1.21.5 {
        RenderPipeline see = null;
        RenderPipeline wall = null;
        RenderPipeline wallAdd = null;
        //?}
        if (irisLoaded()) {
            broken = true;
            LOGGER.info("Lyrica effects: a shader mod (Iris) is loaded, using the game's text render types");
        } else {
            //? if >=26.4 {
            /*// 26.4 compiles pipelines on first use (there is no registry to add them to).
            try {
                see = seeThrough();
                wall = onWall(false);
                wallAdd = onWall(true);
            } catch (Throwable t) {
                fail(t);
            }
            *///?} else if >=1.21.5 {
            try {
                see = RenderPipelines.register(seeThrough());
                wall = RenderPipelines.register(onWall(false));
                wallAdd = RenderPipelines.register(onWall(true));
            } catch (Throwable t) {
                fail(t);
            }
            //?}
        }

        //? if >=1.21.5 {
        SEE_THROUGH = see;
        ON_WALL = wall;
        ON_WALL_ADD = wallAdd;
        ADD_READY = wallAdd != null;
        //?} else {
        /*// Render types are made on first use (see create); a failure there switches to the game's text types.
        ADD_READY = true;
        *///?}
    }
}

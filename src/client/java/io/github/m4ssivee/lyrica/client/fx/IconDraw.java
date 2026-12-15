package io.github.m4ssivee.lyrica.client.fx;

import io.github.m4ssivee.lyrica.client.compat.Gui2D;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import io.github.m4ssivee.lyrica.core.fx.FxTheme;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
final class IconDraw {
    private static final int ORDER = -1;
    private static final int TEX = 256;
    private static final int[] SIZES = new int[]{32, 64, 128, 256};
    private static final Identifier[][] ICONS = new Identifier[FxTheme.values().length][];
    private static final Identifier[] SPARK = sizes("spark");
    private static final Identifier[] GLOW = sizes("glow");
    static final Identifier EDGE = tex("edge");
    static final Identifier CORNER = tex("corner");
    private static final int POOL = 48;
    private final IconDraw.Quad[] pool = new IconDraw.Quad[48];
    private int used;
    private final PoseStack pose = new PoseStack();
    private OrderedSubmitNodeCollector out;

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath("lyrica", "textures/fx/" + name + ".png");
    }

    private static Identifier[] sizes(String name) {
        Identifier[] out = new Identifier[SIZES.length];

        for (int i = 0; i < SIZES.length; i++) {
            out[i] = tex(SIZES[i] == 256 ? name : name + "_" + SIZES[i]);
        }

        return out;
    }

    private static Identifier pick(Identifier[] set, float px) {
        for (int i = 0; i < SIZES.length; i++) {
            if (SIZES[i] >= px) {
                return set[i];
            }
        }

        return set[set.length - 1];
    }

    static Identifier icon(FxTheme t, float px) {
        return pick(ICONS[t.ordinal()], px);
    }

    static Identifier spark(float px) {
        return pick(SPARK, px);
    }

    static Identifier glow(float px) {
        return pick(GLOW, px);
    }

    IconDraw() {
        FxPipelines.init();

        for (int i = 0; i < 48; i++) {
            this.pool[i] = new IconDraw.Quad();
        }
    }

    void begin(SubmitNodeCollector collector) {
        this.out = collector.order(-1);
        this.used = 0;
    }

    void world(Matrix4f plane, boolean depthTested, Identifier texture, float cx, float cy, float w, float h, float tiltDeg, int argb) {
        if (this.out != null && this.used < 48 && argb >>> 24 >= 2) {
            IconDraw.Quad q = this.pool[this.used++];
            q.cx = cx;
            q.cy = cy;
            q.hw = w / 2.0F;
            q.hh = h / 2.0F;
            double a = Math.toRadians(tiltDeg);
            q.cos = (float)Math.cos(a);
            q.sin = (float)Math.sin(a);
            q.argb = argb;
            q.vanilla = FxPipelines.vanilla();
            this.pose.last().pose().set(plane);

            try {
                //? if >=26.3 {
                /*FxPipelines.submit(this.out, this.pose, texture, depthTested, q);
                *///?} else {
                this.out.submitCustomGeometry(this.pose, FxPipelines.of(texture, depthTested), q);
                //?}
            } catch (RuntimeException e) {
                FxPipelines.fail(e);
            }
        }
    }

    static void hud(GuiGraphics g, Identifier texture, float cx, float cy, float w, float h, float tiltDeg, int argb) {
        if (argb >>> 24 >= 2 && !(w <= 0.0F) && !(h <= 0.0F)) {
            Gui2D.push(g);
            Gui2D.translate(g, cx, cy);
            if (tiltDeg != 0.0F) {
                Gui2D.rotate(g, (float)Math.toRadians(-tiltDeg));
            }

            Gui2D.scale(g, w / 256.0F, h / 256.0F);
            Gui2D.blit(g, texture, -128, -128, 0.0F, 0.0F, 256, 256, 256, 256, argb);
            Gui2D.pop(g);
        }
    }

    static int lighten(int rgb, float k) {
        int r = rgb >> 16 & 0xFF;
        int gr = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        r += Math.round((255 - r) * k);
        gr += Math.round((255 - gr) * k);
        b += Math.round((255 - b) * k);
        return r << 16 | gr << 8 | b;
    }

    static int argb(int rgb, float alpha) {
        int a = Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        return a << 24 | rgb & 16777215;
    }

    static {
        for (FxTheme t : FxTheme.values()) {
            ICONS[t.ordinal()] = sizes(t.name().toLowerCase(Locale.ROOT));
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Quad implements CustomGeometryRenderer {
        float cx;
        float cy;
        float hw;
        float hh;
        float cos;
        float sin;
        int argb;
        boolean vanilla;

        @Override
        public void render(Pose last, VertexConsumer out) {
            try {
                this.corner(last, out, -this.hw, -this.hh, 0.0F, 0.0F);
                this.corner(last, out, -this.hw, this.hh, 0.0F, 1.0F);
                this.corner(last, out, this.hw, this.hh, 1.0F, 1.0F);
                this.corner(last, out, this.hw, -this.hh, 1.0F, 0.0F);
            } catch (RuntimeException e) {
                FxPipelines.fail(e);
            }
        }

        private void corner(Pose last, VertexConsumer out, float dx, float dy, float u, float v) {
            float x = this.cx + dx * this.cos + dy * this.sin;
            float y = this.cy - dx * this.sin + dy * this.cos;
            VertexConsumer c = out.addVertex(last, x, y, 0.0F).setUv(u, v).setColor(this.argb);
            if (this.vanilla) {
                c.setLight(15728880);
            }
        }
    }
}

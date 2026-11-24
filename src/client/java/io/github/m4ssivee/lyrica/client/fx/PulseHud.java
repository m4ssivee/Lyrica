package io.github.m4ssivee.lyrica.client.fx;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;

@Environment(EnvType.CLIENT)
final class PulseHud {
    private static final float DEPTH = 0.12F;
    private static final int TW = 64;
    private static final int TH = 16;
    private static final int CORNER = 64;
    private static final float QUARTER = (float) (Math.PI / 2);

    private PulseHud() {
    }

    static void draw(GuiGraphics g, int rgb, float alpha) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        float d = 0.12F * Math.min(w, h);
        int argb = IconDraw.argb(rgb, alpha);
        corner(g, 0.0F, 0.0F, 0.0F, d, argb);
        corner(g, w, 0.0F, (float) (Math.PI / 2), d, argb);
        corner(g, w, h, (float) Math.PI, d, argb);
        corner(g, 0.0F, h, (float) (-Math.PI / 2), d, argb);
        band(g, 0.0F, d, 0.0F, d, h - 2.0F * d, argb);
        band(g, w, h - d, (float) Math.PI, d, h - 2.0F * d, argb);
        band(g, w - d, 0.0F, (float) (Math.PI / 2), d, w - 2.0F * d, argb);
        band(g, d, h, (float) (-Math.PI / 2), d, w - 2.0F * d, argb);
    }

    private static void band(GuiGraphics g, float x, float y, float angle, float depth, float length, int argb) {
        if (!(length <= 0.0F)) {
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            if (angle != 0.0F) {
                g.pose().rotate(angle);
            }

            g.pose().scale(depth / 64.0F, length / 16.0F);
            g.blit(RenderPipelines.GUI_TEXTURED, IconDraw.EDGE, 0, 0, 0.0F, 0.0F, 64, 16, 64, 16, argb);
            g.pose().popMatrix();
        }
    }

    private static void corner(GuiGraphics g, float x, float y, float angle, float depth, int argb) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (angle != 0.0F) {
            g.pose().rotate(angle);
        }

        g.pose().scale(depth / 64.0F, depth / 64.0F);
        g.blit(RenderPipelines.GUI_TEXTURED, IconDraw.CORNER, 0, 0, 0.0F, 0.0F, 64, 64, 64, 64, argb);
        g.pose().popMatrix();
    }
}

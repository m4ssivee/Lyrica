package io.github.m4ssivee.lyrica.client.ui;

import com.mojang.blaze3d.platform.Window;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

@Environment(EnvType.CLIENT)
public final class Draw {
    private static final float SUB = 16.0F;
    private static final float LARGE_CORNER_PX = 24.0F;
    private static final Draw.Sheet PANEL = new Draw.Sheet(texture("panel"), 136, 136, 0, 0, 64, 136);
    private static final Draw.Sheet PILL = new Draw.Sheet(texture("pill"), 40, 40, 0, 0, 16, 40);
    private static final float[] RING_FRACTIONS = new float[]{0.03F, 0.045F, 0.06F, 0.08F, 0.1F, 0.125F, 0.16F, 0.2F, 0.25F, 0.33F, 0.5F};
    private static final Draw.Sheet[] RING_LARGE = ringRow(48, 0);
    private static final Draw.Sheet[] RING_SMALL = ringRow(16, 106);
    private static final Draw.Sheet[] RING_TINY = ringRow(6, 148);
    private static final float TINY_CORNER_PX = 9.0F;

    private Draw() {
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("lyrica", "textures/gui/" + name + ".png");
    }

    private static Draw.Sheet[] ringRow(int radius, int v) {
        int cell = 2 * radius + 8;
        Draw.Sheet[] row = new Draw.Sheet[RING_FRACTIONS.length];

        for (int i = 0; i < row.length; i++) {
            row[i] = new Draw.Sheet(texture("ring"), 1166, 170, i * (cell + 2), v, radius, cell);
        }

        return row;
    }

    public static void rounded(GuiGraphics g, Rect r, float radius, int argb) {
        if (!(r.w() <= 0.0F) && !(r.h() <= 0.0F) && argb >>> 24 != 0) {
            float rad = clampRadius(r, radius);
            if (rad < 0.5F) {
                fillRect(g, r, argb);
            } else {
                nine(g, rad * screenScale(g) > 24.0F ? PANEL : PILL, r, rad, argb, 7, 7);
            }
        }
    }

    public static void ring(GuiGraphics g, Rect r, float radius, float thickness, int argb) {
        if (!(r.w() <= 0.0F) && !(r.h() <= 0.0F) && !(thickness <= 0.0F) && argb >>> 24 != 0) {
            float rad = clampRadius(r, radius);
            if (rad < thickness) {
                float t = Math.min(thickness, Math.min(r.w(), r.h()) / 2.0F);
                fillRect(g, new Rect(r.x(), r.y(), r.w(), t), argb);
                fillRect(g, new Rect(r.x(), r.bottom() - t, r.w(), t), argb);
                fillRect(g, new Rect(r.x(), r.y() + t, t, r.h() - 2.0F * t), argb);
                fillRect(g, new Rect(r.right() - t, r.y() + t, t, r.h() - 2.0F * t), argb);
            } else {
                float wanted = (float)Math.log(thickness / rad);
                int best = 0;

                for (int i = 1; i < RING_FRACTIONS.length; i++) {
                    if (Math.abs(Math.log(RING_FRACTIONS[i]) - wanted) < Math.abs(Math.log(RING_FRACTIONS[best]) - wanted)) {
                        best = i;
                    }
                }

                float px = rad * screenScale(g);
                Draw.Sheet[] row = px > 24.0F ? RING_LARGE : (px > 9.0F ? RING_SMALL : RING_TINY);
                nine(g, row[best], r, rad, argb, 7, 7);
            }
        }
    }

    public static void gradient(GuiGraphics g, Rect r, float radius, int from, int to, boolean horizontal) {
        if (!(r.w() <= 0.0F) && !(r.h() <= 0.0F)) {
            float rad = clampRadius(r, radius);
            if (rad < 0.5F) {
                smoothGradient(g, r, from, to, horizontal);
            } else {
                Draw.Sheet sheet = rad * screenScale(g) > 24.0F ? PANEL : PILL;
                if (horizontal) {
                    nine(g, sheet, r, rad, from, 1, 7);
                    nine(g, sheet, r, rad, to, 4, 7);
                    smoothGradient(g, new Rect(r.x() + rad, r.y(), r.w() - 2.0F * rad, r.h()), from, to, true);
                } else {
                    nine(g, sheet, r, rad, from, 7, 1);
                    nine(g, sheet, r, rad, to, 7, 4);
                    smoothGradient(g, new Rect(r.x(), r.y() + rad, r.w(), r.h() - 2.0F * rad), from, to, false);
                }
            }
        }
    }

    public static void blurBehind(GuiGraphics g) {
        if (Minecraft.getInstance().options.getMenuBackgroundBlurriness() >= 1) {
            g.blurBeforeThisStratum();
        }
    }

    public static void text(GuiGraphics g, Fonts.Face face, String s, float x, float y, float size, int argb) {
        if (!s.isEmpty() && argb >>> 24 != 0) {
            Fonts.Shaped shaped = Fonts.shaped(face, tier(face, size), s);
            float k = unitScale(face, size);
            float cap = face.capHeight * emUnits(face) * k;
            float top = y + size / 2.0F + cap / 2.0F - 7.0F * k;
            Matrix3x2f m = g.pose();
            if (m.m01 == 0.0F && m.m10 == 0.0F) {
                int gui = Minecraft.getInstance().getWindow().getGuiScale();
                x = ((float)Math.round((m.m00 * x + m.m20) * gui) / gui - m.m20) / m.m00;
                top = ((float)Math.round((m.m11 * top + m.m21) * gui) / gui - m.m21) / m.m11;
            }

            g.pose().pushMatrix();
            g.pose().translate(x, top);
            g.pose().scale(k, k);
            //? if >=26.1 {
            /*g.text(Fonts.font(), shaped.text(), 0, 0, argb, false);
            *///?} else {
            g.drawString(Fonts.font(), shaped.text(), 0, 0, argb, false);
            //?}
            g.pose().popMatrix();
        }
    }

    public static float width(Fonts.Face face, String s, float size) {
        return s.isEmpty() ? 0.0F : Fonts.shaped(face, tier(face, size), s).width() * unitScale(face, size);
    }

    private static int tier(Fonts.Face face, float size) {
        return face.pixelFont() ? 0 : face.tier(size * designPixelScale());
    }

    private static float emUnits(Fonts.Face face) {
        return face.pixelFont() ? 10.0F : 16.0F;
    }

    private static float unitScale(Fonts.Face face, float size) {
        float k = size / emUnits(face);
        if (!face.pixelFont()) {
            return k;
        }

        float px = designPixelScale();
        return Math.max(1, Math.round(k * px)) / px;
    }

    private static float designPixelScale() {
        Window w = Minecraft.getInstance().getWindow();
        return Math.max(0.01F, Math.min(w.getWidth() / 1280.0F, w.getHeight() / 720.0F));
    }

    private static float screenScale(GuiGraphics g) {
        Matrix3x2f m = g.pose();
        return (float)Math.hypot(m.m00, m.m01) * Minecraft.getInstance().getWindow().getGuiScale();
    }

    private static float clampRadius(Rect r, float radius) {
        return Math.max(0.0F, Math.min(radius, Math.min(r.w(), r.h()) / 2.0F));
    }

    private static void fillRect(GuiGraphics g, Rect r, int argb) {
        fill(g, r.x(), r.y(), r.w(), r.h(), argb);
    }

    public static void fill(GuiGraphics g, float x, float y, float w, float h, int argb) {
        if (!(w <= 0.0F) && !(h <= 0.0F) && argb >>> 24 != 0) {
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(0.0625F, 0.0625F);
            g.fill(0, 0, Math.round(w * 16.0F), Math.round(h * 16.0F), argb);
            g.pose().popMatrix();
        }
    }

    private static void smoothGradient(GuiGraphics g, Rect r, int from, int to, boolean horizontal) {
        if (!(r.w() <= 0.0F) && !(r.h() <= 0.0F)) {
            g.pose().pushMatrix();
            if (horizontal) {
                g.pose().translate(r.x(), r.bottom());
                g.pose().rotate((float) (-Math.PI / 2));
                g.pose().scale(0.0625F, 0.0625F);
                g.fillGradient(0, 0, Math.round(r.h() * 16.0F), Math.round(r.w() * 16.0F), from, to);
            } else {
                g.pose().translate(r.x(), r.y());
                g.pose().scale(0.0625F, 0.0625F);
                g.fillGradient(0, 0, Math.round(r.w() * 16.0F), Math.round(r.h() * 16.0F), from, to);
            }

            g.pose().popMatrix();
        }
    }

    private static void nine(GuiGraphics g, Draw.Sheet s, Rect r, float rad, int argb, int cols, int rows) {
        int x1 = Math.round(rad * 16.0F);
        int x3 = Math.round(r.w() * 16.0F);
        int x2 = Math.max(x1, x3 - x1);
        int y1 = Math.round(rad * 16.0F);
        int y3 = Math.round(r.h() * 16.0F);
        int y2 = Math.max(y1, y3 - y1);
        int mid = s.cell() - 2 * s.radius();
        g.pose().pushMatrix();
        g.pose().translate(r.x(), r.y());
        g.pose().scale(0.0625F, 0.0625F);

        for (int row = 0; row < 3; row++) {
            int top = pick(row, 0, y1, y2);
            int bottom = pick(row, y1, y2, y3);
            if ((rows & 1 << row) != 0 && bottom > top) {
                for (int col = 0; col < 3; col++) {
                    int left = pick(col, 0, x1, x2);
                    int right = pick(col, x1, x2, x3);
                    if ((cols & 1 << col) != 0 && right > left) {
                        g.blit(
                            RenderPipelines.GUI_TEXTURED,
                            s.texture(),
                            left,
                            top,
                            s.u() + pick(col, 0, s.radius(), s.radius() + mid),
                            s.v() + pick(row, 0, s.radius(), s.radius() + mid),
                            right - left,
                            bottom - top,
                            col == 1 ? mid : s.radius(),
                            row == 1 ? mid : s.radius(),
                            s.texW(),
                            s.texH(),
                            argb
                        );
                    }
                }
            }
        }

        g.pose().popMatrix();
    }

    private static int pick(int i, int a, int b, int c) {
        return i == 0 ? a : (i == 1 ? b : c);
    }

    @Environment(EnvType.CLIENT)
    private record Sheet(Identifier texture, int texW, int texH, int u, int v, int radius, int cell) {
    }
}

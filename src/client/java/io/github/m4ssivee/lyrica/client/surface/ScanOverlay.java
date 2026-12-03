package io.github.m4ssivee.lyrica.client.surface;

import io.github.m4ssivee.lyrica.client.compat.RenderCompat;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.m4ssivee.lyrica.core.surface.Canvas;
import io.github.m4ssivee.lyrica.core.surface.CanvasGeom;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import io.github.m4ssivee.lyrica.client.compat.WorldPass;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
public final class ScanOverlay {
    private static final int OTHER = 1728053247;
    private static final double LIFT = 0.03;
    private static final float LABEL_SCALE = 0.03F;
    private static final float LINE_WIDTH = 2.5F;
    private static final int MAX_LABELS = 40;
    private static final long LABEL_REFRESH_MS = 250L;
    private static final int EXTRA_RANGE = 8;
    private float[] lines = new float[0];
    private final int[] labelIndex = new int[40];
    private final int[] labelWidth = new int[40];
    private final FormattedCharSequence[] labelText = new FormattedCharSequence[40];
    private int labelCount;
    private double lookX;
    private double lookY;
    private double lookZ;
    private List<Canvas> labelsFor;
    private long labelsAtMs;
    private int[] lineColors = new int[0];
    private final double[] p = new double[3];
    private final Quaternionf turn = new Quaternionf();

    public void draw(WorldPass ctx, SurfaceScanner scanner, Canvas inUse, Quaternionf toWorld, int range, long nowMs) {
        CameraRenderState cam = ctx.camera();
        List<Canvas> canvases = scanner.canvases();
        if (cam.pos != null && cam.orientation != null && !canvases.isEmpty()) {
            double ex = cam.pos.x;
            double ey = cam.pos.y;
            double ez = cam.pos.z;
            double far = (double)(range + 8) * (range + 8);
            Camera main = Mc.mainCamera();
            double yaw = Math.toRadians(main.yRot());
            double pitch = Math.toRadians(main.xRot());
            this.lookX = -Math.sin(yaw) * Math.cos(pitch);
            this.lookY = -Math.sin(pitch);
            this.lookZ = Math.cos(yaw) * Math.cos(pitch);
            if (this.lines.length < canvases.size() * 12) {
                this.lines = new float[canvases.size() * 12];
                this.lineColors = new int[canvases.size()];
            }

            int n = 0;

            for (Canvas c : canvases) {
                if (this.shown(c, ex, ey, ez, far)) {
                    int i = n++;
                    this.corner(c, c.u0(), c.v0(), ex, ey, ez, i * 12);
                    this.corner(c, c.u0() + c.w(), c.v0(), ex, ey, ez, i * 12 + 3);
                    this.corner(c, c.u0() + c.w(), c.v0() + c.h(), ex, ey, ez, i * 12 + 6);
                    this.corner(c, c.u0(), c.v0() + c.h(), ex, ey, ez, i * 12 + 9);
                    this.lineColors[i] = c.equals(inUse) ? -34235 : 1728053247;
                }
            }

            float[] pts = this.lines;
            int[] cols = this.lineColors;
            int count = n;
            PoseStack pose = ctx.matrices();
            pose.pushPose();
            RenderCompat.rotate(pose, toWorld);
            ctx.commandQueue().submitCustomGeometry(pose, RenderTypes.lines(), (last, out) -> {
                for (int i = 0; i < count; i++) {
                    for (int kx = 0; kx < 4; kx++) {
                        int a = i * 12 + kx * 3;
                        int b = i * 12 + (kx + 1) % 4 * 3;
                        float dx = pts[b] - pts[a];
                        float dy = pts[b + 1] - pts[a + 1];
                        float dz = pts[b + 2] - pts[a + 2];
                        float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
                        dx /= len;
                        dy /= len;
                        dz /= len;
                        out.addVertex(last, pts[a], pts[a + 1], pts[a + 2]).setColor(cols[i]).setNormal(last, dx, dy, dz).setLineWidth(2.5F);
                        out.addVertex(last, pts[b], pts[b + 1], pts[b + 2]).setColor(cols[i]).setNormal(last, dx, dy, dz).setLineWidth(2.5F);
                    }
                }
            });
            pose.popPose();
            if (canvases != this.labelsFor || nowMs - this.labelsAtMs >= 250L) {
                this.buildLabels(canvases, scanner.scores(), ex, ey, ez, far);
                this.labelsFor = canvases;
                this.labelsAtMs = nowMs;
            }

            for (int k = 0; k < this.labelCount; k++) {
                Canvas c = canvases.get(this.labelIndex[k]);
                if (this.shown(c, ex, ey, ez, far)) {
                    CanvasGeom.center(c, 0.3, this.p);
                    pose.pushPose();
                    pose.translate((float)(this.p[0] - ex), (float)(this.p[1] - ey), (float)(this.p[2] - ez));
                    RenderCompat.rotate(pose, this.turn.set(cam.orientation));
                    pose.scale(0.03F, -0.03F, 0.03F);
                    int color = c.equals(inUse) ? -34235 : -1;
                    ctx.commandQueue()
                        .submitText(
                            pose, -this.labelWidth[k] / 2.0F, -4.0F, this.labelText[k], false, DisplayMode.SEE_THROUGH, 15728880, color, Integer.MIN_VALUE, 0
                        );
                    pose.popPose();
                }
            }
        }
    }

    private void buildLabels(List<Canvas> canvases, int[] scores, double ex, double ey, double ez, double far) {
        int n = canvases.size();
        boolean[] ok = new boolean[n];

        for (int i = 0; i < n; i++) {
            ok[i] = this.shown(canvases.get(i), ex, ey, ez, far);
        }

        Font font = Minecraft.getInstance().font;

        for (this.labelCount = 0; this.labelCount < 40; this.labelCount++) {
            int pick = -1;

            for (int i = 0; i < n; i++) {
                if (ok[i] && (pick < 0 || score(scores, i) > score(scores, pick))) {
                    pick = i;
                }
            }

            if (pick < 0) {
                break;
            }

            ok[pick] = false;
            Canvas c = canvases.get(pick);
            FormattedCharSequence label = Component.translatable(
                    "lyrica.scan.label",
                    Component.translatable("lyrica.scan." + c.side().kind().name().toLowerCase(Locale.ROOT)),
                    c.w(),
                    c.h(),
                    score(scores, pick)
                )
                .getVisualOrderText();
            this.labelIndex[this.labelCount] = pick;
            this.labelText[this.labelCount] = label;
            this.labelWidth[this.labelCount] = font.width(label);
        }
    }

    private static int score(int[] scores, int i) {
        return i < scores.length ? scores[i] : 0;
    }

    private boolean shown(Canvas c, double ex, double ey, double ez, double far) {
        if (!this.facing(c, ex, ey, ez)) {
            return false;
        }

        double dx = this.p[0] - ex;
        double dy = this.p[1] - ey;
        double dz = this.p[2] - ez;
        return dx * this.lookX + dy * this.lookY + dz * this.lookZ > 0.0 && dx * dx + dy * dy + dz * dz <= far;
    }

    private boolean facing(Canvas c, double ex, double ey, double ez) {
        CanvasGeom.center(c, 0.0, this.p);
        return (ex - this.p[0]) * c.side().nx() + (ey - this.p[1]) * c.side().ny() + (ez - this.p[2]) * c.side().nz() > 0.0;
    }

    private void corner(Canvas c, double u, double v, double ex, double ey, double ez, int at) {
        CanvasGeom.point(c, u, v, 0.03, this.p, 0);
        this.lines[at] = (float)(this.p[0] - ex);
        this.lines[at + 1] = (float)(this.p[1] - ey);
        this.lines[at + 2] = (float)(this.p[2] - ez);
    }
}

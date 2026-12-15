package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.compat.RenderCompat;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.fx.LineBox;
import io.github.m4ssivee.lyrica.client.pvp.FightDraw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.core.motion.LineMotion;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.scene.LineEnd;
import io.github.m4ssivee.lyrica.core.scene.StageLines;
import io.github.m4ssivee.lyrica.core.scene.StageSpot;
import io.github.m4ssivee.lyrica.core.scene.WordReveal;
import io.github.m4ssivee.lyrica.core.settings.Look;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import io.github.m4ssivee.lyrica.client.compat.WorldPass;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
final class StageScene implements SceneRenderer, StageLines.Placer {
    private static final float EM_UNITS = 40.0F;
    private static final float REF_DISTANCE = 18.0F;
    private static final float MAX_WIDTH_BLOCKS = 22.0F;
    private static final int MAX_ROWS = 3;
    private static final float LINE_GAP = 0.35F;
    private static final float SNAP = 0.5F;
    private static final float FAR = 4.0F;
    private static final long LEAVE_MAX_MS = 10000L;
    private final StageLines lines = new StageLines();
    private final Shown.Maker shown = new Shown.Maker();
    private final WorldText sink = new WorldText();
    private final LyricText.Layout[] layouts = new LyricText.Layout[8];
    private final Quaternionf toWorld = new Quaternionf();
    private final Quaternionf facing = new Quaternionf();
    private final Quaternionf camInverse = new Quaternionf();
    private final Quaternionf turn = new Quaternionf();
    private final Matrix3f basis = new Matrix3f();
    private Object level;
    private final LineBox.Set boxes = new LineBox.Set();
    private LineBox box;
    private double eyeX;
    private double eyeY;
    private double eyeZ;
    private float yaw;
    private float pitch;
    private int height;
    private Look look;
    boolean revealWords;

    @Override
    public void reset() {
        this.lines.clear();
    }

    boolean empty() {
        return this.lines.lines().isEmpty();
    }

    @Override
    public void clearCaches() {
        for (StageLines.Line line : this.lines.lines()) {
            if (line.cache instanceof Shown st) {
                st.layout = null;
            }
        }

        Arrays.fill(this.layouts, null);
    }

    @Override
    public LineBox.Set lines() {
        return this.boxes;
    }

    @Override
    public StageSpot.Spot place() {
        return SkyProbe.get().place(this.eyeX, this.eyeY, this.eyeZ, this.yaw, this.pitch, this.look, this.height);
    }

    @Override
    public void world(WorldPass ctx, PlaybackView v, Look look, long nowMs) {
        this.boxes.clear();
        CameraRenderState cam = ctx.camera();
        if (cam.orientation != null && cam.pos != null) {
            Camera main = Mc.mainCamera();
            this.eyeX = cam.pos.x;
            this.eyeY = cam.pos.y;
            this.eyeZ = cam.pos.z;
            this.yaw = Mc.yaw(main);
            this.pitch = Mc.pitch(main);
            this.look = look;
            this.height = ClipMode.minHeight(look.distance, look.heightBlocks);
            Object nowLevel = Minecraft.getInstance().level;
            if (nowLevel != this.level) {
                this.lines.clear();
                this.level = nowLevel;
            }

            this.lines.source(v.lyrics());
            this.lines.leaveMs(10000L);
            this.lines.dropIfFar(this.eyeX, this.eyeY, this.eyeZ, 4.0F * Math.max(4, look.distance));
            boolean singing = v.lineIndex() >= 0 && v.words().length > 0 && !LineEnd.over(v);
            // stacking off: each line gets its own spot where the player looks now, older lines leave
            this.lines.update(
                v.lineIndex(),
                v.lineStartMs(),
                singing ? v.current() : "",
                nowMs,
                look.stackLines ? look.oldLinesKept : 0,
                this,
                look.stackLines ? 0.25F * look.distance : 0.0
            );
            List<StageLines.Line> alive = this.lines.lines();
            if (!alive.isEmpty()) {
                this.toWorld.set(cam.orientation).mul(main.rotation().conjugate(this.camInverse));
                Fonts.Face base = Fonts.of(look.font);
                float capBlocks = Math.max(1, look.distance) / 18.0F * Math.max(1, look.sizePercent) / 100.0F;
                float unitBlocks = capBlocks / (Math.max(0.1F, base.capHeight()) * 40.0F);
                float maxWidth = Math.min(22.0F * Math.max(1, look.distance) / 18.0F, ClipMode.widthBlocks(Math.max(1, look.distance))) / unitBlocks;
                Window window = Minecraft.getInstance().getWindow();
                double fov = Math.toRadians(Minecraft.getInstance().options.fov().get().intValue());
                float pxPerBlockAtOne = (float)(window.getHeight() / (2.0 * Math.tan(fov / 2.0)));
                int n = Math.min(alive.size(), this.layouts.length);
                long pos = v.positionMs();

                for (int i = 0; i < n; i++) {
                    StageLines.Line line = alive.get(i);
                    Shown st = this.shown.of(line, v, look);
                    st.prepare(look);
                    st.layout = LyricText.layout(st.layout, this.sink, line.text(), look, 40.0F, maxWidth, 3, 0, st.extras);
                    this.layouts[i] = st.layout;
                    st.pose(line, look, pos, v.lineStartMs(), st.layout);
                    st.motion.lineScale = st.motion.lineScale * this.lines.scaleKept(line, nowMs);
                }

                PoseStack pose = ctx.matrices();
                this.sink.collector(ctx.commandQueue());
                this.sink.pose = pose;
                float progress = this.lines.moveProgress(nowMs);
                float lift = 0.0F;
                float liftEnd = 0.0F;

                for (int i = 0; i < n; i++) {
                    StageLines.Line line = alive.get(i);
                    LyricText.Layout l = this.layouts[i];
                    if (i > 0 && line.spot() == alive.get(i - 1).spot()) {
                        // only lines stacked at the same spot push each other up
                        LyricText.Layout newer = this.layouts[i - 1];
                        float step = newer.height() - newer.size / 2.0F + 14.0F + l.size / 2.0F;
                        lift += i == 1 ? step * progress : step;
                        liftEnd += step;
                    }

                    if (!l.rows.isEmpty()) {
                        double[] fills = i == 0 && !line.dying() && line.text().equals(v.current()) ? v.fills() : null;
                        this.box = this.boxes.add();
                        if (this.box != null) {
                            this.box.startMs = line.startMs();
                            this.box.text = line.text();
                            this.box.current = fills != null;
                            this.box.stack = line.spot();
                            this.box.lift = liftEnd;
                            this.box.layout = l;
                            this.box.alpha = 0.0F;
                        }

                        Shown st = (Shown)line.cache;
                        if (!this.revealWords) {
                            st.motion.revealMs = null;
                        } else {
                            if (st.revealMs == null || st.revealMs.length != l.words.length) {
                                st.revealMs = new long[l.words.length];
                                Arrays.fill(st.revealMs, -1L);
                            }

                            WordReveal.update(st.revealMs, fills, nowMs);
                            st.motion.revealMs = st.revealMs;
                            st.motion.nowMs = nowMs;
                        }

                        float lineUnit = unitBlocks * line.spot().scale();
                        double ceiling = SkyProbe.get().ceilingOf(line.spot());
                        if (i > 0 && !Double.isNaN(ceiling)
                            && line.spot().y() + lift * lineUnit + (l.size / 2.0F + (l.rows.size() - 1) * l.rowStep()) * lineUnit > ceiling - 0.1) {
                            // an old line pushed up by newer ones never rises through the ceiling: it is not drawn
                            if (this.box != null) {
                                this.box.alpha = 0.0F;
                            }

                            continue;
                        }

                        this.draw(
                            pose, line.spot(), look, l, v, fills, this.lines.alphaKept(line, nowMs), lift * lineUnit, lineUnit, pxPerBlockAtOne, st.motion
                        );
                    }
                }

                Arrays.fill(this.layouts, null);

                for (int i = n - 1; i >= 0; i--) {
                    StageLines.Line line = alive.get(i);
                    if (line.dying() && ((Shown)line.cache).motion.exitT >= 1.0F) {
                        this.lines.finish(line);
                    }
                }
            }
        }
    }

    private void draw(
        PoseStack pose,
        StageSpot.Spot spot,
        Look look,
        LyricText.Layout l,
        PlaybackView v,
        double[] fills,
        float alpha,
        float liftBlocks,
        float unitBlocks,
        float pxPerBlockAtOne,
        MotionDraw.Motion motion
    ) {
        if (!(alpha <= 0.004F)) {
            float rx = (float)(spot.x() - this.eyeX);
            float ry = (float)(spot.y() + liftBlocks - this.eyeY);
            float rz = (float)(spot.z() - this.eyeZ);
            float nx = spot.nx();
            float nz = spot.nz();
            if (look.fixedInWorld) {
                if (StageSpot.behind(spot, this.eyeX, this.eyeZ)) {
                    nx = -nx;
                    nz = -nz;
                }
            } else {
                float flat = (float)Math.sqrt(rx * rx + rz * rz);
                if (flat > 0.001F) {
                    nx = -rx / flat;
                    nz = -rz / flat;
                }
            }

            this.basis.set(nz, 0.0F, -nx, 0.0F, 1.0F, 0.0F, nx, 0.0F, nz);
            this.facing.setFromNormalized(this.basis);
            float dist = Math.max(1.0F, (float)Math.sqrt(rx * rx + ry * ry + rz * rz));
            this.sink.pxPerUnit = unitBlocks * pxPerBlockAtOne / dist;
            pose.pushPose();
            pose.translate(rx, ry, rz);
            RenderCompat.rotate(pose, this.turn.set(this.toWorld).mul(this.facing));
            pose.scale(unitBlocks, -unitBlocks, unitBlocks);
            float top = -l.size / 2.0F - (l.rows.size() - 1) * l.rowStep();
            if (this.box != null) {
                this.box.plane.set(pose.last().pose());
                long p = motion == null ? Long.MIN_VALUE : motion.posMs;
                float left = Float.MAX_VALUE;
                float right = -Float.MAX_VALUE;

                for (int r = 0; r < l.rows.size(); r++) {
                    float x0 = MotionDraw.rowStart(l, r, 0.0F, p, Float.NaN);
                    left = Math.min(left, x0);
                    right = Math.max(right, x0 + MotionDraw.rowWidth(l, r, p));
                }

                this.box.x = left;
                this.box.y = top;
                this.box.w = right - left;
                this.box.wideW = l.widest();
                this.box.wideX = -this.box.wideW / 2.0F;
                this.box.posMs = p;
                this.box.h = l.height();
                this.box.cap = l.size * l.face.capHeight();
                this.box.pxPerUnit = this.sink.pxPerUnit;
                this.box.alpha = motion != null && !(motion.exitT <= 0.0F)
                    ? alpha * LineMotion.exitAlpha(motion.exit, motion.exitT, l.words == null ? 1 : l.words.length)
                    : alpha;
                this.box.layoutTop = top;
            }

            if (!FightDraw.clear || !FightDraw.hitsWorld(pose.last().pose(), -l.widest() / 2.0F, top, l.widest(), l.height())) {
                MotionDraw.line(this.sink, l, look, v.palette(), fills, alpha, 0.0F, top, motion);
            } else if (this.box != null) {
                this.box.alpha = 0.0F;
            }

            pose.popPose();
        }
    }
}

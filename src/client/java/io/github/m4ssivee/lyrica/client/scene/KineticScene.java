package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.compat.RenderCompat;
import io.github.m4ssivee.lyrica.client.compat.Mc;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.fx.LineBox;
import io.github.m4ssivee.lyrica.client.pvp.FightDraw;
import io.github.m4ssivee.lyrica.client.ui.Fonts;
import io.github.m4ssivee.lyrica.client.ui.Theme;
import io.github.m4ssivee.lyrica.core.motion.Entrance;
import io.github.m4ssivee.lyrica.core.motion.KineticPlan;
import io.github.m4ssivee.lyrica.core.motion.KineticTimeline;
import io.github.m4ssivee.lyrica.core.motion.LineMotion;
import io.github.m4ssivee.lyrica.core.motion.LinePhase;
import io.github.m4ssivee.lyrica.core.motion.Pose;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.scene.LineEnd;
import io.github.m4ssivee.lyrica.core.scene.StageSpot;
import io.github.m4ssivee.lyrica.core.settings.Look;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import io.github.m4ssivee.lyrica.client.compat.WorldPass;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
final class KineticScene implements SceneRenderer {
    private static final float EM_UNITS = 40.0F;
    private static final float REF_DISTANCE = 18.0F;
    static final float BOX_W = 6.0F;
    static final float BOX_H = 3.0F;
    static final float SIZE = 2.0F;
    private final WorldText sink = new WorldText();
    private final TextLayouts.Extras extras = new TextLayouts.Extras();
    private final Quaternionf toWorld = new Quaternionf();
    private final Quaternionf facing = new Quaternionf();
    private final Quaternionf camInverse = new Quaternionf();
    private final Quaternionf turn = new Quaternionf();
    private final Matrix3f basis = new Matrix3f();
    private Object level;
    private Object source;
    private String text;
    private int index = -1;
    private int seed;
    private long startMs = -1L;
    private StageSpot.Spot spot;
    private LyricText.Layout layout;
    private KineticPlan.Slot[] slots;
    private long[] starts;
    private long hideAtMs = Long.MAX_VALUE;
    private LyricText.Layout fitFor;
    private float fitUnit;
    private float fitBox;
    private float[] fitSize;
    private float[] fitX;
    private float[] fitY;
    private float[] fitSlotX;
    private float[] fitCos;
    private float[] fitSin;
    private float[] fitH;
    private float nowSize;
    private float nowX;
    private final LineBox.Set boxes = new LineBox.Set();
    private static final float GLYPH_PER_CAP = 1.3F;

    @Override
    public void reset() {
        this.text = null;
        this.index = -1;
        this.startMs = -1L;
        this.spot = null;
        this.layout = null;
    }

    @Override
    public void clearCaches() {
        this.layout = null;
    }

    @Override
    public LineBox.Set lines() {
        return this.boxes;
    }

    @Override
    public void world(WorldPass ctx, PlaybackView v, Look look, long nowMs) {
        this.boxes.clear();
        CameraRenderState cam = ctx.camera();
        if (cam.orientation != null && cam.pos != null) {
            Minecraft mc = Minecraft.getInstance();
            Camera main = Mc.mainCamera();
            if (mc.level != this.level || v.lyrics() != this.source) {
                this.reset();
                this.level = mc.level;
                this.source = v.lyrics();
            }

            if (v.lineIndex() >= 0 && v.words().length != 0) {
                if (this.text == null || this.index != v.lineIndex() || this.startMs != v.lineStartMs() || !this.text.equals(v.current())) {
                    this.start(v, look, cam, main);
                }

                float distance = Math.max(1, look.distance) * (this.spot == null ? 1.0F : this.spot.scale());
                Fonts.Face base = Fonts.of(look.font);
                float capBlocks = 2.0F * distance / 18.0F * Math.max(1, look.sizePercent) / 100.0F;
                float unitBlocks = capBlocks / (Math.max(0.1F, base.capHeight()) * 40.0F);
                float boxScale = distance / 18.0F;
                float k = Math.min(1.0F, ClipMode.widthBlocks(distance) / (6.0F * boxScale));
                capBlocks *= k;
                unitBlocks *= k;
                boxScale *= k;
                this.extras.stretch = look.stretch;
                this.layout = LyricText.layout(this.layout, this.sink, this.text, look, 40.0F, Float.MAX_VALUE, 1, 0, this.extras);
                LyricText.Layout l = this.layout;
                this.fit(l, unitBlocks, boxScale);
                long pos = v.positionMs();
                int i = KineticTimeline.wordAt(this.starts, pos);
                if (i >= 0 && l.words.length == this.starts.length) {
                    float leave = pos < this.hideAtMs ? 0.0F : KineticTimeline.outT(pos, this.hideAtMs);
                    if (!(leave >= 1.0F)) {
                        this.toWorld.set(cam.orientation).mul(main.rotation().conjugate(this.camInverse));
                        Window window = mc.getWindow();
                        double fov = Math.toRadians(mc.options.fov().get().intValue());
                        float pxPerBlockAtOne = (float)(window.getHeight() / (2.0 * Math.tan(fov / 2.0)));
                        this.sink.collector(ctx.commandQueue());
                        this.sink.pose = ctx.matrices();
                        this.box(v, l, i, 1.0F - leave, pos, unitBlocks, capBlocks, pxPerBlockAtOne, cam);
                        int glow = LyricText.highlight(look, v.palette());
                        if (i > 0 && KineticTimeline.outgoing(pos, this.starts[i])) {
                            float t = KineticTimeline.outT(pos, this.starts[i]);
                            this.box(v, l, i - 1, 1.0F - t, pos, unitBlocks, capBlocks, pxPerBlockAtOne, cam);
                            int c = Theme.alpha(LyricText.sung(look), 1.0F - t);
                            this.draw(look, l, i - 1, 1.0F - t, c, glow, pos, unitBlocks, boxScale, pxPerBlockAtOne, cam);
                        }

                        double fill = i < v.fills().length ? v.fills()[i] : 1.0;
                        int color = Theme.alpha(fill < 1.0 ? glow : LyricText.sung(look), 1.0F);
                        Pose pop = LineMotion.entrance(Entrance.POP, KineticTimeline.inT(pos, this.starts[i]), 0, 1, this.seed);
                        this.draw(
                            look,
                            l,
                            i,
                            pop.scaleX() * (1.0F - leave),
                            Theme.fade(color, pop.alpha() * (1.0F - leave)),
                            glow,
                            pos,
                            unitBlocks,
                            boxScale,
                            pxPerBlockAtOne,
                            cam
                        );
                    }
                }
            } else {
                this.reset();
            }
        }
    }

    private void start(PlaybackView v, Look look, CameraRenderState cam, Camera main) {
        this.text = v.current();
        this.index = v.lineIndex();
        this.startMs = v.lineStartMs();
        this.seed = LinePhase.seed(this.index, this.startMs);
        this.spot = SkyProbe.get().place(cam.pos.x, cam.pos.y, cam.pos.z, Mc.yaw(main), Mc.pitch(main), look, ClipMode.minHeight(look.distance, look.heightBlocks));
        this.extras.wordTimed = v.wordTimed();
        this.extras.startMs = v.wordStartMs();
        this.extras.endMs = v.wordEndMs();
        this.extras.endReal = v.wordEndReal();
        long[] ends;
        if (v.wordTimed()) {
            this.starts = v.wordStartMs();
            ends = v.wordEndMs();
        } else {
            long[][] even = KineticTimeline.even(v.lineStartMs(), v.lineEndMs(), v.words().length);
            this.starts = even[0];
            ends = even[1];
        }

        this.slots = KineticPlan.of(v.words(), this.starts, ends, this.seed);
        long lineOver = LineEnd.fadeAtMs(v);
        long lastEnd = ends.length > 0 ? ends[ends.length - 1] + 1500L : Long.MAX_VALUE;
        this.hideAtMs = v.wordTimed() ? Math.min(lineOver, lastEnd) : lineOver;
        this.layout = null;
        this.fitFor = null;
    }

    private void box(
        PlaybackView v, LyricText.Layout l, int i, float alpha, long pos, float unitBlocks, float capBlocks, float pxPerBlockAtOne, CameraRenderState cam
    ) {
        LineBox b = this.boxes.add();
        float rx = (float)(this.spot.x() - cam.pos.x);
        float ry = (float)(this.spot.y() - cam.pos.y);
        float rz = (float)(this.spot.z() - cam.pos.z);
        float nx = this.spot.nx();
        float nz = this.spot.nz();
        if (StageSpot.behind(this.spot, cam.pos.x, cam.pos.z)) {
            nx = -nx;
            nz = -nz;
        }

        this.basis.set(nz, 0.0F, -nx, 0.0F, 1.0F, 0.0F, nx, 0.0F, nz);
        this.facing.setFromNormalized(this.basis);
        PoseStack pose = this.sink.pose;
        pose.pushPose();
        pose.translate(rx, ry, rz);
        RenderCompat.rotate(pose, this.turn.set(this.toWorld).mul(this.facing));
        pose.scale(1.0F, -1.0F, 1.0F);
        b.plane.set(pose.last().pose());
        pose.popPose();
        this.now(l, i, pos, unitBlocks);
        float size = this.nowSize;
        b.w = MotionDraw.slotWidth(l, i, pos) * unitBlocks * size;
        b.h = l.size * unitBlocks * size;
        b.x = this.nowX - MotionDraw.slotWidth(l, i, Long.MIN_VALUE) * unitBlocks * size / 2.0F;
        float halfBox = 6.0F * this.fitBox / 2.0F;
        b.wideW = Math.min(l.widths[i] * unitBlocks * this.fitSize[i], 2.0F * halfBox);
        b.wideX = KineticTimeline.clampCentre(this.fitSlotX[i], b.wideW / 2.0F, halfBox) - b.wideW / 2.0F;
        b.y = this.fitY[i] - b.h / 2.0F;
        b.cap = capBlocks * size;
        b.word = i;
        b.alpha = alpha;
        b.posMs = pos;
        if (i + 1 < l.words.length && i + 1 < this.fitSize.length) {
            int n = i + 1;
            b.avoid = true;
            b.avoidW = MotionDraw.slotWidth(l, n, Long.MIN_VALUE) * unitBlocks * this.fitSize[n];
            b.avoidH = l.size * unitBlocks * this.fitSize[n];
            b.avoidX = this.fitX[n] - b.avoidW / 2.0F;
            b.avoidY = this.fitY[n] - b.avoidH / 2.0F;
        }

        b.pxPerUnit = pxPerBlockAtOne / Math.max(1.0F, (float)Math.sqrt(rx * rx + ry * ry + rz * rz));
        b.startMs = v.lineStartMs();
        b.text = this.text;
        b.current = true;
    }

    private void fit(LyricText.Layout l, float unitBlocks, float boxScale) {
        if (this.fitFor != l || this.fitUnit != unitBlocks || this.fitBox != boxScale) {
            this.fitFor = l;
            this.fitUnit = unitBlocks;
            this.fitBox = boxScale;
            int n = l.words.length;
            this.fitSize = new float[n];
            this.fitX = new float[n];
            this.fitY = new float[n];
            this.fitSlotX = new float[n];
            this.fitCos = new float[n];
            this.fitSin = new float[n];
            this.fitH = new float[n];
            float bw = 6.0F * boxScale;
            float bh = 3.0F * boxScale;
            float h = l.size * l.face.capHeight() * 1.3F * unitBlocks;

            for (int i = 0; i < n && i < this.slots.length; i++) {
                KineticPlan.Slot slot = this.slots[i];
                float w = MotionDraw.slotWidth(l, i, Long.MIN_VALUE) * unitBlocks;
                float size;
                if (i == l.stretch.word()) {
                    size = KineticTimeline.stretchFitScale(slot.scale(), w, l.widths[i] * unitBlocks, h, slot.tiltDeg(), bw, bh);
                } else {
                    float[] e1 = KineticTimeline.extent(w, h, slot.tiltDeg());
                    size = KineticTimeline.fitScale(slot.scale(), 2.0F * e1[0], 2.0F * e1[1] / 1.35F, bw, bh);
                }
                float[] e = KineticTimeline.extent(w * size, h * size, slot.tiltDeg());
                double r = Math.toRadians(slot.tiltDeg());
                this.fitSize[i] = size;
                this.fitSlotX[i] = slot.x() * bw / 2.0F;
                this.fitCos[i] = (float)Math.abs(Math.cos(r));
                this.fitSin[i] = (float)Math.abs(Math.sin(r));
                this.fitH[i] = h;
                float halfX = e[0];
                if (i == l.stretch.word()) {
                    halfX = Math.max(halfX, KineticTimeline.extent(l.widths[i] * unitBlocks * size, h * size, slot.tiltDeg())[0] / 1.35F);
                }

                this.fitX[i] = KineticTimeline.clampCentre(this.fitSlotX[i], halfX, bw / 2.0F);
                this.fitY[i] = KineticTimeline.clampCentre(slot.y() * bh / 2.0F, e[1], bh / 2.0F);
            }
        }
    }

    private void now(LyricText.Layout l, int i, long pos, float unitBlocks) {
        this.nowSize = this.fitSize[i];
        this.nowX = this.fitX[i];
        if (i == l.stretch.word()) {
            float rest = MotionDraw.slotWidth(l, i, Long.MIN_VALUE) * unitBlocks * this.nowSize;
            float widest = l.widths[i] * unitBlocks * this.nowSize;
            this.nowX = this.fitX[i] + (rest - widest) / 2.0F * this.fitCos[i];
        }
    }

    private void draw(
        Look look,
        LyricText.Layout l,
        int i,
        float scale,
        int argb,
        int glow,
        long pos,
        float unitBlocks,
        float boxScale,
        float pxPerBlockAtOne,
        CameraRenderState cam
    ) {
        if (argb >>> 24 >= 4 && !(scale <= 0.01F)) {
            KineticPlan.Slot slot = this.slots[i];
            this.now(l, i, pos, unitBlocks);
            float ub = unitBlocks * this.nowSize;
            float rx = (float)(this.spot.x() - cam.pos.x);
            float ry = (float)(this.spot.y() - cam.pos.y);
            float rz = (float)(this.spot.z() - cam.pos.z);
            float nx = this.spot.nx();
            float nz = this.spot.nz();
            if (StageSpot.behind(this.spot, cam.pos.x, cam.pos.z)) {
                nx = -nx;
                nz = -nz;
            }

            this.basis.set(nz, 0.0F, -nx, 0.0F, 1.0F, 0.0F, nx, 0.0F, nz);
            this.facing.setFromNormalized(this.basis);
            float dist = Math.max(1.0F, (float)Math.sqrt(rx * rx + ry * ry + rz * rz));
            this.sink.pxPerUnit = ub * pxPerBlockAtOne / dist;
            PoseStack pose = this.sink.pose;
            pose.pushPose();
            pose.translate(rx, ry, rz);
            RenderCompat.rotate(pose, this.turn.set(this.toWorld).mul(this.facing));
            pose.translate(this.nowX, -this.fitY[i], 0.0F);
            pose.scale(ub, -ub, ub);
            float slotW = MotionDraw.slotWidth(l, i, pos);
            float x0 = -MotionDraw.slotWidth(l, i, Long.MIN_VALUE) / 2.0F;
            if (!FightDraw.clear || !FightDraw.hitsWorld(pose.last().pose(), x0, -l.size / 2.0F, slotW, l.size)) {
                this.sink.push(0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, slot.tiltDeg());
                MotionDraw.word(this.sink, l, i, x0, slotW, -l.size / 2.0F, look, glow, 0.0F, 0.0F, scale, scale, 0.0F, 1.0F, argb, argb, -1.0, 0.0F, pos);
                this.sink.pop();
            }

            pose.popPose();
        }
    }
}

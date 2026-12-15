package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.client.fx.LineBox;
import io.github.m4ssivee.lyrica.client.surface.ScanOverlay;
import io.github.m4ssivee.lyrica.client.surface.SurfaceScanner;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.scene.LineEnd;
import io.github.m4ssivee.lyrica.core.scene.RemixRoute;
import io.github.m4ssivee.lyrica.core.scene.StageSpot;
import io.github.m4ssivee.lyrica.core.scene.WordReveal;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.settings.NothingFits;
import io.github.m4ssivee.lyrica.core.surface.Canvas;
import io.github.m4ssivee.lyrica.core.surface.CanvasChoice;
import io.github.m4ssivee.lyrica.core.surface.CanvasFit;
import io.github.m4ssivee.lyrica.core.surface.CanvasGeom;
import io.github.m4ssivee.lyrica.core.surface.CanvasScore;
import io.github.m4ssivee.lyrica.core.surface.Contrast;
import io.github.m4ssivee.lyrica.core.surface.FaceAxes;
import io.github.m4ssivee.lyrica.core.surface.Side;
import io.github.m4ssivee.lyrica.core.surface.WordTrail;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import io.github.m4ssivee.lyrica.client.compat.WorldPass;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Quaternionf;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
final class GraffitiScene implements SceneRenderer {
    private static final float EM_UNITS = 40.0F;
    private static final float FACE_OFFSET = 0.02F;
    private static final long FLOAT_FADE_MAX_MS = 5000L;
    private static final int MAX_FITTED = 12;
    private static final float FLOOR_AHEAD = 2.0F;
    private static final float FLOOR_LEAD_S = 1.6F;
    private static final float FLOOR_AHEAD_MAX = 12.0F;
    private static final float FLOAT_CAP_AT_18 = 1.0F;
    private static final float REF_DISTANCE = 18.0F;
    private static final float FLOAT_MAX_W_AT_18 = 22.0F;
    private static final int FLOAT_ROWS = 3;
    private static final long SPEED_SAMPLE_MS = 250L;
    private static final boolean DEV = Boolean.getBoolean("lyrica.dev");
    private static final long RETRY_MS = 100L;
    private static final long WAIT_MAX_MS = 2000L;
    private static final float SHIFT_EASE_MS = 140.0F;
    private long shiftAtMs = -1L;
    private final SurfaceScanner scanner;
    private final ScanOverlay overlay = new ScanOverlay();
    private final StageScene floating = new StageScene();
    private final CanvasChoice choice = new CanvasChoice();
    private final WorldText sink = new WorldText();
    private final GraffitiDraw draw = new GraffitiDraw(this.sink);
    private final List<GraffitiDraw.Written> lines = new ArrayList<>();
    private final LineBox.Set boxes = new LineBox.Set();
    private final Quaternionf toWorld = new Quaternionf();
    private final Quaternionf camInverse = new Quaternionf();
    private final float[] slot = new float[2];
    private Object level;
    private Object source;
    private int index = -1;
    private long startMs;
    private String text;
    private long gapSinceMs = -1L;
    private boolean floatingNow;
    private long floatEndMs = -1L;
    private GraffitiScene.Trail trail;
    private boolean newestFloats;
    private double speed;
    private double speedX;
    private double speedZ;
    private long speedAtMs = -1L;
    private final boolean remix;
    private int timedFrames;
    private long timedNanos;
    private Canvas choiceCurrent;
    private static final String[] NO_WORDS = new String[0];
    private static final double[] NO_FILLS = new double[0];
    private PlaybackView blankFor;
    private PlaybackView blank;

    GraffitiScene(SurfaceScanner scanner) {
        this(scanner, false);
    }

    GraffitiScene(SurfaceScanner scanner, boolean remix) {
        this.scanner = scanner;
        this.remix = remix;
        this.floating.revealWords = false;
    }

    Canvas inUse() {
        return this.trail == null ? null : this.trail.canvas;
    }

    boolean floating() {
        return this.floatingNow || this.newestFloats;
    }

    @Override
    public void reset() {
        this.lines.clear();
        this.choice.reset();
        this.choiceCurrent = null;
        this.trail = null;
        this.scanner.inUse(null);
        this.index = -1;
        this.text = null;
        this.gapSinceMs = -1L;
        this.floatingNow = false;
        this.newestFloats = false;
        this.floatEndMs = -1L;
        this.floating.reset();
    }

    private void handOver(long nowMs) {
        for (GraffitiDraw.Written w : this.lines) {
            w.fade(nowMs, 200L);
        }

        this.choice.reset();
        this.choiceCurrent = null;
        this.trail = null;
        this.scanner.inUse(null);
        this.index = -1;
        this.text = null;
        this.gapSinceMs = -1L;
        this.newestFloats = false;
        if (this.floatingNow) {
            this.floatingNow = false;
            this.floatEndMs = nowMs;
        }
    }

    private void fadeTrail(long nowMs, long ms) {
        if (this.trail != null && this.trail.fadingMs < 0L) {
            this.trail.fadingMs = nowMs;

            for (GraffitiDraw.Written w : this.lines) {
                if (w.key == this.trail.key) {
                    w.fade(nowMs, ms);
                }
            }
        }
    }

    @Override
    public void clearCaches() {
        this.floating.clearCaches();
    }

    @Override
    public void world(WorldPass ctx, PlaybackView v, Look look, long nowMs) {
        long t0 = DEV ? System.nanoTime() : 0L;
        this.draw(ctx, v, look, nowMs);
        if (DEV) {
            this.timedNanos = this.timedNanos + (System.nanoTime() - t0);
            if (++this.timedFrames == 200) {
                LoggerFactory.getLogger("lyrica").info("Graffiti: world() {} ms per frame over 200 frames", String.format("%.3f", this.timedNanos / 2.0E8));
                this.timedFrames = 0;
                this.timedNanos = 0L;
            }
        }
    }

    @Override
    public LineBox.Set lines() {
        return this.boxes;
    }

    private void trackSpeed(double x, double z, long nowMs) {
        if (this.speedAtMs < 0L || nowMs - this.speedAtMs >= 250L) {
            if (this.speedAtMs >= 0L) {
                double dx = x - this.speedX;
                double dz = z - this.speedZ;
                double d = Math.sqrt(dx * dx + dz * dz);
                double now = d < 32.0 ? d * 1000.0 / Math.max(1L, nowMs - this.speedAtMs) : 0.0;
                this.speed = Math.max(now, this.speed * 0.6);
            }

            this.speedX = x;
            this.speedZ = z;
            this.speedAtMs = nowMs;
        }
    }

    private void draw(WorldPass ctx, PlaybackView v, Look look, long nowMs) {
        this.boxes.clear();
        CameraRenderState cam = ctx.camera();
        if (cam.orientation != null && cam.pos != null) {
            Minecraft mc = Minecraft.getInstance();
            Camera main = Mc.mainCamera();
            if (mc.level != this.level) {
                this.reset();
                this.level = mc.level;
            }

            if (v.lyrics() != this.source) {
                this.handOver(nowMs);
                this.source = v.lyrics();
            }

            this.trackSpeed(cam.pos.x, cam.pos.z, nowMs);
            String current = v.lineIndex() >= 0 && v.words().length > 0 ? v.current() : "";
            if (!current.isBlank()) {
                this.gapSinceMs = -1L;
                boolean same = this.text != null && this.index == v.lineIndex() && this.startMs == v.lineStartMs() && current.equals(this.text);
                if (!same) {
                    if (this.text != null && v.lineStartMs() < this.startMs) {
                        this.reset();
                    }

                    this.start(v, look, current, nowMs, mc);
                }
            } else if (this.text != null) {
                if (this.gapSinceMs < 0L) {
                    this.gapSinceMs = nowMs;
                }

                if (WordReveal.lingerOver(nowMs - this.gapSinceMs)) {
                    this.fadeTrail(nowMs, 400L);
                }
            }

            boolean liveIsCurrent = this.trail != null && current.equals(this.trail.text) && this.index == this.trail.index;
            if (liveIsCurrent && LineEnd.over(v)) {
                this.fadeTrail(nowMs, 400L);
            }

            if (this.trail != null && this.trail.fadingMs < 0L) {
                WordReveal.update(this.trail.revealMs, liveIsCurrent ? v.fills() : null, nowMs);
                if (liveIsCurrent) {
                    this.placeStarted(v, look, nowMs, cam, Mc.yaw(main), Mc.pitch(main), mc);
                }
            }

            this.toWorld.set(cam.orientation).mul(main.rotation().conjugate(this.camInverse));
            PoseStack pose = ctx.matrices();
            this.sink.collector(ctx.commandQueue());
            this.sink.pose = pose;

            this.easeShifts(nowMs);

            for (int i = this.lines.size() - 1; i >= 0; i--) {
                GraffitiDraw.Written w = this.lines.get(i);
                if (w.gone(nowMs)) {
                    this.lines.remove(i);
                } else {
                    boolean isLive = this.isLive(w, current);
                    this.draw
                        .line(
                            w,
                            look,
                            v.palette(),
                            isLive ? v.fills() : null,
                            isLive ? v.wordStartMs() : null,
                            v.lineEndMs() - v.lineStartMs(),
                            nowMs,
                            v.positionMs(),
                            this.toWorld,
                            cam.pos.x,
                            cam.pos.y,
                            cam.pos.z
                        );
                }
            }

            for (GraffitiDraw.Written w : this.lines) {
                LineBox b = this.boxes.add();
                if (b == null) {
                    break;
                }

                boolean isLive = this.isLive(w, current);
                this.draw
                    .box(
                        w,
                        b,
                        isLive,
                        look.colorFromBlocks && w.canvas != null ? w.sungRgb : -1,
                        nowMs,
                        v.positionMs(),
                        this.toWorld,
                        cam.pos.x,
                        cam.pos.y,
                        cam.pos.z
                    );
            }

            if (this.floatingNow) {
                this.floating.world(ctx, v, look, nowMs);
            } else if (this.floatEndMs >= 0L) {
                this.floating.world(ctx, this.blank(v), look, nowMs);
                if (this.floating.empty() || nowMs - this.floatEndMs >= 5000L) {
                    this.floating.reset();
                    this.floatEndMs = -1L;
                }
            }

            if (this.floatingNow || this.floatEndMs >= 0L) {
                this.boxes.addAll(this.floating.lines());
            }

            if (look.showScan) {
                this.overlay.draw(ctx, this.scanner, this.trail == null ? null : this.trail.canvas, this.toWorld, look.scanRange, nowMs);
            }
        }
    }

    /** A half-written row sits centred on where the whole row will be, sliding back as words come in. */
    private void easeShifts(long nowMs) {
        float t = this.shiftAtMs < 0L ? 1.0F : Math.min(1.0F, (nowMs - this.shiftAtMs) / SHIFT_EASE_MS);
        this.shiftAtMs = nowMs;
        Object key = null;
        float target = 0.0F;
        for (GraffitiDraw.Written w : this.lines) {
            if (w.rowKey != key) {
                key = w.rowKey;
                target = key == null ? 0.0F : WordTrail.revealShift(w.rowEnd, w.rightEdge);
            }

            w.shift += (target - w.shift) * t;
        }
    }

    private boolean isLive(GraffitiDraw.Written w, String current) {
        return w.fadingMs < 0L && w.index == this.index && current.equals(w.text);
    }

    private void start(PlaybackView v, Look look, String line, long nowMs, Minecraft mc) {
        long holdUntil = 0L;

        for (GraffitiDraw.Written w : this.lines) {
            if (w.fadingMs < 0L) {
                w.fade(nowMs, 200L);
                holdUntil = nowMs + 200L;
            } else if (!w.gone(nowMs)) {
                holdUntil = Math.max(holdUntil, w.fadingMs + w.fadeMs);
            }
        }

        this.index = v.lineIndex();
        this.startMs = v.lineStartMs();
        this.text = line;
        this.trail = null;
        this.newestFloats = false;
        if (this.floatingNow) {
            this.floatingNow = false;
            this.floatEndMs = nowMs;
        }

        TextLayouts.Extras extras = new TextLayouts.Extras();
        extras.stretch = look.stretch;
        extras.wordTimed = v.wordTimed();
        extras.startMs = v.wordStartMs();
        extras.endMs = v.wordEndMs();
        extras.endReal = v.wordEndReal();
        LyricText.Layout base = LyricText.layout(null, this.sink, line, look, 40.0F, Float.MAX_VALUE, 1, 0, extras);
        if (base.words.length != 0) {
            if (this.remix && !RemixRoute.wantsWall(this.index)) {
                this.floatingNow = true;
                this.floatEndMs = -1L;
            } else {
                this.trail = new GraffitiScene.Trail(this.index, line, this.startMs, holdUntil, base, base.face.capHeight() * 40.0F);
            }
        }
    }

    private void placeStarted(PlaybackView v, Look look, long nowMs, CameraRenderState cam, float yaw, float pitch, Minecraft mc) {
        GraffitiScene.Trail t = this.trail;

        for (int i = 0; i < t.placed.length; i++) {
            if (!t.placed[i]) {
                if (t.revealMs[i] < 0L) {
                    return;
                }

                if (nowMs < t.retryAtMs) {
                    return;
                }

                t.placed[i] = true;
                this.place(t, i, v, look, cam, yaw, pitch, mc, nowMs);
                if (this.trail != t) {
                    return;
                }

                if (!t.placed[i]) {
                    // nothing fits yet: try again shortly; if it never does, hide the whole line
                    if (t.waitSinceMs < 0L) {
                        t.waitSinceMs = nowMs;
                    }

                    t.retryAtMs = nowMs + RETRY_MS;
                    if (nowMs - t.waitSinceMs >= WAIT_MAX_MS) {
                        this.fadeTrail(nowMs, 400L);
                    }

                    return;
                }

                t.waitSinceMs = -1L;
            }
        }
    }

    private void place(GraffitiScene.Trail t, int i, PlaybackView v, Look look, CameraRenderState cam, float yaw, float pitch, Minecraft mc, long nowMs) {
        double ex = cam.pos.x;
        double ey = cam.pos.y;
        double ez = cam.pos.z;
        float wU = t.base.widths[i];
        boolean usable = this.scanner.belongsTo(mc.level);
        boolean moving = WordTrail.prefersFloor(this.speed);
        if (t.canvas == null && t.run != null && usable && this.newRow(t, i, look, ex, ey, ez, yaw, pitch)) {
            // a floating line moves onto a wall as soon as one fits
            double[] at = worldPoint(t, this.slot);
            this.add(t, i, at, this.slot, v, look, cam);
            return;
        }

        boolean still = t.canvas == null
            || usable && (this.scanner.valid(t.canvas) || moving && this.scanner.listed(t.canvas) && WordTrail.underfoot(t.canvas, ex, ey, ez));
        if (t.run != null && still && t.run.peek(wU, this.slot)) {
            double[] at = worldPoint(t, this.slot);
            boolean ok = WordTrail.inView(ex, ez, yaw, at[0], at[2]);
            if (ok && t.canvas == null) {
                double dx = at[0] - ex;
                double dz = at[2] - ez;
                double flat = Math.sqrt(dx * dx + dz * dz);
                ok = flat >= 4.0 && flat <= Math.max(1, look.distance) + 4.0F;
            }

            if (ok) {
                t.run.commit();
                this.add(t, i, at, this.slot, v, look, cam);
                return;
            }
        }

        if (usable && this.newRow(t, i, look, ex, ey, ez, yaw, pitch)) {
            double[] at = worldPoint(t, this.slot);
            this.add(t, i, at, this.slot, v, look, cam);
        } else {
            boolean first = t.firstK < 0.0F && t.run == null;
            if (this.remix && first) {
                if (DEV) {
                    LoggerFactory.getLogger("lyrica").info("Remix: '{}' has no canvas: sky", t.text);
                }

                this.trail = null;
                this.floatingNow = true;
                this.floatEndMs = -1L;
            } else {
                if (!this.remix && look.nothingFits != NothingFits.FLOAT) {
                    t.run = null;
                    t.canvas = null;
                    t.placed[i] = false;
                } else {
                    this.floatRow(t, i, look, ex, ey, ez, yaw, pitch);
                    double[] at = worldPoint(t, this.slot);
                    this.add(t, i, at, this.slot, v, look, cam);
                }
            }
        }
    }

    private boolean newRow(GraffitiScene.Trail t, int i, Look look, double ex, double ey, double ez, float yaw, float pitch) {
        List<Canvas> all = this.scanner.canvases();
        int[] scores = this.scanner.scores();
        int n = Math.min(all.size(), scores.length);
        boolean moving = WordTrail.prefersFloor(this.speed);
        boolean first = t.firstK < 0.0F;
        Canvas kept = first
                && !moving
                && look.stackLines
                && this.choiceCurrent != null
                && this.scanner.valid(this.choiceCurrent)
                && CanvasScore.onScreen(this.choiceCurrent, ex, ey, ez, yaw, pitch)
                && this.choice.stays(look.stayLines, true)
            ? this.choiceCurrent
            : null;
        if (kept != null && this.tryCanvas(t, i, kept, look, ex, ey, ez, yaw)) {
            this.choice.next(List.of(kept), new int[]{1}, look.stayLines, true);
            return true;
        }

        boolean[] floor = new boolean[n];

        for (int c = 0; c < n; c++) {
            floor[c] = all.get(c).side().kind() == Side.Kind.FLOOR;
        }

        int[] order = WordTrail.order(Arrays.copyOf(scores, n), floor, moving, 12);
        if (moving) {
            for (int c = 0; c < n && order.length < 12; c++) {
                if (scores[c] <= 0 && WordTrail.underfoot(all.get(c), ex, ey, ez)) {
                    order = Arrays.copyOf(order, order.length + 1);
                    order[order.length - 1] = c;
                }
            }
        }

        for (int c : order) {
            Canvas cv = all.get(c);
            if ((!t.used.contains(cv) || first || moving && floor[c]) && this.tryCanvas(t, i, cv, look, ex, ey, ez, yaw)) {
                if (first) {
                    this.choiceCurrent = this.choice.next(List.of(cv), new int[]{scores[c]}, look.stayLines, false);
                }

                if (DEV) {
                    LoggerFactory.getLogger("lyrica")
                        .info(
                            "Graffiti: '{}' word {} on {} score {} (speed {} b/s, {} rows run)",
                            t.text,
                            i,
                            cv,
                            scores[c],
                            String.format("%.1f", this.speed),
                            first ? "first" : "new"
                        );
                }

                return true;
            }
        }

        return false;
    }

    private boolean tryCanvas(GraffitiScene.Trail t, int i, Canvas c, Look look, double ex, double ey, double ez, float yaw) {
        FaceAxes axes = FaceAxes.of(c.side(), yaw);
        Canvas reading = axes.reading(c);
        LyricText.Layout b = t.base;
        float[] widths = i == 0 ? b.widths : Arrays.copyOfRange(b.widths, i, b.widths.length);
        CanvasFit.Readable readable = CanvasFit.fitReadable(reading, widths, b.space, t.cap, b.rowStep(), look.sizePercent);
        if (readable == null) {
            return false;
        }

        CanvasFit.Placed placed = readable.placed();
        float k = CanvasFit.nextSize(placed.blocksPerUnit(), t.firstK);
        float widest = 0.0F;

        for (int[] row : placed.layout().rows()) {
            float w = b.space * Math.max(0, row.length - 1);

            for (int j : row) {
                w += widths[j];
            }

            widest = Math.max(widest, w);
        }

        int rows = placed.layout().rows().size();
        float[] right = new float[]{axes.rx(), axes.ry(), axes.rz()};
        float[] up = new float[]{axes.ux(), axes.uy(), axes.uz()};
        double[] center = new double[3];
        CanvasGeom.center(c, 0.02F, center);
        float wantX = 0.0F;
        float wantY = 0.0F;
        if (c.side().kind() != Side.Kind.WALL) {
            double yawR = Math.toRadians(yaw);
            float blockH = ((rows - 1) * b.rowStep() + b.size) * k;
            double ahead = Math.min(12.0, 2.0 + this.speed * 1.6F) + blockH / 2.0F;
            double tx = ex - Math.sin(yawR) * ahead;
            double tz = ez + Math.cos(yawR) * ahead;
            double dx = tx - center[0];
            double dz = tz - center[2];
            wantX = (float)(dx * right[0] + dz * right[2]);
            wantY = (float)(dx * up[0] + dz * up[2]);
        }

        WordTrail.Run run = WordTrail.Run.start(reading.w(), reading.h(), k, widest, rows, b.rowStep(), b.size, b.space, wantX, wantY, Integer.MAX_VALUE);
        if (!run.peek(b.widths[i], this.slot)) {
            return false;
        }

        Canvas was = t.canvas;
        WordTrail.Run wasRun = t.run;
        float[] wasR = t.right;
        float[] wasU = t.up;
        double[] wasC = (double[])t.center.clone();
        t.canvas = c;
        t.run = run;
        t.right = right;
        t.up = up;
        System.arraycopy(center, 0, t.center, 0, 3);
        double[] at = worldPoint(t, this.slot);
        if (WordTrail.inView(ex, ez, yaw, at[0], at[2]) || c.side().kind() != Side.Kind.WALL && near(at, ex, ez)) {
            run.commit();
            t.halfW = reading.w() / 2.0F;
            t.halfH = reading.h() / 2.0F;
            if (t.firstK < 0.0F) {
                t.firstK = k;
            }

            t.used.add(c);
            this.scanner.inUse(c);
            return true;
        } else {
            t.canvas = was;
            t.run = wasRun;
            t.right = wasR;
            t.up = wasU;
            System.arraycopy(wasC, 0, t.center, 0, 3);
            return false;
        }
    }

    private static boolean near(double[] at, double ex, double ez) {
        double dx = at[0] - ex;
        double dz = at[2] - ez;
        return dx * dx + dz * dz < 1.0;
    }

    private void floatRow(GraffitiScene.Trail t, int i, Look look, double ex, double ey, double ez, float yaw, float pitch) {
        StageSpot.Spot spot = SkyProbe.get().place(ex, ey, ez, yaw, pitch, look, ClipMode.minHeight(look.distance, look.heightBlocks));
        float dist = Math.max(1, look.distance) * spot.scale();
        float capBlocks = 1.0F * dist / 18.0F * Math.max(1, look.sizePercent) / 100.0F;
        float k = capBlocks / Math.max(0.001F, t.cap);
        LyricText.Layout b = t.base;
        float rest = 0.0F;

        for (int j = i; j < b.widths.length; j++) {
            rest += b.widths[j] + (j > i ? b.space : 0.0F);
        }

        float maxW = 22.0F * dist / 18.0F / k;
        float rowW = Math.max(b.widths[i], Math.min(rest, maxW));
        t.run = WordTrail.Run.start(rowW * k + 0.5F, 1000000.0F, k, rowW, 1, b.rowStep(), b.size, b.space, 0.0F, 0.0F, 3);
        t.canvas = null;
        t.right = new float[]{spot.nz(), 0.0F, -spot.nx()};
        t.up = new float[]{0.0F, 1.0F, 0.0F};
        t.center[0] = spot.x();
        t.center[1] = spot.y();
        t.center[2] = spot.z();
        t.halfW = t.halfH = 0.0F;
        t.run.next(b.widths[i], this.slot);
        this.scanner.inUse(null);
    }

    private static double[] worldPoint(GraffitiScene.Trail t, float[] s) {
        return new double[]{
            t.center[0] + t.right[0] * s[0] + t.up[0] * s[1],
            t.center[1] + t.right[1] * s[0] + t.up[1] * s[1],
            t.center[2] + t.right[2] * s[0] + t.up[2] * s[1]
        };
    }

    private void add(GraffitiScene.Trail t, int i, double[] at, float[] s, PlaybackView v, Look look, CameraRenderState cam) {
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        double fov = Math.toRadians(mc.options.fov().get().intValue());
        float pxPerBlockAtOne = (float)(window.getHeight() / (2.0 * Math.tan(fov / 2.0)));
        double dx = at[0] - cam.pos.x;
        double dy = at[1] - cam.pos.y;
        double dz = at[2] - cam.pos.z;
        float dist = Math.max(1.0F, (float)Math.sqrt(dx * dx + dy * dy + dz * dz));
        float k = t.run.blocksPerUnit();
        Canvas c = t.canvas;
        int sung = look.colorFromBlocks && c != null ? Contrast.textColorOn(c.avgColor(), v.palette().highlight()) & 16777215 : LyricText.sung(look);
        GraffitiDraw.Written w = new GraffitiDraw.Written(
            t.index,
            t.text,
            c,
            GraffitiDraw.rewrap(t.base, List.of(new int[]{i})),
            i,
            t.key,
            t.right,
            t.up,
            at,
            k,
            k * pxPerBlockAtOne / dist,
            sung,
            t.startMs,
            t.holdUntilMs,
            t.revealMs,
            s[0],
            s[1],
            t.halfW,
            t.halfH
        );
        if (t.run != t.rowRun || t.run.row() != t.rowIndex) {
            t.rowRun = t.run;
            t.rowIndex = t.run.row();
            t.rowKey = new Object();
        }

        w.rowKey = t.rowKey;
        w.rightEdge = s[0] + t.base.widths[i] * k / 2.0F;
        w.rowEnd = t.run.rowEnd(t.base.widths, i + 1);
        if (!this.lines.isEmpty() && this.lines.get(0).rowKey == w.rowKey) {
            w.shift = this.lines.get(0).shift;
        }

        this.lines.add(0, w);
        this.newestFloats = c == null;
        if (DEV) {
            LoggerFactory.getLogger("lyrica")
                .info(
                    "Graffiti: word {} '{}' at {} {} {} ({}; eye {} {} {})",
                    i,
                    t.base.words[i],
                    String.format("%.1f", at[0]),
                    String.format("%.1f", at[1]),
                    String.format("%.1f", at[2]),
                    c == null ? "floating" : c.side(),
                    String.format("%.1f", cam.pos.x),
                    String.format("%.1f", cam.pos.y),
                    String.format("%.1f", cam.pos.z)
                );
        }
    }

    private PlaybackView blank(PlaybackView v) {
        if (this.blankFor != v) {
            this.blankFor = v;
            this.blank = new PlaybackView(
                v.title(),
                v.artist(),
                v.positionMs(),
                v.durationMs(),
                v.demo(),
                v.player(),
                v.lyricsState(),
                -1,
                v.previous(),
                "",
                v.next(),
                v.lineStartMs(),
                v.lineEndMs(),
                NO_WORDS,
                NO_FILLS,
                v.palette(),
                v.lyrics()
            );
        }

        return this.blank;
    }

    @Environment(EnvType.CLIENT)
    private static final class Trail {
        final int index;
        final String text;
        final long startMs;
        final long holdUntilMs;
        final LyricText.Layout base;
        final float cap;
        final long[] revealMs;
        final boolean[] placed;
        final Object key = new Object();
        final List<Canvas> used = new ArrayList<>();
        long fadingMs = -1L;
        WordTrail.Run run;
        Canvas canvas;
        float[] right;
        float[] up;
        final double[] center = new double[3];
        float halfW;
        float halfH;
        int sung;
        float firstK = -1.0F;
        long waitSinceMs = -1L;
        long retryAtMs;
        Object rowKey;
        WordTrail.Run rowRun;
        int rowIndex = -1;

        Trail(int index, String text, long startMs, long holdUntilMs, LyricText.Layout base, float cap) {
            this.index = index;
            this.text = text;
            this.startMs = startMs;
            this.holdUntilMs = holdUntilMs;
            this.base = base;
            this.cap = cap;
            this.revealMs = new long[base.words.length];
            Arrays.fill(this.revealMs, -1L);
            this.placed = new boolean[base.words.length];
        }
    }
}

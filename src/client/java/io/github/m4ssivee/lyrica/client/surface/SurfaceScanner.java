package io.github.m4ssivee.lyrica.client.surface;

import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.surface.Canvas;
import io.github.m4ssivee.lyrica.core.surface.CanvasGeom;
import io.github.m4ssivee.lyrica.core.surface.CanvasRules;
import io.github.m4ssivee.lyrica.core.surface.CanvasScore;
import io.github.m4ssivee.lyrica.core.surface.Recheck;
import io.github.m4ssivee.lyrica.core.surface.SweepPlan;
import io.github.m4ssivee.lyrica.core.surface.Visibility;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class SurfaceScanner {
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    public static final int RAYS_PER_TICK = 24;
    private static final int PREFERRED_RAYS = 16;
    public static final int PREFERRED_CANVASES = 12;
    private static final boolean DEV = Boolean.getBoolean("lyrica.dev");
    private final SurfaceSweep sweep = new SurfaceSweep();
    private final SurfaceRecheck recheck = new SurfaceRecheck();
    private final Visibility visibility = new Visibility();
    private List<Canvas> canvases = List.of();
    private double[][] samples = new double[0][];
    private int[] scores = new int[0];
    private boolean[] broken = new boolean[0];
    private int[] potential = new int[0];
    private final int[] preferred = new int[12];
    private Canvas inUse;
    private boolean everSwept;
    private boolean skipSeeThrough;
    private double sweepX;
    private double sweepY;
    private double sweepZ;
    private long finishedMs;
    private int sweepKey;
    private int appliedKey = Integer.MIN_VALUE;
    private Object level;
    private long sweepStartMs;
    private long sweepNanos;
    private long sweepMaxTickNanos;
    private int sweepTicks;

    public void tick(Minecraft mc, Look look) {
        ClientLevel lvl = mc.level;
        LocalPlayer player = mc.player;
        if (lvl != null && player != null) {
            if (lvl != this.level) {
                this.reset();
                this.level = lvl;
            }

            long t0 = System.nanoTime();
            long now = System.currentTimeMillis();
            int key = key(look);
            if (key != this.appliedKey) {
                this.appliedKey = key;
                this.skipSeeThrough = look.skipSeeThrough;
                if (this.sweep.running()) {
                    this.sweep.reset();
                }

                List<Canvas> kept = allowed(this.canvases, look);
                if (kept != this.canvases) {
                    this.swapIn(kept);
                }
            }

            boolean anySide = look.writeWalls || look.writeFloors || look.writeCeilings;
            double moved = Math.sqrt(player.distanceToSqr(this.sweepX, this.sweepY, this.sweepZ));
            if (!this.sweep.running() && anySide && (!this.everSwept || key != this.sweepKey || SweepPlan.restart(true, moved, now - this.finishedMs))) {
                this.sweepX = player.getX();
                this.sweepY = player.getY();
                this.sweepZ = player.getZ();
                this.sweepKey = key;
                this.skipSeeThrough = look.skipSeeThrough;
                this.sweep.start(player.blockPosition(), look);
                this.sweepStartMs = now;
                this.sweepNanos = 0L;
                this.sweepMaxTickNanos = 0L;
                this.sweepTicks = 0;
            }

            int recheckReads = 0;
            if (!this.canvases.isEmpty()) {
                if (this.recheck
                    .tick(lvl, this.canvases, this.scores, this.inUse == null ? -1 : this.canvases.indexOf(this.inUse), this.skipSeeThrough, this.broken)) {
                    this.dropBroken();
                }

                recheckReads = this.recheck.lastReads;
            }

            boolean sweeping = this.sweep.running();
            List<Canvas> fresh = this.sweep.tick(lvl, Recheck.sweepReads(recheckReads));
            if (fresh != null) {
                this.swapIn(allowed(fresh, look));
                this.everSwept = true;
                this.finishedMs = now;
            }

            this.castRays(lvl, player, look.scanRange);
            this.rescore(player, look);
            if (sweeping) {
                long dt = System.nanoTime() - t0;
                this.sweepNanos += dt;
                this.sweepMaxTickNanos = Math.max(this.sweepMaxTickNanos, dt);
                this.sweepTicks++;
                if (DEV && fresh != null) {
                    LOGGER.info(
                        "Scan: {} canvases, {} cells, {} ticks over {} ms, {} ms busy, longest tick {} ms",
                        this.canvases.size(),
                        this.sweep.cells(),
                        this.sweepTicks,
                        now - this.sweepStartMs,
                        String.format("%.2f", this.sweepNanos / 1000000.0),
                        String.format("%.2f", this.sweepMaxTickNanos / 1000000.0)
                    );
                }
            }
        } else {
            this.reset();
        }
    }

    private static int key(Look l) {
        int k = l.scanRange;
        k = k * 31 + l.minCanvasW;
        k = k * 31 + l.minCanvasH;
        return k * 31
            + (l.writeWalls ? 1 : 0)
            + (l.writeFloors ? 2 : 0)
            + (l.writeCeilings ? 4 : 0)
            + (l.skipSeeThrough ? 8 : 0)
            + (l.colorFromBlocks ? 16 : 0);
    }

    private static List<Canvas> allowed(List<Canvas> list, Look l) {
        return CanvasRules.filter(list, l.writeWalls, l.writeFloors, l.writeCeilings, l.minCanvasW, l.minCanvasH, l.colorFromBlocks);
    }

    private void swapIn(List<Canvas> list) {
        this.canvases = list;
        this.visibility.use(this.canvases);
        this.recheck.use(this.canvases.size());
        this.samples = new double[this.canvases.size()][];

        for (int i = 0; i < this.samples.length; i++) {
            this.samples[i] = CanvasGeom.samples(this.canvases.get(i));
        }

        this.scores = new int[this.canvases.size()];
        this.broken = new boolean[this.canvases.size()];
        this.potential = new int[this.canvases.size()];
    }

    private void dropBroken() {
        List<Canvas> old = this.canvases;
        int[] oldScores = this.scores;
        List<Canvas> kept = new ArrayList<>();
        List<Integer> keptScores = new ArrayList<>();

        for (int i = 0; i < old.size(); i++) {
            if (!this.broken[i]) {
                kept.add(old.get(i));
                keptScores.add(oldScores[i]);
            } else if (DEV) {
                LOGGER.info("Scan: dropped {} (changed) at {} ms", old.get(i), System.currentTimeMillis());
            }
        }

        this.swapIn(List.copyOf(kept));

        for (int i = 0; i < this.scores.length; i++) {
            this.scores[i] = keptScores.get(i);
        }
    }

    private void castRays(ClientLevel lvl, LocalPlayer player, int range) {
        if (!this.canvases.isEmpty()) {
            Vec3 eye = player.getEyePosition();
            int count = this.pickPreferred(eye, player.getYRot(), player.getXRot(), range);

            for (int n = 0; n < 24; n++) {
                int ray = n < 16 ? this.visibility.nextPreferredRay(this.preferred, count) : -1;
                if (ray < 0) {
                    ray = this.visibility.nextRay();
                }

                if (ray < 0) {
                    return;
                }

                double[] s = this.samples[ray / 5];
                int k = ray % 5 * 3;
                Vec3 to = new Vec3(s[k], s[k + 1], s[k + 2]);
                HitResult hit = lvl.clip(new ClipContext(eye, to, Block.OUTLINE, Fluid.NONE, player));
                this.visibility.record(ray, hit.getType() == Type.MISS);
            }
        }
    }

    private int pickPreferred(Vec3 eye, float yaw, float pitch, int range) {
        for (int i = 0; i < this.potential.length; i++) {
            this.potential[i] = CanvasScore.score(this.canvases.get(i), eye.x, eye.y, eye.z, yaw, pitch, 1.0, range);
        }

        int count = 0;

        while (count < 12) {
            int pick = -1;

            for (int i = 0; i < this.potential.length; i++) {
                if (this.potential[i] > 0 && (pick < 0 || this.potential[i] > this.potential[pick])) {
                    pick = i;
                }
            }

            if (pick < 0) {
                break;
            }

            this.potential[pick] = 0;
            this.preferred[count++] = pick;
        }

        Arrays.sort(this.preferred, 0, count);
        return count;
    }

    private void rescore(LocalPlayer player, Look look) {
        Vec3 eye = player.getEyePosition();
        float yaw = player.getYRot();
        // the Distance slider also caps how far away a wall may be picked
        int range = Math.min(look.scanRange, Math.max(6, look.distance + 4));
        float pitch = player.getXRot();

        for (int i = 0; i < this.scores.length; i++) {
            this.scores[i] = CanvasScore.score(this.canvases.get(i), eye.x, eye.y, eye.z, yaw, pitch, this.visibility.fraction(i), range);
        }
    }

    public List<Canvas> canvases() {
        return this.canvases;
    }

    public int[] scores() {
        return this.scores;
    }

    public int found() {
        return this.canvases.size();
    }

    public void inUse(Canvas c) {
        this.inUse = c;
    }

    public boolean belongsTo(Object lvl) {
        return lvl != null && lvl == this.level && this.everSwept;
    }

    public boolean listed(Canvas c) {
        return c != null && this.canvases.indexOf(c) >= 0;
    }

    public boolean valid(Canvas c) {
        if (c == null) {
            return false;
        }

        int i = this.canvases.indexOf(c);
        return i >= 0 && this.scores[i] > 0;
    }

    public void reset() {
        if (this.level != null || this.sweep.running() || this.everSwept || !this.canvases.isEmpty()) {
            this.sweep.reset();
            this.everSwept = false;
            this.canvases = List.of();
            this.scores = new int[0];
            this.samples = new double[0][];
            this.broken = new boolean[0];
            this.potential = new int[0];
            this.visibility.clear();
            this.recheck.use(0);
            this.inUse = null;
            this.level = null;
        }
    }
}

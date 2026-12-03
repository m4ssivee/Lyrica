package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.scene.SkyPlace;
import io.github.m4ssivee.lyrica.core.scene.StageSpot;
import io.github.m4ssivee.lyrica.core.settings.Look;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
final class SkyProbe {
    private static final double DOWN_TO = 24.0;
    private static final double UP_TO = 24.0;
    private static final long STALE_MS = 1000L;
    private static final float STALE_YAW = 30.0F;
    private static final SkyProbe INSTANCE = new SkyProbe();
    private static final boolean DEV = Boolean.getBoolean("lyrica.dev");
    private float distance = -1.0F;
    private int wantedFor = -1;
    private boolean closerFor;
    private SkyPlace.Column column = SkyPlace.Column.OPEN;
    private float shrink = 1.0F;
    private boolean shrunk;
    private float yawFor;
    private int rows = 1;
    private double xFor;
    private double yFor;
    private double zFor;
    private static final double STALE_MOVE = 1.5;
    /** Ceiling above each placed line (by identity), so stacked old lines never rise through it. */
    private final java.util.Map<StageSpot.Spot, Double> ceilings = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private long tickedMs;
    private Object level;

    static SkyProbe get() {
        return INSTANCE;
    }

    static double halfFov(Minecraft mc) {
        return mc.options.fov().get().intValue() / 2.0;
    }

    void tick(Minecraft mc, Look look, PlaybackView v) {
        ClientLevel lvl = mc.level;
        LocalPlayer p = mc.player;
        Camera cam = Mc.mainCamera();
        if (lvl != null && p != null && cam.isInitialized()) {
            // probe from the camera, so third-person views look where the line goes
            Vec3 eye = Mc.position(cam);
            float yaw = Mc.yaw(cam);
            float pitch = Mc.pitch(cam);
            int wanted = Math.max(1, look.distance);
            int height = ClipMode.minHeight(look.distance, look.heightBlocks);
            int letters = Math.max(v.current() == null ? 0 : v.current().length(), v.next() == null ? 0 : v.next().length());
            float[] cands;
            boolean[] clear;
            double nearest = Double.POSITIVE_INFINITY;
            boolean clearShrunk;
            StageSpot.Spot at = StageSpot.place(eye.x, eye.y, eye.z, yaw, pitch, wanted, height);
            double rx = at.nz();
            double rz = -at.nx();
            double[][] grid = SkyPlace.grid(wanted, wanted, 0.0, letters, look.sizePercent);
            double[] reach = new double[grid.length];
            for (int i = 0; i < grid.length; i++) {
                Vec3 pt = new Vec3(at.x() + rx * grid[i][0], at.y() + grid[i][1], at.z() + rz * grid[i][0]);
                double hit = hitDistance(lvl, p, eye, pt, Fluid.NONE);
                double len = pt.distanceTo(eye);
                reach[i] = hit < Double.MAX_VALUE && hit < len ? hit / Math.max(1.0E-6, len) * wanted : Double.POSITIVE_INFINITY;
                nearest = Math.min(nearest, reach[i]);
            }
            if (look.moveCloser) {
                cands = SkyPlace.candidates(wanted);
                clear = new boolean[cands.length];
                for (int c = 0; c < cands.length; c++) {
                    clear[c] = nearest >= cands[c];
                }
            } else {
                cands = new float[] {wanted};
                clear = new boolean[] {true};
                nearest = Double.POSITIVE_INFINITY;
            }
            clearShrunk = !look.moveCloser || nearest >= SkyPlace.SHRUNK_DISTANCE;
            SkyPlace.Column[] cols = new SkyPlace.Column[cands.length];
            for (int c = 0; c < cands.length; c++) {
                cols[c] = column(lvl, p, eye, yaw, pitch, cands[c], wanted, height);
            }
            float three = Math.min(SkyPlace.SHRUNK_DISTANCE, wanted);
            SkyPlace.Column shrunkCol = column(lvl, p, eye, yaw, pitch, three, wanted, height);
            if (shrunkCol == null || java.util.Arrays.asList(cols).contains(null)) {
                this.reset();
                return;
            }
            SkyPlace.View view = new SkyPlace.View(eye.y, pitch, halfFov(mc));
            int rows = SkyPlace.rows(letters, look.sizePercent);
            SkyPlace.Fit fit = SkyPlace.solve(view, wanted, height, look.sizePercent, rows, cands, clear, nearest, cols, clearShrunk, shrunkCol);
            // one more ray: nothing may stand between the eye and where the line ended up
            for (int tries = 0; tries < cands.length && !fit.shrunk() && blocked(lvl, p, eye, yaw, pitch, fit); tries++) {
                for (int c = 0; c < cands.length; c++) {
                    if (cands[c] == fit.distance()) {
                        clear[c] = false;
                    }
                }
                if (fit.distance() == three) {
                    clearShrunk = false;
                }
                fit = SkyPlace.solve(view, wanted, height, look.sizePercent, rows, cands, clear, 0.0, cols, clearShrunk, shrunkCol);
            }
            SkyPlace.Column col = shrunkCol;
            for (int c = 0; c < cands.length; c++) {
                if (cands[c] == fit.distance()) {
                    col = cols[c];
                }
            }
            this.distance = fit.distance();
            this.column = col;
            this.shrink = fit.shrink();
            this.shrunk = fit.shrunk();
            this.rows = rows;
            this.wantedFor = wanted;
            this.closerFor = look.moveCloser;
            this.yawFor = yaw;
            this.xFor = eye.x;
            this.yFor = eye.y;
            this.zFor = eye.z;
            this.tickedMs = System.currentTimeMillis();
            this.level = lvl;
        } else {
            this.reset();
        }
    }

    /** Floor and ceiling of the space above the spot at distance d, probed from inside that space. */
    private static SkyPlace.Column column(ClientLevel lvl, LocalPlayer p, Vec3 eye, float yaw, float pitch, float d, int wanted, double height) {
        StageSpot.Spot s = StageSpot.place(eye.x, eye.y, eye.z, yaw, pitch, d, height * d / wanted);
        double startY = Math.min(s.y(), eye.y);
        Vec3 start = new Vec3(s.x(), startY, s.z());
        if (!lvl.hasChunkAt(BlockPos.containing(start))) {
            // not loaded yet (just joined or teleported): nothing is known here
            return null;
        }
        if (solid(lvl, start)) {
            start = new Vec3(s.x(), eye.y, s.z());
            if (solid(lvl, start)) {
                // inside a wall: no room at all here
                return new SkyPlace.Column(eye.y, eye.y);
            }
        }
        HitResult down = lvl.clip(new ClipContext(start, start.add(0.0, -DOWN_TO, 0.0), Block.COLLIDER, Fluid.ANY, p));
        HitResult up = lvl.clip(new ClipContext(start, start.add(0.0, UP_TO, 0.0), Block.COLLIDER, Fluid.NONE, p));
        return new SkyPlace.Column(
            down.getType() == Type.MISS ? Double.NaN : down.getLocation().y,
            up.getType() == Type.MISS ? Double.NaN : up.getLocation().y
        );
    }

    private static boolean solid(ClientLevel lvl, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return !lvl.getBlockState(pos).getCollisionShape(lvl, pos).isEmpty();
    }

    private static boolean blocked(ClientLevel lvl, LocalPlayer p, Vec3 eye, float yaw, float pitch, SkyPlace.Fit fit) {
        StageSpot.Spot s = StageSpot.place(eye.x, eye.y, eye.z, yaw, pitch, fit.distance(), 0.0);
        Vec3 to = new Vec3(s.x(), fit.y(), s.z());
        HitResult hit = lvl.clip(new ClipContext(eye, to, Block.COLLIDER, Fluid.NONE, p));
        return hit.getType() != Type.MISS && hit.getLocation().distanceTo(eye) < to.distanceTo(eye) - 0.5;
    }

    private static double hitDistance(ClientLevel lvl, LocalPlayer p, Vec3 from, Vec3 to, Fluid fluid) {
        HitResult hit = lvl.clip(new ClipContext(from, to, Block.COLLIDER, fluid, p));
        return hit.getType() != Type.MISS && !(hit instanceof BlockHitResult b && b.getDirection() == Direction.UP)
            ? hit.getLocation().distanceTo(from)
            : Double.MAX_VALUE;
    }

    void reset() {
        this.distance = -1.0F;
        this.column = SkyPlace.Column.OPEN;
        this.shrink = 1.0F;
        this.shrunk = false;
        this.level = null;
    }

    StageSpot.Spot place(double eyeX, double eyeY, double eyeZ, float yaw, float pitch, Look look, int height) {
        int wanted = Math.max(1, look.distance);
        boolean fresh = this.fresh(eyeX, eyeY, eyeZ, yaw, look, wanted);
        if (!fresh) {
            // turned or moved since the last tick (or a teleport): probe again now instead of guessing
            Minecraft mc = Minecraft.getInstance();
            io.github.m4ssivee.lyrica.client.Session session = io.github.m4ssivee.lyrica.client.Session.get();
            if (mc.level != null && session != null) {
                this.tick(mc, look, session.view());
                fresh = this.fresh(eyeX, eyeY, eyeZ, yaw, look, wanted);
            }
        }

        float d = fresh ? this.distance : wanted;
        float shrinkNow = fresh ? this.shrink : 1.0F;
        float scale = SkyPlace.scale(d, wanted) * shrinkNow;
        StageSpot.Spot s = StageSpot.place(eyeX, eyeY, eyeZ, yaw, pitch, d, height * SkyPlace.scale(d, wanted));
        // unknown surroundings (chunks still loading): at least not deep under the player's feet
        double y = Math.max(s.y(), eyeY - 1.0);
        if (fresh) {
            SkyPlace.View view = new SkyPlace.View(eyeY, pitch, halfFov(Minecraft.getInstance()));
            y = SkyPlace.settle(view, d, wanted, height, look.sizePercent, this.rows, shrinkNow, this.column, this.shrunk);
        }
        if (DEV) {
            LoggerFactory.getLogger("lyrica")
                .info(
                    "Sky: line at {} {} {} ({} blocks of {}, x{}, floor {}, ceiling {}, eye {} {} {})",
                    String.format("%.1f", s.x()),
                    String.format("%.1f", y),
                    String.format("%.1f", s.z()),
                    String.format("%.1f", d),
                    wanted,
                    String.format("%.2f", shrinkNow),
                    fresh ? String.format("%.1f", this.column.floor()) : "?",
                    fresh ? String.format("%.1f", this.column.ceil()) : "?",
                    String.format("%.1f", eyeX),
                    String.format("%.1f", eyeY),
                    String.format("%.1f", eyeZ)
                );
        }

        StageSpot.Spot out = s.at(y, scale);
        if (fresh) {
            this.ceilings.put(out, this.column.ceil());
        }

        return out;
    }

    /** The ceiling above a placed line, or NaN (open sky or unknown). */
    double ceilingOf(StageSpot.Spot spot) {
        Double c = spot == null ? null : this.ceilings.get(spot);
        return c == null ? Double.NaN : c;
    }

    private boolean fresh(double eyeX, double eyeY, double eyeZ, float yaw, Look look, int wanted) {
        double dx = eyeX - this.xFor;
        double dy = eyeY - this.yFor;
        double dz = eyeZ - this.zFor;
        return this.distance > 0.0F
            && this.wantedFor == wanted
            && this.closerFor == look.moveCloser
            && this.level == Minecraft.getInstance().level
            && Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - this.yawFor)) < STALE_YAW
            && dx * dx + dy * dy + dz * dz < STALE_MOVE * STALE_MOVE
            && System.currentTimeMillis() - this.tickedMs < STALE_MS;
    }
}

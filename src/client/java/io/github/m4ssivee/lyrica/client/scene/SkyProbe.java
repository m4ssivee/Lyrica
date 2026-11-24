package io.github.m4ssivee.lyrica.client.scene;

import io.github.m4ssivee.lyrica.client.clip.ClipMode;
import io.github.m4ssivee.lyrica.core.play.PlaybackView;
import io.github.m4ssivee.lyrica.core.scene.SkyPlace;
import io.github.m4ssivee.lyrica.core.scene.StageSpot;
import io.github.m4ssivee.lyrica.core.settings.Look;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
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
    private static final double DOWN_FROM = 10.0;
    private static final double DOWN_TO = 24.0;
    private static final long STALE_MS = 1000L;
    private static final SkyProbe INSTANCE = new SkyProbe();
    private static final boolean DEV = Boolean.getBoolean("lyrica.dev");
    private float distance = -1.0F;
    private int wantedFor = -1;
    private boolean closerFor;
    private double groundY = Double.NaN;
    private long tickedMs;
    private Object level;

    static SkyProbe get() {
        return INSTANCE;
    }

    void tick(Minecraft mc, Look look, PlaybackView v) {
        ClientLevel lvl = mc.level;
        LocalPlayer p = mc.player;
        if (lvl != null && p != null) {
            Vec3 eye = p.getEyePosition();
            float yaw = p.getYRot();
            float pitch = p.getXRot();
            int wanted = Math.max(1, look.distance);
            int height = ClipMode.minHeight(look.distance, look.heightBlocks);
            int letters = Math.max(v.current() == null ? 0 : v.current().length(), v.next() == null ? 0 : v.next().length());
            float d = wanted;
            if (look.moveCloser) {
                // 9 rays to the line's rectangle at the wanted distance; nearer rectangles lie on the same rays.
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
                }

                d = SkyPlace.choose(wanted, true, reach);
            }

            StageSpot.Spot spot = StageSpot.place(eye.x, eye.y, eye.z, yaw, pitch, d, height * d / wanted);
            Vec3 top = new Vec3(spot.x(), spot.y() + 10.0, spot.z());
            HitResult down = lvl.clip(new ClipContext(top, new Vec3(spot.x(), spot.y() - 24.0, spot.z()), Block.COLLIDER, Fluid.ANY, p));
            this.groundY = down.getType() == Type.MISS ? Double.NaN : down.getLocation().y;
            this.distance = d;
            this.wantedFor = wanted;
            this.closerFor = look.moveCloser;
            this.tickedMs = System.currentTimeMillis();
            this.level = lvl;
        } else {
            this.reset();
        }
    }

    private static double hitDistance(ClientLevel lvl, LocalPlayer p, Vec3 from, Vec3 to, Fluid fluid) {
        HitResult hit = lvl.clip(new ClipContext(from, to, Block.COLLIDER, fluid, p));
        return hit.getType() != Type.MISS && !(hit instanceof BlockHitResult b && b.getDirection() == Direction.UP)
            ? hit.getLocation().distanceTo(from)
            : Double.MAX_VALUE;
    }

    void reset() {
        this.distance = -1.0F;
        this.groundY = Double.NaN;
        this.level = null;
    }

    StageSpot.Spot place(double eyeX, double eyeY, double eyeZ, float yaw, float pitch, Look look, int height) {
        int wanted = Math.max(1, look.distance);
        boolean fresh = this.distance > 0.0F
            && this.wantedFor == wanted
            && this.closerFor == look.moveCloser
            && this.level == Minecraft.getInstance().level
            && System.currentTimeMillis() - this.tickedMs < 1000L;
        float d = fresh ? this.distance : wanted;
        float scale = SkyPlace.scale(d, wanted);
        StageSpot.Spot s = StageSpot.place(eyeX, eyeY, eyeZ, yaw, pitch, d, height * scale);
        double y = fresh ? SkyPlace.raise(s.y(), SkyPlace.bottomBelow(d, look.sizePercent), this.groundY) : s.y();
        if (DEV) {
            LoggerFactory.getLogger("lyrica")
                .info(
                    "Sky: line at {} {} {} ({} blocks of {}, ground {}, eye {} {} {})",
                    String.format("%.1f", s.x()),
                    String.format("%.1f", y),
                    String.format("%.1f", s.z()),
                    String.format("%.1f", d),
                    wanted,
                    fresh ? String.format("%.1f", this.groundY) : "?",
                    String.format("%.1f", eyeX),
                    String.format("%.1f", eyeY),
                    String.format("%.1f", eyeZ)
                );
        }

        return s.at(y, scale);
    }
}

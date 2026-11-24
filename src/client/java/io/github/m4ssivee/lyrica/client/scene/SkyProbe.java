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
            StageSpot.Spot far = StageSpot.place(eye.x, eye.y, eye.z, yaw, pitch, wanted + 2, height);
            double dx = far.x() - eye.x;
            double dy = far.y() - eye.y;
            double dz = far.z() - eye.z;
            double reach = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double free = hitDistance(lvl, p, eye, new Vec3(far.x(), far.y(), far.z()), Fluid.NONE);
            float d = SkyPlace.distance(wanted, look.moveCloser, free * (wanted + 2) / Math.max(1.0E-6, reach));
            StageSpot.Spot at = StageSpot.place(eye.x, eye.y, eye.z, yaw, pitch, d, height * d / wanted);
            int letters = Math.max(v.current() == null ? 0 : v.current().length(), v.next() == null ? 0 : v.next().length());
            double half = SkyPlace.halfWidth(letters, d, look.sizePercent);
            double rx = at.nz();
            double rz = -at.nx();

            for (int side = -1; side <= 1; side += 2) {
                Vec3 end = new Vec3(at.x() + rx * half * side, at.y(), at.z() + rz * half * side);
                double hit = hitDistance(lvl, p, eye, end, Fluid.NONE);
                if (hit < Double.MAX_VALUE) {
                    double ex = end.x - eye.x;
                    double ey = end.y - eye.y;
                    double ez = end.z - eye.z;
                    double len = Math.sqrt(ex * ex + ey * ey + ez * ez);
                    d = Math.min(d, SkyPlace.distance(wanted, look.moveCloser, hit / Math.max(1.0E-6, len) * d));
                }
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

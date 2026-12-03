package io.github.m4ssivee.lyrica.client.compat.world;

//? if <1.21.9 {
/*import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/^* Before 1.21.9: the fields of the game's {@code CameraRenderState} that the scenes read, taken from the camera. ^/
@Environment(EnvType.CLIENT)
public final class CameraRenderState {
    public final boolean initialized;
    public final Vec3 pos;
    public final BlockPos blockPos;
    public final Quaternionf orientation;

    private CameraRenderState(Camera camera) {
        this.initialized = camera.isInitialized();
        this.pos = camera.getPosition();
        this.blockPos = camera.getBlockPosition();
        this.orientation = new Quaternionf(camera.rotation());
    }

    public static CameraRenderState of(Camera camera) {
        return new CameraRenderState(camera);
    }
}
*///?}

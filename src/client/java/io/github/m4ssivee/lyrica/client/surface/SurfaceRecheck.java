package io.github.m4ssivee.lyrica.client.surface;

import io.github.m4ssivee.lyrica.core.surface.Canvas;
import io.github.m4ssivee.lyrica.core.surface.Recheck;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;

@Environment(EnvType.CLIENT)
final class SurfaceRecheck {
    private final Recheck recheck = new Recheck();
    private final MutableBlockPos pos = new MutableBlockPos();
    private final int[] at = new int[3];
    int lastReads;

    void use(int canvases) {
        this.recheck.use(canvases);
    }

    boolean tick(ClientLevel level, List<Canvas> canvases, int[] scores, int inUse, boolean skipSeeThrough, boolean[] broken) {
        this.lastReads = 0;
        boolean any = false;
        if (inUse >= 0) {
            Canvas c = canvases.get(inUse);

            for (int f : this.recheck.inUseFaces(inUse, c.area())) {
                if (!this.face(level, c, f, skipSeeThrough)) {
                    any = broken[inUse] = true;
                    break;
                }
            }
        }

        for (int i : this.recheck.othersThisTick(scores, inUse, 3)) {
            Canvas c = canvases.get(i);
            int n = Math.min(Recheck.otherFaces(400 - this.lastReads), c.area());

            for (int k = 0; k < n; k++) {
                if (!this.face(level, c, this.recheck.nextFace(i, c.area()), skipSeeThrough)) {
                    any = broken[i] = true;
                    break;
                }
            }
        }

        return any;
    }

    private boolean face(ClientLevel level, Canvas c, int f, boolean skip) {
        Recheck.block(c, f, this.at);
        this.pos.set(this.at[0], this.at[1], this.at[2]);
        this.lastReads += 2;
        if (BlockKind.of(level, this.pos, level.getBlockState(this.pos), skip) != 1) {
            return false;
        }

        this.pos.move(c.side().nx(), c.side().ny(), c.side().nz());
        return BlockKind.of(level, this.pos, level.getBlockState(this.pos), skip) == 0;
    }
}

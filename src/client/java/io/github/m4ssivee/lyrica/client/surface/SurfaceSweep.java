package io.github.m4ssivee.lyrica.client.surface;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.core.settings.Look;
import io.github.m4ssivee.lyrica.core.surface.Canvas;
import io.github.m4ssivee.lyrica.core.surface.CanvasFinder;
import io.github.m4ssivee.lyrica.core.surface.FaceGrid;
import io.github.m4ssivee.lyrica.core.surface.FaceGrids;
import io.github.m4ssivee.lyrica.core.surface.SweepPlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

@Environment(EnvType.CLIENT)
final class SurfaceSweep {
    private static final int BUILD_CELLS_PER_TICK = 16384;
    private static final int FINDER_CELLS_PER_TICK = 2500;
    private static final long FINDER_NANOS_PER_TICK = 1500000L;
    private final SweepPlan plan = new SweepPlan();
    private final MutableBlockPos pos = new MutableBlockPos();
    private SurfaceSweep.Phase phase = SurfaceSweep.Phase.IDLE;
    private byte[] kinds = new byte[0];
    private int[] colors = new int[0];
    private FaceGrids.Builder builder;
    private List<FaceGrid> grids = List.of();
    private int gridCursor;
    private final List<Canvas> found = new ArrayList<>();
    private boolean skipSeeThrough;
    private boolean walls;
    private boolean floors;
    private boolean ceilings;
    private int minW;
    private int minH;
    private LevelChunk chunk;
    private int chunkX = Integer.MIN_VALUE;
    private int chunkZ;

    boolean running() {
        return this.phase != SurfaceSweep.Phase.IDLE;
    }

    int cells() {
        return this.plan.size();
    }

    void start(BlockPos feet, Look look) {
        this.skipSeeThrough = look.skipSeeThrough;
        this.walls = look.writeWalls;
        this.floors = look.writeFloors;
        this.ceilings = look.writeCeilings;
        this.minW = look.minCanvasW;
        this.minH = look.minCanvasH;
        this.plan.start(feet.getX(), feet.getY(), feet.getZ(), look.scanRange);
        if (this.kinds.length != this.plan.size()) {
            this.kinds = new byte[this.plan.size()];
            this.colors = new int[this.plan.size()];
        }

        this.builder = null;
        this.grids = List.of();
        this.found.clear();
        this.phase = SurfaceSweep.Phase.READ;
        this.chunk = null;
        this.chunkX = Integer.MIN_VALUE;
    }

    List<Canvas> tick(ClientLevel lvl, int maxReads) {
        switch (this.phase) {
            case IDLE:
            default:
                break;
            case READ:
                this.read(lvl, maxReads);
                break;
            case BUILD:
                if (this.builder.step(16384)) {
                    this.grids = this.builder.grids();
                    this.builder = null;
                    this.gridCursor = 0;
                    this.phase = SurfaceSweep.Phase.FIND;
                }
                break;
            case FIND:
                if (this.find()) {
                    List<Canvas> out = List.copyOf(this.found);
                    this.found.clear();
                    this.grids = List.of();
                    this.phase = SurfaceSweep.Phase.IDLE;
                    return out;
                }
        }

        return null;
    }

    private void read(ClientLevel lvl, int maxReads) {
        this.plan.beginTick(maxReads);

        while (this.plan.canVisit()) {
            int i = this.plan.cursor();
            int x = this.plan.x(i);
            int y = this.plan.y(i);
            int z = this.plan.z(i);
            this.colors[i] = 0;
            if (y < Mc.minY(lvl) || !this.loaded(lvl, x >> 4, z >> 4)) {
                this.kinds[i] = 2;
                this.plan.visited(false);
            } else if (y <= Mc.maxY(lvl) && !this.chunk.getSection(lvl.getSectionIndex(y)).hasOnlyAir()) {
                BlockState state = this.chunk.getBlockState(this.pos.set(x, y, z));
                this.kinds[i] = BlockKind.of(lvl, this.pos, state, this.skipSeeThrough);
                if (this.kinds[i] == 1) {
                    this.colors[i] = state.getMapColor(lvl, this.pos).col;
                }

                this.plan.visited(true);
            } else {
                this.kinds[i] = 0;
                this.plan.visited(false);
            }
        }

        if (this.plan.done()) {
            this.coverHanging(lvl);
            this.builder = new FaceGrids.Builder(this.kinds, this.colors, this.plan, this.walls, this.floors, this.ceilings, this.minW * this.minH);
            this.phase = SurfaceSweep.Phase.BUILD;
        }
    }

    private void coverHanging(ClientLevel lvl) {
        int ox = this.plan.ox();
        int oy = this.plan.oy();
        int oz = this.plan.oz();
        AABB box = new AABB(ox, oy, oz, ox + this.plan.sx(), oy + this.plan.sy(), oz + this.plan.sz());

        for (HangingEntity e : lvl.getEntitiesOfClass(HangingEntity.class, box)) {
            AABB b = e.getBoundingBox().deflate(1.0E-4);

            for (int x = (int)Math.floor(b.minX); x <= (int)Math.floor(b.maxX); x++) {
                for (int y = (int)Math.floor(b.minY); y <= (int)Math.floor(b.maxY); y++) {
                    for (int z = (int)Math.floor(b.minZ); z <= (int)Math.floor(b.maxZ); z++) {
                        int i = this.plan.index(x, y, z);
                        if (i >= 0 && this.kinds[i] == 0) {
                            this.kinds[i] = 2;
                        }
                    }
                }
            }
        }
    }

    private boolean loaded(ClientLevel lvl, int cx, int cz) {
        if (cx != this.chunkX || cz != this.chunkZ) {
            this.chunkX = cx;
            this.chunkZ = cz;
            this.chunk = lvl.hasChunk(cx, cz) ? lvl.getChunk(cx, cz) : null;
        }

        return this.chunk != null;
    }

    private boolean find() {
        int cells = 0;
        long t0 = System.nanoTime();

        while (this.gridCursor < this.grids.size()) {
            FaceGrid g = this.grids.get(this.gridCursor);
            int size = g.width() * g.height();
            if (cells > 0 && (cells + size > 2500 || System.nanoTime() - t0 > 1500000L)) {
                break;
            }

            this.gridCursor++;
            cells += size;
            this.found.addAll(CanvasFinder.find(g, this.minW, this.minH));
        }

        return this.gridCursor >= this.grids.size();
    }

    void reset() {
        this.phase = SurfaceSweep.Phase.IDLE;
        this.kinds = new byte[0];
        this.colors = new int[0];
        this.builder = null;
        this.grids = List.of();
        this.found.clear();
        this.chunk = null;
        this.chunkX = Integer.MIN_VALUE;
    }

    @Environment(EnvType.CLIENT)
    private enum Phase {
        IDLE,
        READ,
        BUILD,
        FIND;
    }
}

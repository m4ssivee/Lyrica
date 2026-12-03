package io.github.m4ssivee.lyrica.client.surface;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import io.github.m4ssivee.lyrica.core.surface.FaceGrids;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

@Environment(EnvType.CLIENT)
final class BlockKind {
    private BlockKind() {
    }

    static byte of(BlockGetter level, BlockPos pos, BlockState state, boolean skipSeeThrough) {
        boolean fluid = !state.getFluidState().isEmpty();
        if (state.isAir() && !fluid) {
            return 0;
        }

        boolean outlineEmpty = state.getShape(level, pos).isEmpty();
        boolean collisionEmpty = state.getCollisionShape(level, pos).isEmpty();
        boolean fullCube = !collisionEmpty && state.getRenderShape() == RenderShape.MODEL && state.isCollisionShapeFullBlock(level, pos);
        return FaceGrids.classify(collisionEmpty, outlineEmpty, fluid, fullCube, fullCube && Mc.solidRender(state, level, pos), skipSeeThrough);
    }
}

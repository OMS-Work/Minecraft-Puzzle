package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** Commonly used NeoForge BlockState extension surface; mods call these on BlockState directly. */
public interface IBlockStateExtension {
    default int getLightEmission(BlockGetter level, BlockPos pos) {
        return ((BlockState) this).getLightEmission();
    }

    default boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState neighborState, Direction direction) {
        return false;
    }

    default boolean supportsExternalFaceHiding() {
        return false;
    }

    default boolean shouldDisplayFluidOverlay(BlockAndTintGetter level, BlockPos pos, FluidState fluidState) {
        return false;
    }

    default boolean shouldHideAdjacentFluidFace(Direction direction, FluidState fluidState) {
        return false;
    }
}

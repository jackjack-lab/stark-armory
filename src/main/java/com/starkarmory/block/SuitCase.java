package com.starkarmory.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** A block of the Hall of Armor that shows one suit: the slim case, or the big one for mechs. */
public interface SuitCase {
    /** Where the suit stands: the block that holds it. */
    BlockPos basePos(BlockState state, BlockPos pos);

    Direction front(BlockState state);

    /** Three blocks per side, for mechs only. */
    boolean big();

    static float yaw(BlockState state) {
        return state.getBlock() instanceof SuitCase suitCase ? suitCase.front(state).toYRot() : 0.0F;
    }
}

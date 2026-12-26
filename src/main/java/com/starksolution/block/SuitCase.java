package com.starksolution.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A block of the Hall of Armor that shows a suit: the slim case, the big one for mechs, a seat of the carousel. */
public interface SuitCase {
    /** Where the suit stands: the block that holds it. Null for a part of a machine that is not whole. */
    @javax.annotation.Nullable
    BlockPos basePos(Level level, BlockState state, BlockPos pos);

    Direction front(BlockState state);

    /** Three blocks per side, for mechs only. */
    boolean big();

    /** Other cases that count as side by side with this one. */
    default java.util.List<BlockPos> together(Level level, BlockState state, BlockPos base) {
        return java.util.List.of();
    }

    /** Where the feet of the suit are now. */
    default Vec3 feet(Level level, BlockState state, BlockPos base) {
        return new Vec3(base.getX() + 0.5, base.getY() + 0.0625, base.getZ() + 0.5);
    }

    default float yaw(Level level, BlockState state, BlockPos base) {
        return this.front(state).toYRot();
    }

    static Vec3 feet(Level level, BlockPos base) {
        BlockState state = level.getBlockState(base);
        return state.getBlock() instanceof SuitCase suitCase ? suitCase.feet(level, state, base) : Vec3.atBottomCenterOf(base);
    }

    static float yaw(Level level, BlockPos base) {
        BlockState state = level.getBlockState(base);
        return state.getBlock() instanceof SuitCase suitCase ? suitCase.yaw(level, state, base) : 0.0F;
    }

    static float yaw(BlockState state) {
        return state.getBlock() instanceof SuitCase suitCase ? suitCase.front(state).toYRot() : 0.0F;
    }
}

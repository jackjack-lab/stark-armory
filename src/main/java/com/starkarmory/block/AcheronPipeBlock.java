package com.starkarmory.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A pipe or a bundle of cables, as wide as it is told. */
public class AcheronPipeBlock extends RotatedPillarBlock {
    private final VoxelShape x;
    private final VoxelShape y;
    private final VoxelShape z;

    public AcheronPipeBlock(int width, Properties properties) {
        super(properties);
        double a = 8.0 - width / 2.0;
        double b = 8.0 + width / 2.0;
        this.x = box(0.0, a, a, 16.0, b, b);
        this.y = box(a, 0.0, a, b, 16.0, b);
        this.z = box(a, a, 0.0, b, b, 16.0);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> this.x;
            case Y -> this.y;
            case Z -> this.z;
        };
    }
}

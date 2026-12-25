package com.starkarmory.block;

import com.starkarmory.acheron.AcheronMob;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Red beams across a passage: they burn, and whoever touches them is no secret any more. */
public class AcheronLaserBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final double HEARD = 40.0;
    private static final VoxelShape ALONG_X = box(0.0, 0.0, 7.0, 16.0, 16.0, 9.0);
    private static final VoxelShape ALONG_Z = box(7.0, 0.0, 0.0, 9.0, 16.0, 16.0);

    public AcheronLaserBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(AXIS, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !state.getValue(LIT) || !(entity instanceof LivingEntity victim) || entity instanceof AcheronMob || !victim.isAlive()) {
            return;
        }

        AABB beams = this.getShape(state, level, pos, CollisionContext.empty()).bounds().move(pos);
        if (!victim.getBoundingBox().intersects(beams) || victim instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
        }

        if (victim.hurt(level.damageSources().inFire(), 4.0F)) {
            level.getEntitiesOfClass(AcheronMob.class, new AABB(pos).inflate(HEARD), AcheronMob::isAlive).stream().min(Comparator.comparingDouble(mob -> mob.distanceToSqr(victim))).ifPresent(mob -> mob.alarm(victim));
        }
    }
}

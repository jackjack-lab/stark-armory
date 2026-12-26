package com.starksolution.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** The armour of a vault. While it is sealed nothing takes it apart; the console breaks the seal when its boss falls. */
public class AcheronVaultBlock extends Block {
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");
    private static final float NEVER = 3600000.0F;

    public AcheronVaultBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(SEALED, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(SEALED);
    }

    /** What is left of this block once the vault is open. */
    public BlockState unsealed(BlockState state) {
        return state.setValue(SEALED, false);
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(SEALED) ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getValue(SEALED) ? NEVER : super.getExplosionResistance(state, level, pos, explosion);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return !state.getValue(SEALED) && super.canEntityDestroy(state, level, pos, entity);
    }
}

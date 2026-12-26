package com.starksolution.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Violet; red while the console of its base has an alarm on. */
public class AcheronLampBlock extends Block {
    public static final BooleanProperty ALARM = BooleanProperty.create("alarm");

    public AcheronLampBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ALARM, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(ALARM);
    }
}

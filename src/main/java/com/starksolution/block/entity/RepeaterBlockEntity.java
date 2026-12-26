package com.starksolution.block.entity;

import com.starksolution.block.RepeaterBlock;
import com.starksolution.energy.WirelessGrid;
import com.starksolution.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Carries the energy of a reactor further. It holds none and lights up while one reaches it. */
public class RepeaterBlockEntity extends StarkBlockEntity {
    private long touched = Long.MIN_VALUE / 2;

    public RepeaterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REPEATER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RepeaterBlockEntity repeater) {
        boolean lit = repeater.linked();
        if (level.getGameTime() % 10L == 0L && state.getValue(RepeaterBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(RepeaterBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    public void touch() {
        this.touched = this.level.getGameTime();
    }

    public boolean linked() {
        return this.level != null && this.level.getGameTime() - this.touched <= WirelessGrid.INTERVAL + 5;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!this.level.isClientSide) {
            WirelessGrid.of(this.level).repeaters().add(this);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide) {
            WirelessGrid.of(this.level).repeaters().remove(this);
        }

        super.setRemoved();
    }
}

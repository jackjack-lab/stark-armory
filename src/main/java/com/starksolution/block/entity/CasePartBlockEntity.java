package com.starksolution.block.entity;

import com.starksolution.block.SuitCase;
import com.starksolution.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The outside of a big case: energy pushed into it reaches the block that holds the suit. */
public class CasePartBlockEntity extends BlockEntity {
    public CasePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CASE_PART.get(), pos, state);
    }

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY && this.level != null && this.getBlockState().getBlock() instanceof SuitCase suitCase) {
            BlockPos base = suitCase.basePos(this.level, this.getBlockState(), this.worldPosition);
            if (base != null && this.level.isLoaded(base) && this.level.getBlockEntity(base) instanceof HallOfArmorBlockEntity hall) {
                return hall.getCapability(capability, side);
            }
        }

        return super.getCapability(capability, side);
    }
}

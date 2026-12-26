package com.starksolution.energy;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class SuitEnergyStorage implements IEnergyStorage, ICapabilityProvider {
    private final ItemStack stack;
    private final LazyOptional<IEnergyStorage> optional = LazyOptional.of(() -> this);

    public SuitEnergyStorage(ItemStack stack) {
        this.stack = stack;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return SuitEnergy.receive(this.stack, maxReceive, simulate);
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return SuitEnergy.extract(this.stack, maxExtract, simulate);
    }

    @Override
    public int getEnergyStored() {
        return SuitEnergy.get(this.stack);
    }

    @Override
    public int getMaxEnergyStored() {
        return SuitEnergy.capacity(this.stack);
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return true;
    }

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return ForgeCapabilities.ENERGY.orEmpty(cap, this.optional);
    }
}

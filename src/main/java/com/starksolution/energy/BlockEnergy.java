package com.starksolution.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.EnergyStorage;

public class BlockEnergy extends EnergyStorage {
    private final Runnable onChange;

    public BlockEnergy(int capacity, int maxReceive, int maxExtract, Runnable onChange) {
        super(capacity, maxReceive, maxExtract);
        this.onChange = onChange;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int received = super.receiveEnergy(maxReceive, simulate);
        if (received > 0 && !simulate) {
            this.onChange.run();
        }

        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        int extracted = super.extractEnergy(maxExtract, simulate);
        if (extracted > 0 && !simulate) {
            this.onChange.run();
        }

        return extracted;
    }

    public int add(int amount) {
        int added = Math.max(0, Math.min(this.capacity - this.energy, amount));
        if (added > 0) {
            this.energy += added;
            this.onChange.run();
        }

        return added;
    }

    public int take(int amount) {
        int taken = Math.max(0, Math.min(this.energy, amount));
        if (taken > 0) {
            this.energy -= taken;
            this.onChange.run();
        }

        return taken;
    }

    public void set(int value) {
        this.energy = Math.max(0, Math.min(this.capacity, value));
        this.onChange.run();
    }

    public float ratio() {
        return this.capacity == 0 ? 0.0F : (float)this.energy / this.capacity;
    }

    public void pushToNeighbours(Level level, BlockPos pos, int max) {
        for (Direction direction : Direction.values()) {
            if (this.energy <= 0) {
                return;
            }

            BlockEntity neighbour = level.getBlockEntity(pos.relative(direction));
            if (neighbour != null) {
                neighbour.getCapability(ForgeCapabilities.ENERGY, direction.getOpposite()).ifPresent(target -> {
                    if (target.canReceive()) {
                        int accepted = target.receiveEnergy(Math.min(max, this.energy), false);
                        if (accepted > 0) {
                            this.take(accepted);
                        }
                    }
                });
            }
        }
    }
}

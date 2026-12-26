package com.starksolution.block.entity;

import com.starksolution.energy.BlockEnergy;
import com.starksolution.energy.WirelessGrid;
import com.starksolution.energy.WirelessReceiver;
import com.starksolution.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The energy the bench keeps for the next prototype; the screen reads the copy on the client. */
public class PrototypeBenchBlockEntity extends StarkBlockEntity implements WirelessReceiver {
    private final BlockEnergy energy = new BlockEnergy(50000, 4000, 0, this::sync);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> this.energy);

    public PrototypeBenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PROTOTYPE_BENCH.get(), pos, state);
    }

    public BlockEnergy energy() {
        return this.energy;
    }

    @Override
    public int receiveWireless(int amount) {
        return this.energy.add(amount);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        WirelessGrid.join(this.level, this);
    }

    @Override
    public void setRemoved() {
        WirelessGrid.leave(this.level, this);
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Energy", this.energy.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Energy")) {
            this.energy.deserializeNBT(tag.get("Energy"));
        }
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        tag.put("Energy", this.energy.serializeNBT());
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.energy.deserializeNBT(tag.get("Energy"));
    }

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ENERGY ? this.energyCapability.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCapability.invalidate();
    }
}

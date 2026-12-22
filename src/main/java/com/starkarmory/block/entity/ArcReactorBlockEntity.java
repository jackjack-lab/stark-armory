package com.starkarmory.block.entity;

import com.starkarmory.block.ArcReactorBlock;
import com.starkarmory.block.ReactorTier;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.energy.BlockEnergy;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModBlockEntities;
import com.starkarmory.registry.ModItems;
import com.starkarmory.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ArcReactorBlockEntity extends StarkBlockEntity implements DropsContents {
    public static final int CAPACITY = 400000;
    private static final int PUSH_PER_SIDE = 4000;
    private static final int CHARGE_RATE = 4000;
    private static final int WEARER_CHARGE = 5000;
    private final BlockEnergy energy = new BlockEnergy(400000, 0, 8000, this::setChanged);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> this.energy);
    private ItemStack charging = ItemStack.EMPTY;

    public ArcReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARC_REACTOR.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcReactorBlockEntity reactor) {
        reactor.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        this.energy.add(output(state));
        this.energy.pushToNeighbours(level, pos, 4000);
        if (!this.charging.isEmpty()) {
            int moved = SuitEnergy.receive(this.charging, Math.min(4000, this.energy.getEnergyStored()), false);
            if (moved > 0) {
                this.energy.take(moved);
            }
        }

        if (level.getGameTime() % 10L == 0L) {
            this.chargeWearers(level, pos);
        }
    }

    public static int output(BlockState state) {
        return state.getValue(ArcReactorBlock.TIER) == ReactorTier.NEW_ELEMENT
            ? CommonConfig.ARC_REACTOR_NEW_ELEMENT_OUTPUT.get()
            : CommonConfig.ARC_REACTOR_PALLADIUM_OUTPUT.get();
    }

    private void chargeWearers(Level level, BlockPos pos) {
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(2.5))) {
            ItemStack chest = SuitEnergy.reactor(player);
            if (!chest.isEmpty() && this.energy.getEnergyStored() > 0) {
                int moved = SuitEnergy.receive(chest, Math.min(5000, this.energy.getEnergyStored()), false);
                if (moved > 0) {
                    this.energy.take(moved);
                }
            }
        }
    }

    public InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        BlockState state = this.getBlockState();
        if (held.is(ModItems.NEW_ELEMENT.get()) && state.getValue(ArcReactorBlock.TIER) == ReactorTier.PALLADIUM) {
            this.level.setBlock(this.worldPosition, state.setValue(ArcReactorBlock.TIER, ReactorTier.NEW_ELEMENT), 3);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }

            this.level.playSound((Player)null, this.worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 0.8F);
            player.displayClientMessage(Component.translatable("message.starkarmory.reactor_upgraded"), true);
            return InteractionResult.SUCCESS;
        } else if (this.charging.isEmpty() && held.getItem() instanceof SuitArmorItem item && item.getType() == Type.CHESTPLATE) {
            this.charging = held.split(1);
            this.level.playSound((Player)null, this.worldPosition, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.6F, 1.2F);
            this.sync();
            return InteractionResult.SUCCESS;
        } else if (!this.charging.isEmpty() && held.isEmpty()) {
            player.setItemInHand(hand, this.charging);
            this.charging = ItemStack.EMPTY;
            this.sync();
            return InteractionResult.SUCCESS;
        } else {
            player.displayClientMessage(
                Component.translatable("message.starkarmory.reactor_status", output(state), this.energy.getEnergyStored() / 1000, 400), true
            );
            return InteractionResult.SUCCESS;
        }
    }

    public ItemStack charging() {
        return this.charging;
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.charging);
        this.charging = ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Energy", this.energy.serializeNBT());
        if (!this.charging.isEmpty()) {
            tag.put("Charging", this.charging.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Energy")) {
            this.energy.deserializeNBT(tag.get("Energy"));
        }

        this.charging = tag.contains("Charging") ? ItemStack.of(tag.getCompound("Charging")) : ItemStack.EMPTY;
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        if (!this.charging.isEmpty()) {
            tag.put("Charging", this.charging.save(new CompoundTag()));
        }
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.charging = tag.contains("Charging") ? ItemStack.of(tag.getCompound("Charging")) : ItemStack.EMPTY;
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

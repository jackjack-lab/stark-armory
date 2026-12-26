package com.starksolution.block.entity;

import net.minecraft.world.item.crafting.Ingredient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import com.starksolution.energy.WirelessReceiver;
import com.starksolution.energy.WirelessGrid;
import com.starksolution.energy.BlockEnergy;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.menu.RepairStationMenu;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModItems;
import com.starksolution.registry.ModTags;
import com.starksolution.suit.SuitIntegrity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags.Items;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RepairStationBlockEntity extends StarkBlockEntity implements MenuProvider, DropsContents, WirelessReceiver {
    public static final int PIECE = 0;
    public static final int MATERIAL = 1;
    public static final int CAPACITY = 100000;
    public static final int DATA_INTEGRITY = 0;
    public static final int DATA_ENERGY = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_COUNT = 3;
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_REPAIRING = 1;
    public static final int STATUS_NO_ENERGY = 2;
    public static final int STATUS_NO_MATERIAL = 3;
    public static final int STATUS_DONE = 4;
    private static final int FE_PER_POINT = 8;
    private static final int REPAIR_TICKS = 300;
    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            RepairStationBlockEntity.this.setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == 0 ? stack.getItem() instanceof SuitArmorItem : stack.is(ModTags.Items.REPAIR_MATERIALS);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? 1 : 64;
        }
    };
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> this.items);
    private final BlockEnergy energy = new BlockEnergy(100000, 4000, 0, this::setChanged);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> this.energy);
    private int credit;
    private int status;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> RepairStationBlockEntity.integrityPermille(RepairStationBlockEntity.this.items.getStackInSlot(0));
                case 1 -> Math.round(RepairStationBlockEntity.this.energy.ratio() * 1000.0F);
                case 2 -> RepairStationBlockEntity.this.status;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public RepairStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REPAIR_STATION.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RepairStationBlockEntity station) {
        station.status = station.repair();
    }

    private int repair() {
        ItemStack piece = this.items.getStackInSlot(0);
        if (!(piece.getItem() instanceof SuitArmorItem)) {
            return 0;
        }

        int max = SuitIntegrity.max(piece);
        int current = SuitIntegrity.stored(piece);
        if (current >= max) {
            if (SuitIntegrity.isDamaged(piece)) {
                SuitIntegrity.setDamaged(piece, false);
            }

            return 4;
        } else {
            int points = Math.min(Math.max(1, max / 300), max - current);
            if (this.credit < points && !this.buyCredit(max)) {
                return 3;
            }

            points = Math.min(points, this.credit);
            if (this.energy.getEnergyStored() < points * 8) {
                return 2;
            }

            this.energy.take(points * 8);
            this.credit -= points;
            SuitIntegrity.set(piece, current + points);
            if (current + points >= max && SuitIntegrity.isDamaged(piece)) {
                SuitIntegrity.setDamaged(piece, false);
            }

            this.setChanged();
            return 1;
        }
    }

    private boolean buyCredit(int max) {
        ItemStack material = this.items.getStackInSlot(1);
        if (material.isEmpty()) {
            return false;
        }

        this.credit = this.credit + Math.max(1, Math.round(max * value(material)));
        this.items.extractItem(1, 1, false);
        return true;
    }

    /** How many of a material make this piece whole again. */
    public static int needed(ItemStack piece, ItemStack material) {
        int max = SuitIntegrity.max(piece);
        int left = max - SuitIntegrity.stored(piece);
        return left <= 0 ? 0 : Mth.positiveCeilDiv(left, Math.max(1, Math.round(max * value(material))));
    }

    /** What it takes, the best first. */
    public static List<ItemStack> materials() {
        ItemStack[] titanium = Ingredient.of(ModTags.Items.INGOTS_TITANIUM).getItems();
        List<ItemStack> list = new ArrayList<>(List.of(new ItemStack(ModItems.NANITES.get()), new ItemStack(ModItems.ALLOY_PLATE.get())));
        if (titanium.length > 0) {
            list.add(titanium[0].copyWithCount(1));
        }

        list.add(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
        return list;
    }

    /** Share of a piece it mends. */
    public static float value(ItemStack material) {
        if (material.is(ModItems.NANITES.get())) {
            return 0.5F;
        } else if (material.is(ModItems.ALLOY_PLATE.get())) {
            return 0.25F;
        } else if (material.is(ModTags.Items.INGOTS_TITANIUM)) {
            return 0.15F;
        } else {
            return material.is(Items.INGOTS_IRON) ? 0.08F : 0.05F;
        }
    }

    private static int integrityPermille(ItemStack piece) {
        int max = SuitIntegrity.max(piece);
        return max == 0 ? 0 : (int)(1000L * SuitIntegrity.stored(piece) / max);
    }

    public ItemStackHandler items() {
        return this.items;
    }

    public ContainerData data() {
        return this.data;
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RepairStationMenu(id, inventory, this);
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < this.items.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), this.items.getStackInSlot(i));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", this.items.serializeNBT());
        tag.put("Energy", this.energy.serializeNBT());
        tag.putInt("Credit", this.credit);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.items.deserializeNBT(tag.getCompound("Items"));
        if (tag.contains("Energy")) {
            this.energy.deserializeNBT(tag.get("Energy"));
        }

        this.credit = tag.getInt("Credit");
    }

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) {
            return this.energyCapability.cast();
        } else {
            return capability == ForgeCapabilities.ITEM_HANDLER ? this.itemCapability.cast() : super.getCapability(capability, side);
        }
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCapability.invalidate();
        this.itemCapability.invalidate();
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
}

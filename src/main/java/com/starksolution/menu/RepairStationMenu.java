package com.starksolution.menu;

import com.starksolution.block.entity.RepairStationBlockEntity;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class RepairStationMenu extends AbstractContainerMenu {
    /** The four pieces side by side, then the arrow, then the material. */
    public static final int PIECE_X = 17;
    public static final int PIECE_Y = 32;
    public static final int MATERIAL_X = 135;
    public static final int MATERIAL_Y = 32;
    public static final int INVENTORY_Y = 94;
    private static final int MACHINE_SLOTS = RepairStationBlockEntity.SLOTS;
    private final ContainerLevelAccess access;
    private final ContainerData data;

    public RepairStationMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, ContainerLevelAccess.create(inventory.player.level(), buf.readBlockPos()), new ItemStackHandler(RepairStationBlockEntity.SLOTS), new SimpleContainerData(RepairStationBlockEntity.DATA_COUNT));
    }

    public RepairStationMenu(int id, Inventory inventory, RepairStationBlockEntity station) {
        this(id, inventory, ContainerLevelAccess.create(station.getLevel(), station.getBlockPos()), station.items(), station.data());
    }

    private RepairStationMenu(int id, Inventory inventory, ContainerLevelAccess access, IItemHandler items, ContainerData data) {
        super(ModMenus.REPAIR_STATION.get(), id);
        this.access = access;
        this.data = data;
        for (int i = 0; i < RepairStationBlockEntity.PIECES; i++) {
            this.addSlot(new SlotItemHandler(items, RepairStationBlockEntity.PIECE + i, PIECE_X + i * 18, PIECE_Y));
        }

        this.addSlot(new SlotItemHandler(items, RepairStationBlockEntity.MATERIAL, MATERIAL_X, MATERIAL_Y));
        MenuSlots.addPlayerInventory(x$0 -> this.addSlot(x$0), inventory, 8, 94);
        this.addDataSlots(data);
    }

    /** Thousandths of the piece in that slot, -1 if it is empty. */
    public int integrity(int piece) {
        return this.data.get(RepairStationBlockEntity.DATA_INTEGRITY + piece);
    }

    /** The pieces in the station on average, in thousandths, -1 if there are none. */
    public int integrity() {
        int sum = 0;
        int count = 0;
        for (int i = 0; i < RepairStationBlockEntity.PIECES; i++) {
            if (this.integrity(i) >= 0) {
                sum += this.integrity(i);
                count++;
            }
        }

        return count == 0 ? -1 : sum / count;
    }

    public int energy() {
        return this.data.get(RepairStationBlockEntity.DATA_ENERGY);
    }

    public int status() {
        return this.data.get(RepairStationBlockEntity.DATA_STATUS);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, MACHINE_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.REPAIR_STATION.get());
    }
}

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
    public static final int PIECE_X = 56;
    public static final int PIECE_Y = 32;
    public static final int MATERIAL_X = 104;
    public static final int MATERIAL_Y = 32;
    public static final int INVENTORY_Y = 94;
    private static final int MACHINE_SLOTS = 2;
    private final ContainerLevelAccess access;
    private final ContainerData data;

    public RepairStationMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, ContainerLevelAccess.create(inventory.player.level(), buf.readBlockPos()), new ItemStackHandler(2), new SimpleContainerData(3));
    }

    public RepairStationMenu(int id, Inventory inventory, RepairStationBlockEntity station) {
        this(id, inventory, ContainerLevelAccess.create(station.getLevel(), station.getBlockPos()), station.items(), station.data());
    }

    private RepairStationMenu(int id, Inventory inventory, ContainerLevelAccess access, IItemHandler items, ContainerData data) {
        super(ModMenus.REPAIR_STATION.get(), id);
        this.access = access;
        this.data = data;
        this.addSlot(new SlotItemHandler(items, 0, 56, 32));
        this.addSlot(new SlotItemHandler(items, 1, 104, 32));
        MenuSlots.addPlayerInventory(x$0 -> this.addSlot(x$0), inventory, 8, 94);
        this.addDataSlots(data);
    }

    public int integrity() {
        return this.data.get(0);
    }

    public int energy() {
        return this.data.get(1);
    }

    public int status() {
        return this.data.get(2);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(stack, 2, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, 2, false)) {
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

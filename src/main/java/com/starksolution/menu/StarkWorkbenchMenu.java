package com.starksolution.menu;

import com.starksolution.block.entity.StarkWorkbenchBlockEntity;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModMenus;
import com.starksolution.research.ResearchProject;
import com.starksolution.research.ResearchProjects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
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
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class StarkWorkbenchMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 120;
    public static final int INPUT_Y = 100;
    public static final int OUTPUT_X = 212;
    public static final int OUTPUT_Y = 118;
    public static final int INVENTORY_X = 116;
    public static final int INVENTORY_Y = 168;
    private static final int MACHINE_SLOTS = 10;
    private final ContainerLevelAccess access;
    private final ContainerData data;
    private final BlockPos pos;
    private final boolean crude;
    @Nullable
    private final StarkWorkbenchBlockEntity blockEntity;

    public StarkWorkbenchMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), buf.readBoolean(), new ItemStackHandler(10), new SimpleContainerData(3), null);
    }

    public StarkWorkbenchMenu(int id, Inventory inventory, StarkWorkbenchBlockEntity bench) {
        this(id, inventory, bench.getBlockPos(), bench.crude(), bench.items(), bench.data(), bench);
    }

    private StarkWorkbenchMenu(
        int id, Inventory inventory, BlockPos pos, boolean crude, IItemHandler items, ContainerData data, @Nullable StarkWorkbenchBlockEntity blockEntity
    ) {
        super(ModMenus.STARK_WORKBENCH.get(), id);
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.data = data;
        this.pos = pos;
        this.crude = crude;
        this.blockEntity = blockEntity;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new SlotItemHandler(items, row * 3 + col, 120 + col * 18, 100 + row * 18));
            }
        }

        this.addSlot(new SlotItemHandler(items, 9, 212, 118) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });
        MenuSlots.addPlayerInventory(x$0 -> this.addSlot(x$0), inventory, 116, 168);
        this.addDataSlots(data);
    }

    public void handleAction(ServerPlayer player, ResearchProject project, int action) {
        if (this.blockEntity != null) {
            this.blockEntity.handleButton(player, project, action);
        }
    }

    public int progress() {
        return this.data.get(0);
    }

    public int secondsLeft() {
        return this.data.get(1);
    }

    @Nullable
    public ResearchProject activeProject() {
        return ResearchProjects.byIndex(this.data.get(2) - 1);
    }

    public boolean crude() {
        return this.crude;
    }

    public BlockPos pos() {
        return this.pos;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 10) {
            if (!this.moveItemStackTo(stack, 10, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, 9, false)) {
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
        return stillValid(this.access, player, this.crude ? ModBlocks.CRUDE_WORKBENCH.get() : ModBlocks.STARK_WORKBENCH.get());
    }
}

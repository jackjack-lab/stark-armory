package com.starksolution.suit;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.energy.ChestReactor;
import com.starksolution.item.NanoReactorItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.DeliveryManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Loose nanotech pieces do not exist: one that came out of a reactor and ended up somewhere else is a leftover and vanishes, those from
 * before the reactors become one reactor per suit. Chests are looked into when somebody opens them.
 */
@EventBusSubscriber(modid = "starkarmory")
public final class NanoMigration {
    private record Cell(Supplier<ItemStack> get, Consumer<ItemStack> set, boolean takesReactor) {
    }

    private NanoMigration() {
    }

    static void inventory(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        List<Cell> cells = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            int slot = i;
            ItemStack stack = inventory.getItem(i);
            if (NanoReactors.isPiece(stack) && inventory.armor.contains(stack) && NanoReactors.isMade(stack) && belongs(player, stack)) {
                continue;
            }
            cells.add(new Cell(() -> inventory.getItem(slot), item -> inventory.setItem(slot, item), i < inventory.items.size()));
        }
        cells.add(new Cell(player.containerMenu::getCarried, player.containerMenu::setCarried, false));
        convert(player, cells);
    }

    /** On the body for a reason: it is arriving, leaving, or the armory knows it is worn here. */
    private static boolean belongs(ServerPlayer player, ItemStack stack) {
        UUID id = SuitIds.get(stack);
        ArmoryRecord record = ArmorySavedData.get(player.server).get(id);
        return record != null && (DeliveryManager.isBusy(id) || record.heldBy(player.getUUID()));
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            List<Cell> cells = new ArrayList<>();
            for (Slot slot : event.getContainer().slots) {
                if (slot.container != player.getInventory()) {
                    cells.add(new Cell(slot::getItem, slot::set, true));
                }
            }
            if (convert(player, cells)) {
                event.getContainer().broadcastChanges();
            }
        }
    }

    private static boolean convert(ServerPlayer player, List<Cell> cells) {
        Map<Object, List<Cell>> suits = new LinkedHashMap<>();
        boolean changed = false;
        for (Cell cell : cells) {
            ItemStack stack = cell.get.get();
            if (NanoReactors.isPiece(stack)) {
                if (NanoReactors.isMade(stack)) {
                    cell.set.accept(ItemStack.EMPTY);
                    changed = true;
                } else {
                    UUID id = SuitIds.get(stack);
                    suits.computeIfAbsent(id != null ? id : ((SuitArmorItem)stack.getItem()).definition(), k -> new ArrayList<>()).add(cell);
                }
            }
        }
        for (Map.Entry<Object, List<Cell>> entry : suits.entrySet()) {
            changed |= suit(player, cells, entry.getKey() instanceof UUID id ? id : null, entry.getValue());
        }
        return changed;
    }

    private static boolean suit(ServerPlayer player, List<Cell> cells, UUID id, List<Cell> pieces) {
        boolean changed = pieces.removeIf(cell -> joins(player, cells, id, cell));
        ArmorySavedData data = ArmorySavedData.get(player.server);
        while (!pieces.isEmpty() && (id == null || !data.isNano(id))) {
            SuitDefinition suit = ((SuitArmorItem)pieces.get(0).get.get().getItem()).definition();
            NonNullList<ItemStack> set = NonNullList.withSize(4, ItemStack.EMPTY);
            Cell place = null;
            for (Cell cell : List.copyOf(pieces)) {
                ItemStack stack = cell.get.get();
                int index = SuitRack.index(((SuitArmorItem)stack.getItem()).getEquipmentSlot());
                if (set.get(index).isEmpty()) {
                    set.set(index, stack);
                    cell.set.accept(ItemStack.EMPTY);
                    pieces.remove(cell);
                    place = place == null && cell.takesReactor ? cell : place;
                }
            }
            ItemStack reactor = NanoReactors.pack(suit, set);
            NanoReactors.say(player, "nano_migrated", reactor.getHoverName());
            if (place != null) {
                place.set.accept(reactor);
            } else {
                SuitDamage.giveOrDrop(player, reactor);
            }
            if (id != null) {
                data.madeNano(id);
                ArmoryRecord record = data.get(id);
                if (record != null) {
                    record.setLoose(player.level().dimension(), player.blockPosition());
                    data.changed(record);
                }
            }
            changed = true;
        }
        return changed;
    }

    /** A straggler takes its place in the reactor that was made without it. */
    private static boolean joins(ServerPlayer player, List<Cell> cells, UUID id, Cell cell) {
        ItemStack old = cell.get.get();
        SuitDefinition suit = ((SuitArmorItem)old.getItem()).definition();
        ChestReactor own = NanoReactors.reactor(player);
        if (own != null && own.nano() == suit && !own.out() && (id == null || id.equals(own.nanoId())) && NanoReactors.fillMissing(own.pieces(), old)) {
            cell.set.accept(ItemStack.EMPTY);
            return true;
        }
        List<Supplier<ItemStack>> places = new ArrayList<>(cells.stream().map(Cell::get).toList());
        player.getInventory().items.forEach(stack -> places.add(() -> stack));
        for (Supplier<ItemStack> place : places) {
            ItemStack stack = place.get();
            if (stack.getItem() instanceof NanoReactorItem item && item.suit() == suit && stack.hasTag()) {
                NonNullList<ItemStack> inside = NanoReactors.unpack(stack);
                if ((id == null || id.equals(SuitIds.common(inside))) && NanoReactors.fillMissing(inside, old)) {
                    NanoReactorItem.write(stack, inside);
                    cell.set.accept(ItemStack.EMPTY);
                    return true;
                }
            }
        }
        return false;
    }
}

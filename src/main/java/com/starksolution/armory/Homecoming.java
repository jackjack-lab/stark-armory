package com.starksolution.armory;

import com.starksolution.suit.NanoReactors;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.recall.SuitAssembly;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The one way back for a suit nobody is wearing: its own case, else another free case of the owner, else the deposit.
 * It never drops anything on the ground, and works the same when the case is far away or in another dimension.
 */
public final class Homecoming {
    private Homecoming() {
    }

    /** Returns true if the suit is in a case, false if it had to go to the deposit. */
    public static boolean suit(MinecraftServer server, ArmoryRecord record, List<ItemStack> items) {
        if (NanoReactors.absorb(server, record, items)) {
            return true;
        }
        if (items.size() != SuitRack.SLOTS.length || items.stream().anyMatch(ItemStack::isEmpty)) {
            pieces(server, record.owner(), record, items);
            return false;
        }

        items.forEach(SuitAssembly::markComplete);
        forgetCopies(server, record);
        if (toCase(server, record, items)) {
            return true;
        }

        ArmorySavedData data = ArmorySavedData.get(server);
        data.deposit(record.owner(), record.id(), items);
        record.setDeposit(items);
        data.changed(record);
        return false;
    }

    /** This is the suit: an older copy of it at home or in the deposit is gone, and its place is free for it. */
    private static void forgetCopies(MinecraftServer server, ArmoryRecord record) {
        ArmorySavedData.get(server).withdrawSuit(record.id());
        GlobalPos home = record.home();
        ServerLevel level = home == null ? null : server.getLevel(home.dimension());
        if (level != null && level.isLoaded(home.pos()) && level.getBlockEntity(home.pos()) instanceof HallOfArmorBlockEntity hall
            && record.id().equals(SuitIds.any(hall.rack().stacks()))) {
            hall.rack().takeAll();
        }
    }

    /** Own case first, then any other free one. The mechs have the sky. */
    public static boolean toCase(MinecraftServer server, ArmoryRecord record, List<ItemStack> items) {
        if (Orbit.store(server, record, items)) {
            return true;
        }

        if (record.home() != null && place(server, record, record.home(), items)) {
            return true;
        }

        for (GlobalPos hall : ArmorySavedData.get(server).hallsOf(record.owner(), record.suit() != null && record.suit().mech())) {
            if (!hall.equals(record.home()) && place(server, record, hall, items)) {
                return true;
            }
        }

        return false;
    }

    /** The case it would end up in right now; null if there is no free one. */
    @Nullable
    public static GlobalPos where(MinecraftServer server, ArmoryRecord record) {
        if (record.suit() != null && record.suit().mech()) {
            return null;
        }

        if (record.home() != null && free(server, record.home())) {
            return record.home();
        }

        for (GlobalPos hall : ArmorySavedData.get(server).hallsOf(record.owner(), record.suit() != null && record.suit().mech())) {
            if (free(server, hall)) {
                return hall;
            }
        }

        return null;
    }

    private static boolean free(MinecraftServer server, GlobalPos at) {
        ServerLevel level = server.getLevel(at.dimension());
        return level != null
            && (level.isLoaded(at.pos()) ? level.getBlockEntity(at.pos()) instanceof HallOfArmorBlockEntity hall && hall.rack().isEmpty() : ArmorySavedData.get(server).hallFree(at));
    }

    private static boolean place(MinecraftServer server, ArmoryRecord record, GlobalPos at, List<ItemStack> items) {
        ArmorySavedData data = ArmorySavedData.get(server);
        ServerLevel level = server.getLevel(at.dimension());
        if (level == null) {
            return false;
        }

        if (!level.isLoaded(at.pos())) {
            // Booked: the case takes the suit out of the record as soon as its chunk loads.
            if (!data.hallFree(at)) {
                return false;
            }

            record.setHall(at.dimension(), at.pos(), items);
            data.changed(record);
            return true;
        }

        if (!(level.getBlockEntity(at.pos()) instanceof HallOfArmorBlockEntity hall)) {
            data.hallGone(at);
            return false;
        }

        hall.ensureValidated();
        if (!hall.rack().isEmpty()) {
            return false;
        }

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            hall.rack().set(slot, items.get(SuitRack.index(slot)));
        }

        record.setHall(at.dimension(), at.pos(), items);
        data.changed(record);
        data.hallChanged(at, hall.rack(), hall.big());
        return true;
    }

    /** Part of a suit, or a suit nobody registered: beside its other pieces if they are in the case, else in the deposit. */
    public static void pieces(MinecraftServer server, UUID owner, @Nullable ArmoryRecord record, List<ItemStack> items) {
        if (NanoReactors.absorb(server, record, items)) {
            return;
        }
        List<ItemStack> left = new ArrayList<>();
        HallOfArmorBlockEntity hall = record == null ? null : loadedHome(server, record);
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                SuitAssembly.markComplete(stack);
                if (hall == null || !hall.rack().insert(stack)) {
                    left.add(stack);
                }
            }
        }

        if (!left.isEmpty()) {
            ArmorySavedData.get(server).deposit(owner, record == null ? null : record.id(), left);
        }
    }

    @Nullable
    private static HallOfArmorBlockEntity loadedHome(MinecraftServer server, ArmoryRecord record) {
        GlobalPos home = record.home();
        ServerLevel level = home == null ? null : server.getLevel(home.dimension());
        if (level != null && level.isLoaded(home.pos()) && level.getBlockEntity(home.pos()) instanceof HallOfArmorBlockEntity hall) {
            hall.ensureValidated();
            return hall;
        }

        return null;
    }
}

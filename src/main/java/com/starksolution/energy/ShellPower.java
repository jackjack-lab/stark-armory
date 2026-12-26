package com.starksolution.energy;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.suit.NanoReactors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What a suit on its own runs on: its battery, or for nanotech the reactor it is made of, still in the chest of its owner. */
public final class ShellPower {
    private ShellPower() {
    }

    private static ItemStack battery(SuitShellEntity shell) {
        return shell.items().get(SuitRack.index(EquipmentSlot.CHEST));
    }

    @Nullable
    private static ChestReactor reactor(SuitShellEntity shell) {
        if (!NanoReactors.applies(shell.suit()) || shell.recordId() == null || !(shell.level() instanceof ServerLevel level)) {
            return null;
        }

        ArmoryRecord record = ArmorySavedData.get(level.getServer()).get(shell.recordId());
        ServerPlayer owner = record == null ? null : level.getServer().getPlayerList().getPlayer(record.owner());
        if (owner == null && record != null && level.getPlayerByUUID(record.owner()) instanceof ServerPlayer here) {
            owner = here;
        }

        ChestReactor reactor = NanoReactors.reactor(owner);
        return reactor != null && shell.recordId().equals(reactor.nanoId()) ? reactor : null;
    }

    public static int get(SuitShellEntity shell) {
        ChestReactor reactor = reactor(shell);
        return reactor != null ? reactor.energy() : SuitEnergy.get(battery(shell));
    }

    public static float ratio(SuitShellEntity shell) {
        ChestReactor reactor = reactor(shell);
        return reactor != null ? reactor.ratio() : SuitEnergy.ratio(battery(shell));
    }

    /** All or nothing. */
    public static boolean spend(SuitShellEntity shell, int amount) {
        ChestReactor reactor = reactor(shell);
        if (reactor != null) {
            return reactor.extract(amount, true) >= amount && reactor.extract(amount, false) >= amount;
        }

        ItemStack battery = battery(shell);
        return SuitEnergy.extract(battery, amount, true) >= amount && SuitEnergy.extract(battery, amount, false) >= amount;
    }
}

package com.starkarmory.recall;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.Homecoming;
import com.starkarmory.entity.SuitShellEntity;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ShellHome {
    private static final double VISIBLE_HOME = 160.0;
    private static final double FLY_OFF = 64.0;

    private ShellHome() {
    }

    @Nullable
    public static ShellHome.Target target(SuitShellEntity shell, @Nullable GlobalPos home) {
        if (home == null) {
            return null;
        }

        ServerLevel level = (ServerLevel)shell.level();
        Vec3 feet = CaseReturn.displayFeet(level, home, shell.position(), 160.0);
        double half = shell.getBbHeight() / 2.0F;
        return feet != null
            ? new ShellHome.Target(feet.add(0.0, half, 0.0), true)
            : new ShellHome.Target(CaseReturn.offTowards(level, home, shell.position(), 64.0), false);
    }

    public static void arrive(SuitShellEntity shell, @Nullable GlobalPos home) {
        ServerLevel level = (ServerLevel)shell.level();
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ArmoryRecord record = data.get(shell.recordId());
        NonNullList<ItemStack> items = shell.takeItems();
        if (record != null) {
            Homecoming.suit(level.getServer(), record, items);
        } else if (shell.ownerId() != null) {
            Homecoming.pieces(level.getServer(), shell.ownerId(), null, items);
        } else {
            for (ItemStack stack : items) {
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, shell.getX(), shell.getY() + 0.5, shell.getZ(), stack);
                }
            }
        }

        shell.discard();
    }

    public record Target(Vec3 center, boolean reachable) {
    }
}

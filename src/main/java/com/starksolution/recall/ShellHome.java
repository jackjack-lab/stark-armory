package com.starksolution.recall;

import com.starksolution.dressing.Platforms;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.Homecoming;
import com.starksolution.entity.SuitShellEntity;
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
        DressingPlatformBlockEntity platform = platform(level, home);
        if (platform != null) {
            return new ShellHome.Target(platform.floor().add(0.0, shell.getBbHeight() / 2.0F, 0.0), true);
        }

        Vec3 feet = CaseReturn.displayFeet(level, home, shell.position(), 160.0);
        double half = shell.getBbHeight() / 2.0F;
        return feet != null
            ? new ShellHome.Target(feet.add(0.0, half, 0.0), true)
            : new ShellHome.Target(CaseReturn.offTowards(level, home, shell.position(), 64.0), false);
    }

    @Nullable
    private static DressingPlatformBlockEntity platform(ServerLevel level, @Nullable GlobalPos at) {
        return at != null && at.dimension().equals(level.dimension()) && level.isLoaded(at.pos()) && level.getBlockEntity(at.pos()) instanceof DressingPlatformBlockEntity platform
            ? platform
            : null;
    }

    /** In front of its own free case, a suit that travels in pieces goes in one piece at a time. True: the shell is no more. */
    public static boolean comesApart(SuitShellEntity shell, @Nullable GlobalPos home) {
        ServerLevel level = (ServerLevel)shell.level();
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ArmoryRecord record = data.get(shell.recordId());
        if (record == null || home == null || shell.suit() == null || !RecallService.inPieces(shell.suit()) || shell.isVehicle()
            || !home.dimension().equals(level.dimension()) || !level.isLoaded(home.pos())
            || !(level.getBlockEntity(home.pos()) instanceof HallOfArmorBlockEntity hall) || hall.big() || !hall.rack().isEmpty()) {
            return false;
        }

        ReturnDelivery delivery = new ReturnDelivery(level, shell, home);
        record.setInFlight(level.dimension(), shell.blockPosition());
        data.changed(record);
        DeliveryManager.start(delivery);
        shell.discard();
        return true;
    }

    public static void arrive(SuitShellEntity shell, @Nullable GlobalPos home) {
        ServerLevel level = (ServerLevel)shell.level();
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ArmoryRecord record = data.get(shell.recordId());
        NonNullList<ItemStack> items = shell.takeItems();
        DressingPlatformBlockEntity platform = platform(level, home);
        if (platform != null && platform.receive(items)) {
            if (record != null) {
                record.setPlatform(level.dimension(), platform.getBlockPos(), platform.rack().stacks());
                data.changed(record);
                Platforms.ready(level.getServer(), record, platform);
            }
        } else if (record != null) {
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

package com.starkarmory.recall;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.Homecoming;
import com.starkarmory.block.HallOfArmorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class CaseReturn {
    private CaseReturn() {
    }

    public static void store(MinecraftServer server, @Nullable ArmoryRecord record, GlobalPos home, NonNullList<ItemStack> items) {
        if (record != null) {
            Homecoming.suit(server, record, items);
            return;
        }

        for (ItemStack stack : items) {
            SuitAssembly.markComplete(stack);
        }

        // Nobody's suit: nobody could take it out of a deposit.
        ServerLevel level = server.getLevel(home.dimension());
        BlockPos pos = home.pos();
        if (level != null) {
            for (ItemStack stack : items) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, stack);
            }
        }
    }

    @Nullable
    public static Vec3 displayFeet(ServerLevel level, GlobalPos home, Vec3 from, double maxDistance) {
        if (home.dimension().equals(level.dimension()) && level.isLoaded(home.pos())) {
            BlockState state = level.getBlockState(home.pos());
            if (!(state.getBlock() instanceof HallOfArmorBlock)) {
                return null;
            }

            Vec3 feet = new Vec3(home.pos().getX() + 0.5, home.pos().getY() + 0.125, home.pos().getZ() + 0.5);
            return feet.distanceTo(from) < maxDistance ? feet : null;
        } else {
            return null;
        }
    }

    public static float displayYaw(ServerLevel level, GlobalPos home) {
        BlockState state = level.getBlockState(home.pos());
        return state.getBlock() instanceof HallOfArmorBlock ? state.getValue(HallOfArmorBlock.FACING).toYRot() : 0.0F;
    }

    public static Vec3 offTowards(ServerLevel level, GlobalPos home, Vec3 from, double distance) {
        if (!home.dimension().equals(level.dimension())) {
            return from.add(0.0, 48.0, 0.0);
        }

        Vec3 flat = new Vec3(home.pos().getX() + 0.5 - from.x, 0.0, home.pos().getZ() + 0.5 - from.z);
        return flat.lengthSqr() < 0.001 ? from.add(0.0, 48.0, 0.0) : from.add(flat.normalize().scale(distance)).add(0.0, 24.0, 0.0);
    }
}

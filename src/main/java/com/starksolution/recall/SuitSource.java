package com.starksolution.recall;

import net.minecraft.core.GlobalPos;
import com.starksolution.armory.SuitIds;
import com.starksolution.dressing.Platforms;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import com.starksolution.energy.ChestReactor;
import com.starksolution.suit.NanoReactors;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.Depot;
import com.starksolution.armory.SuitDeposit;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.block.SuitCase;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.SuitShellEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record SuitSource(@Nullable NonNullList<ItemStack> items, @Nullable Vec3 feet, float yaw, boolean fromCase, boolean near, @Nullable SuitShellEntity shell, @Nullable BlockPos glass) {
    @Nullable
    public static SuitSource take(MinecraftServer server, LivingEntity wearer, ArmoryRecord record, boolean keepShell) {
        ServerLevel there = server.getLevel(record.dimension());
        boolean sameDim = record.dimension().equals(wearer.level().dimension());
        double far = CommonConfig.RECALL_FAR_DISTANCE.get().intValue();
        Vec3 where = sameDim ? Vec3.atBottomCenterOf(record.pos()) : null;
        switch (record.state()) {
            case HALL:
                HallOfArmorBlockEntity hall = there == null ? null : RecallService.loadedCase(there, record);
                if (hall != null) {
                    BlockPos pos = record.pos();
                    BlockState state = there.getBlockState(pos);
                    float yaw = SuitCase.yaw(there, pos);
                    Vec3 feet = SuitCase.feet(there, pos);
                    boolean near = sameDim && feet.distanceTo(wearer.position()) <= far;
                    NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);

                    for (EquipmentSlot slot : SuitRack.SLOTS) {
                        items.set(SuitRack.index(slot), hall.rack().get(slot));
                    }

                    record.setInFlight(record.dimension(), pos);
                    hall.rack().takeAll();
                    if (near) {
                        hall.openGlass(20);
                    }

                    return new SuitSource(items, sameDim ? feet : null, yaw, true, near, null, near && hall.hasGlass() ? pos : null);
                }

                return snapshot(record, where);
            case PLATFORM:
                // Never from the copy: the pieces may be on somebody's body by now.
                DressingPlatformBlockEntity platform = Platforms.at(server, GlobalPos.of(record.dimension(), record.pos()));
                if (platform == null || !record.id().equals(SuitIds.common(platform.rack().stacks()))) {
                    return null;
                }

                NonNullList<ItemStack> ready = NonNullList.withSize(4, ItemStack.EMPTY);
                for (EquipmentSlot slot : SuitRack.SLOTS) {
                    ready.set(SuitRack.index(slot), platform.rack().get(slot));
                }

                record.setInFlight(record.dimension(), record.pos());
                platform.rack().takeAll();
                Vec3 floor = platform.floor();
                return new SuitSource(ready, sameDim ? floor : null, platform.front().toYRot(), true, sameDim && floor.distanceTo(wearer.position()) <= far, null, null);
            case SHELL:
                if ((there != null && record.holder() != null ? there.getEntity(record.holder()) : null) instanceof SuitShellEntity shell && shell.isAlive()) {
                    boolean near = sameDim && shell.distanceTo(wearer) <= far;
                    if (keepShell && near) {
                        return new SuitSource(null, shell.position(), shell.yBodyRot, false, true, shell, null);
                    }

                    NonNullList<ItemStack> items = shell.takeItems();
                    record.setInFlight(record.dimension(), shell.blockPosition());
                    Vec3 feet = shell.position();
                    float yaw = shell.yBodyRot;
                    shell.discard();
                    return new SuitSource(items, sameDim ? feet : null, yaw, false, near, null, null);
                }

                return snapshot(record, where);
            case ORBIT:
                return snapshot(record, null);
            case DEPOSIT:
                SuitDeposit entry = Depot.entry(server, record);
                if (entry == null || Depot.waiting(server, entry) > 0) {
                    return null;
                }

                NonNullList<ItemStack> stored = NonNullList.withSize(4, ItemStack.EMPTY);
                for (ItemStack stack : entry.pieces()) {
                    if (stack.getItem() instanceof SuitArmorItem item) {
                        stored.set(SuitRack.index(item.getEquipmentSlot()), stack.copy());
                    }
                }

                ArmorySavedData.get(server).withdraw(entry.id());
                record.setInFlight(record.dimension(), record.pos());
                return new SuitSource(stored, null, 0.0F, false, false, null, null);
            case STOWED:
                if (NanoReactors.applies(record.suit())) {
                    ChestReactor reactor = wearer instanceof ServerPlayer player ? NanoReactors.reactor(player) : null;
                    if (reactor == null || !record.id().equals(reactor.nanoId()) || reactor.out()) {
                        return null;
                    }
                    record.setInFlight(record.dimension(), record.pos());
                    return new SuitSource(reactor.takeOut(), null, 0.0F, false, false, null, null);
                }
                return snapshot(record, null);
            default:
                return null;
        }
    }

    /** Sends a suit that was just taken from here out through the glass, or through whatever is around it. */
    public void sendOut(SuitShellEntity shell) {
        if (this.glass != null) {
            shell.leaveCase(this.glass);
        } else if (this.fromCase) {
            shell.ghost(15);
        }
    }

    @Nullable
    private static SuitSource snapshot(ArmoryRecord record, @Nullable Vec3 where) {
        if (!record.hasSnapshot()) {
            return null;
        }

        NonNullList<ItemStack> items = record.copySnapshot();
        record.setInFlight(record.dimension(), record.pos());
        return new SuitSource(items, where, 0.0F, false, false, null, null);
    }
}

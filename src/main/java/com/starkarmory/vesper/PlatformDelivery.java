package com.starkarmory.vesper;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.block.SuitCase;
import com.starkarmory.block.entity.DressingPlatformBlockEntity;
import com.starkarmory.dressing.Platforms;
import com.starkarmory.entity.SuitShellEntity;
import com.starkarmory.protocol.Deploy;
import com.starkarmory.recall.DeliveryManager;
import com.starkarmory.recall.SuitSource;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.NanoReactors;
import com.starkarmory.suit.SuitDefinition;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Sends a suit under the floor of a platform. Where nobody could see it fly it is simply there. */
final class PlatformDelivery {
    private PlatformDelivery() {
    }

    static String send(ServerPlayer player, ArmoryRecord record, DressingPlatformBlockEntity platform) {
        SuitDefinition suit = record.suit();
        if (DeliveryManager.isBusy(record.id())) {
            return "message.starkarmory.suit_on_its_way";
        }

        if (suit == ModSuits.MARK_1) {
            return "message.starkarmory.platform_cannot_fly";
        }

        if (suit.mech() || NanoReactors.applies(suit)) {
            return "message.starkarmory.platform_wrong_suit";
        }

        if (record.state() == ArmoryState.WORN && record.heldBy(player.getUUID())) {
            return "message.starkarmory.platform_take_off_first";
        }

        ServerLevel level = (ServerLevel)platform.getLevel();
        List<DressingPlatformBlockEntity> row = platform.row();
        if (record.state() == ArmoryState.PLATFORM && row.stream().anyMatch(module -> record.at(level.dimension(), module.getBlockPos()))) {
            return "message.starkarmory.platform_already_there";
        }

        DressingPlatformBlockEntity place = row.stream().filter(DressingPlatformBlockEntity::open).findFirst().orElse(null);
        if (place == null) {
            return "message.starkarmory.platform_full";
        }

        if (!VesperOrders.fromFriend(player, record)) {
            return VesperOrders.unreachable(record);
        }

        SuitSource out = null;
        SuitShellEntity shell = Deploy.find(player, record);
        if (shell != null && !Deploy.free(shell)) {
            return VesperOrders.unreachable(record);
        }

        boolean seen = level.isPositionEntityTicking(place.getBlockPos());
        if (shell == null || shell.level() != level || !seen || !level.isPositionEntityTicking(shell.blockPosition())) {
            BlockPos from = record.pos();
            boolean flies = shell == null && seen && record.dimension().equals(level.dimension()) && level.isPositionEntityTicking(from)
                && (record.state() == ArmoryState.HALL || record.state() == ArmoryState.PLATFORM);
            Vec3 start = record.state() == ArmoryState.HALL && flies ? SuitCase.feet(level, from) : Vec3.upFromBottomCenterOf(from, 1.0);
            SuitSource source = SuitSource.take(player.server, player, record, false);
            if (source == null || source.items() == null) {
                return VesperOrders.unreachable(record);
            }

            if (!flies) {
                List<ItemStack> items = source.items();
                place.receive(items);
                record.setPlatform(level.dimension(), place.getBlockPos(), items);
                record.lend(null);
                Platforms.ready(player.server, record, place);
                return VesperOrders.DONE;
            }

            shell = SuitShellEntity.forSuit(level, suit, source.items(), start, source.yaw(), record.id(), record.owner());
            record.setShell(shell.getUUID(), level.dimension(), from, source.items());
            level.addFreshEntity(shell);
            out = source;
        }

        place.reserve();
        record.lend(null);
        shell.flyHome(GlobalPos.of(level.dimension(), place.getBlockPos()), out == null ? 15 : 0);
        if (out != null) {
            out.sendOut(shell);
        }

        return VesperOrders.DONE;
    }
}

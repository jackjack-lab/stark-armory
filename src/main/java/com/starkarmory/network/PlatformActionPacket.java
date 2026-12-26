package com.starkarmory.network;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.SuitIds;
import com.starkarmory.block.entity.DressingPlatformBlockEntity;
import com.starkarmory.vesper.VesperOrders;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** A button on the panel of a platform. */
public record PlatformActionPacket(BlockPos platform, Action action, String name, @Nullable UUID suit) {
    private static final double REACH = 20.0;

    public enum Action {
        /** Put on the suit that waits in this very platform. */
        WEAR,
        TAKE_OFF,
        RENAME,
        /** Bring one from somewhere else. */
        BRING,
        /** The one that waits in this very platform goes back to its case or carousel. */
        SEND_HOME,
        /** Off, and home. */
        TAKE_OFF_HOME,
        /** The other suit first, when nobody chooses. */
        ORDER
    }

    public static void encode(PlatformActionPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.platform);
        buf.writeEnum(packet.action);
        buf.writeUtf(packet.name, DressingPlatformBlockEntity.NAME_LENGTH);
        buf.writeNullable(packet.suit, FriendlyByteBuf::writeUUID);
    }

    public static PlatformActionPacket decode(FriendlyByteBuf buf) {
        return new PlatformActionPacket(buf.readBlockPos(), buf.readEnum(Action.class), buf.readUtf(DressingPlatformBlockEntity.NAME_LENGTH), buf.readNullable(FriendlyByteBuf::readUUID));
    }

    public static void handle(PlatformActionPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player == null || !player.isAlive() || player.isSpectator() || packet.platform.distToCenterSqr(player.position()) > REACH * REACH
            || !player.level().isLoaded(packet.platform) || !(player.level().getBlockEntity(packet.platform) instanceof DressingPlatformBlockEntity platform)) {
            return;
        }

        switch (packet.action) {
            case WEAR -> platform.wish(player, packet.platform);
            case TAKE_OFF -> platform.wishOff(player);
            case TAKE_OFF_HOME -> platform.wishHome(player);
            case SEND_HOME -> {
                ArmoryRecord record = ArmorySavedData.get(player.server).get(SuitIds.common(platform.rack().stacks()));
                if (record != null && record.owner().equals(player.getUUID())) {
                    VesperOrders.homeFrom(player, record.id());
                }
            }
            case ORDER -> {
                platform.setLastFirst(!platform.lastFirst());
                ModNetwork.sendToPlayer(player, PlatformInfoPacket.of(platform.leader(), player));
            }
            case RENAME -> platform.rename(packet.name);
            case BRING -> {
                if (packet.suit != null) {
                    VesperOrders.bring(player, packet.suit, GlobalPos.of(player.level().dimension(), platform.leader().getBlockPos()));
                }
            }
        }
    }
}

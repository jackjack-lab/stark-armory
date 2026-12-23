package com.starkarmory.network;

import com.starkarmory.block.CarouselBlock;
import com.starkarmory.block.entity.CarouselBlockEntity;
import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

/** A button of the carousel screen. */
public record CarouselPacket(BlockPos middle, Action action, int seat) {
    public enum Action {
        FRONT,
        /** What a click on a case does. */
        WEAR,
        /** What a crouched click on a case does: register the suit, or put away the one worn. */
        STORE
    }

    public static void encode(CarouselPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.middle);
        buf.writeEnum(packet.action);
        buf.writeByte(packet.seat);
    }

    public static CarouselPacket decode(FriendlyByteBuf buf) {
        return new CarouselPacket(buf.readBlockPos(), buf.readEnum(Action.class), buf.readByte());
    }

    public static void handle(CarouselPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            apply(player, packet);
        }
    }

    public static void apply(ServerPlayer player, CarouselPacket packet) {
        if (packet.seat < 0 || packet.seat >= CarouselBlock.SEATS || player.isSpectator()
            || player.distanceToSqr(Vec3.atCenterOf(packet.middle)) > 144.0 || !player.level().isLoaded(packet.middle)
            || !(player.level().getBlockEntity(packet.middle) instanceof CarouselBlockEntity carousel)) {
            return;
        }

        HallOfArmorBlockEntity seat = carousel.seat(packet.seat);
        switch (packet.action) {
            case FRONT -> carousel.bringToFront(packet.seat);
            case WEAR -> {
                if (seat != null) {
                    seat.takeOut(player);
                }
            }
            case STORE -> {
                if (seat != null) {
                    seat.putAway(player);
                }
            }
        }
    }
}

package com.starksolution.network;

import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** A button of the carousel screen. The position is the one of its lowest corner. */
public record CarouselPacket(BlockPos core, Action action, int seat, String name) {
    public CarouselPacket(BlockPos core, Action action, int seat) {
        this(core, action, seat, "");
    }

    public enum Action {
        FRONT,
        /** What a click on a case does. */
        WEAR,
        /** What a crouched click on a case does: register the suit, or put away the one worn. */
        STORE,
        RENAME
    }

    private static final double REACH = 10.0;

    public static void encode(CarouselPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.core);
        buf.writeEnum(packet.action);
        buf.writeByte(packet.seat);
        buf.writeUtf(packet.name, DressingPlatformBlockEntity.NAME_LENGTH);
    }

    public static CarouselPacket decode(FriendlyByteBuf buf) {
        return new CarouselPacket(buf.readBlockPos(), buf.readEnum(Action.class), buf.readByte(), buf.readUtf(DressingPlatformBlockEntity.NAME_LENGTH));
    }

    public static void handle(CarouselPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            apply(player, packet);
        }
    }

    public static void apply(ServerPlayer player, CarouselPacket packet) {
        if (packet.seat < 0 || !ModNetwork.acts(player)
            || !player.level().isLoaded(packet.core)
            || !(player.level().getBlockEntity(packet.core) instanceof CarouselBlockEntity carousel) || packet.seat >= carousel.seats()
            || carousel.shape().box().distanceToSqr(player.position()) > REACH * REACH) {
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
            case RENAME -> carousel.rename(player.serverLevel(), packet.name);
            case STORE -> {
                if (seat != null) {
                    seat.putAway(player);
                }
            }
        }
    }
}

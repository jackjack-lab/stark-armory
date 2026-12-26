package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import com.starksolution.energy.ChestReactor;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record ChestReactorPacket(int entityId, int level, int energy, int capacity, int upgrades, ChestReactor.Power power, boolean exhausted, String nano, boolean out) {
    public static ChestReactorPacket of(Entity owner, ChestReactor reactor) {
        return new ChestReactorPacket(
            owner.getId(), reactor.level(), reactor.energy(), reactor.capacity(), reactor.packedUpgrades(), reactor.power(), reactor.exhausted(), reactor.nano() == null ? "" : reactor.nano().id(), reactor.out()
        );
    }

    public static void encode(ChestReactorPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeByte(packet.level);
        buf.writeVarInt(packet.energy);
        buf.writeVarInt(packet.capacity);
        buf.writeVarInt(packet.upgrades);
        buf.writeEnum(packet.power);
        buf.writeBoolean(packet.exhausted);
        buf.writeUtf(packet.nano);
        buf.writeBoolean(packet.out);
    }

    public static ChestReactorPacket decode(FriendlyByteBuf buf) {
        return new ChestReactorPacket(
            buf.readVarInt(), buf.readByte(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readEnum(ChestReactor.Power.class), buf.readBoolean(), buf.readUtf(), buf.readBoolean()
        );
    }

    public static void handle(ChestReactorPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.chestReactor(packet));
    }
}

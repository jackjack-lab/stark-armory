package com.starkarmory.network;

import com.starkarmory.client.network.ClientPacketHandler;
import com.starkarmory.energy.ChestReactor;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record ChestReactorPacket(int entityId, int level, int energy, int capacity, int upgrades, ChestReactor.Power power, boolean exhausted) {
    public static ChestReactorPacket of(Entity owner, ChestReactor reactor) {
        return new ChestReactorPacket(
            owner.getId(), reactor.level(), reactor.energy(), reactor.capacity(), reactor.packedUpgrades(), reactor.power(), reactor.exhausted()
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
    }

    public static ChestReactorPacket decode(FriendlyByteBuf buf) {
        return new ChestReactorPacket(
            buf.readVarInt(), buf.readByte(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readEnum(ChestReactor.Power.class), buf.readBoolean()
        );
    }

    public static void handle(ChestReactorPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.chestReactor(packet));
    }
}

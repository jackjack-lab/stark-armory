package com.starksolution.network;

import com.starksolution.ability.AbilityFx;
import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record AbilityFxPacket(int entityId, AbilityFx fx, int duration, float power) {
    public static void encode(AbilityFxPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeVarInt(packet.fx.ordinal());
        buf.writeVarInt(packet.duration);
        buf.writeFloat(packet.power);
    }

    public static AbilityFxPacket decode(FriendlyByteBuf buf) {
        return new AbilityFxPacket(buf.readVarInt(), AbilityFx.byId(buf.readVarInt()), buf.readVarInt(), buf.readFloat());
    }

    public static void handle(AbilityFxPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.abilityFx(packet.entityId, packet.fx, packet.duration, packet.power));
    }
}

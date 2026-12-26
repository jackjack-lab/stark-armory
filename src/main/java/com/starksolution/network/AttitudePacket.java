package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import com.starksolution.flight.Attitude;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record AttitudePacket(int entityId, boolean free, Attitude attitude) {
    public static void encode(AttitudePacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeBoolean(packet.free);
        buf.writeFloat(packet.attitude.yaw());
        buf.writeFloat(packet.attitude.pitch());
        buf.writeFloat(packet.attitude.bank());
    }

    public static AttitudePacket decode(FriendlyByteBuf buf) {
        return new AttitudePacket(buf.readVarInt(), buf.readBoolean(), new Attitude(buf.readFloat(), buf.readFloat(), buf.readFloat()));
    }

    public static void handle(AttitudePacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.attitude(packet));
    }
}

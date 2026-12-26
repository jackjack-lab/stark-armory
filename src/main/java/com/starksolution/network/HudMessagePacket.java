package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record HudMessagePacket(Component message, boolean alert) {
    public static void encode(HudMessagePacket packet, FriendlyByteBuf buf) {
        buf.writeComponent(packet.message);
        buf.writeBoolean(packet.alert);
    }

    public static HudMessagePacket decode(FriendlyByteBuf buf) {
        return new HudMessagePacket(buf.readComponent(), buf.readBoolean());
    }

    public static void handle(HudMessagePacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.hudMessage(packet.message, packet.alert));
    }
}

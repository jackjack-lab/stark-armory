package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** /starkarmory plume, while developing: lock the jets in a state and open the sliders, or "off". */
public record PlumeTunerPacket(String state) {
    public static void encode(PlumeTunerPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.state, 32);
    }

    public static PlumeTunerPacket decode(FriendlyByteBuf buf) {
        return new PlumeTunerPacket(buf.readUtf(32));
    }

    public static void handle(PlumeTunerPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.tunePlume(packet.state));
    }
}

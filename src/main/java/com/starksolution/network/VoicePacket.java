package com.starksolution.network;

import com.starksolution.client.voice.AssistantVoice;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** The assistant was told in the chat to speak or to be silent. */
public record VoicePacket(boolean on) {
    public static void encode(VoicePacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.on);
    }

    public static VoicePacket decode(FriendlyByteBuf buf) {
        return new VoicePacket(buf.readBoolean());
    }

    public static void handle(VoicePacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AssistantVoice.turn(packet.on));
    }
}

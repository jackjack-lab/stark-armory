package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record AbilityCooldownPacket(ResourceLocation ability, int ticks) {
    public static void encode(AbilityCooldownPacket packet, FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.ability);
        buf.writeVarInt(packet.ticks);
    }

    public static AbilityCooldownPacket decode(FriendlyByteBuf buf) {
        return new AbilityCooldownPacket(buf.readResourceLocation(), buf.readVarInt());
    }

    public static void handle(AbilityCooldownPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.abilityCooldown(packet.ability, packet.ticks));
    }
}

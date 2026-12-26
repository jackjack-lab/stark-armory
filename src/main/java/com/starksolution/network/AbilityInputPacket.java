package com.starksolution.network;

import com.starksolution.ability.AbilityManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record AbilityInputPacket(ResourceLocation ability, boolean pressed, int[] targets) {
    private static final int MAX_TARGETS = 8;

    public static void encode(AbilityInputPacket packet, FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.ability);
        buf.writeBoolean(packet.pressed);
        int count = Math.min(packet.targets.length, 8);
        buf.writeVarInt(count);

        for (int i = 0; i < count; i++) {
            buf.writeVarInt(packet.targets[i]);
        }
    }

    public static AbilityInputPacket decode(FriendlyByteBuf buf) {
        ResourceLocation ability = buf.readResourceLocation();
        boolean pressed = buf.readBoolean();
        int count = Math.max(0, Math.min(buf.readVarInt(), 8));
        int[] targets = new int[count];

        for (int i = 0; i < count; i++) {
            targets[i] = buf.readVarInt();
        }

        return new AbilityInputPacket(ability, pressed, targets);
    }

    public static void handle(AbilityInputPacket packet, Supplier<Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) {
            AbilityManager.onInput(sender, packet.ability, packet.pressed, packet.targets);
        }
    }
}

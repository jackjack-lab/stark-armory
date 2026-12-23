package com.starkarmory.network;

import com.starkarmory.gadget.Gadget;
import com.starkarmory.gadget.GadgetTrials;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record BuildGadgetPacket(BlockPos bench, Gadget gadget) {
    public static void encode(BuildGadgetPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.bench);
        buf.writeEnum(packet.gadget);
    }

    public static BuildGadgetPacket decode(FriendlyByteBuf buf) {
        return new BuildGadgetPacket(buf.readBlockPos(), buf.readEnum(Gadget.class));
    }

    public static void handle(BuildGadgetPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null && player.isAlive()) {
            GadgetTrials.build(player, packet.bench, packet.gadget);
        }
    }
}

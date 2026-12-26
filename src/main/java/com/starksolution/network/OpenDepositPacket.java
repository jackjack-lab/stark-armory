package com.starksolution.network;

import com.starksolution.armory.SuitDeposit;
import com.starksolution.client.network.ClientPacketHandler;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record OpenDepositPacket(List<SuitDeposit.Line> lines, int minerals, int needed) {
    public static void encode(OpenDepositPacket packet, FriendlyByteBuf buf) {
        buf.writeCollection(packet.lines, (b, line) -> line.write(b));
        buf.writeVarInt(packet.minerals);
        buf.writeVarInt(packet.needed);
    }

    public static OpenDepositPacket decode(FriendlyByteBuf buf) {
        return new OpenDepositPacket(buf.readList(SuitDeposit.Line::read), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(OpenDepositPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openDeposit(packet.lines, packet.minerals, packet.needed));
    }
}

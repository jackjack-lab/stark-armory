package com.starkarmory.network;

import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.client.network.ClientPacketHandler;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import org.jetbrains.annotations.Nullable;

public record SyncArmoryPacket(boolean implant, @Nullable UUID last, List<ArmoryEntry> suits) {
    public static void encode(SyncArmoryPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.implant);
        buf.writeNullable(packet.last, FriendlyByteBuf::writeUUID);
        buf.writeCollection(packet.suits, (b, entry) -> entry.write(b));
    }

    public static SyncArmoryPacket decode(FriendlyByteBuf buf) {
        return new SyncArmoryPacket(buf.readBoolean(), buf.readNullable(FriendlyByteBuf::readUUID), buf.readList(ArmoryEntry::read));
    }

    public static void handle(SyncArmoryPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.armory(packet.implant, packet.last, packet.suits));
    }
}

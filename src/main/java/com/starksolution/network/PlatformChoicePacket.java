package com.starksolution.network;

import com.starksolution.client.network.ClientPacketHandler;
import com.starksolution.dressing.PlatformBook.Place;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** There is more than one platform these suits could go to. */
public record PlatformChoicePacket(List<UUID> suits, List<Place> places) {
    public static void encode(PlatformChoicePacket packet, FriendlyByteBuf buf) {
        buf.writeCollection(packet.suits, FriendlyByteBuf::writeUUID);
        buf.writeCollection(packet.places, (b, place) -> place.write(b));
    }

    public static PlatformChoicePacket decode(FriendlyByteBuf buf) {
        return new PlatformChoicePacket(buf.readList(FriendlyByteBuf::readUUID), buf.readList(Place::read));
    }

    public static void handle(PlatformChoicePacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.choosePlatform(packet));
    }
}

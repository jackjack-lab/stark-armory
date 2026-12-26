package com.starksolution.network;

import com.starksolution.armory.HomePlaces.Place;
import com.starksolution.client.network.ClientPacketHandler;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** There is more than one carousel or hall these suits could go back to. */
public record HomeChoicePacket(List<UUID> suits, List<Place> places) {
    public static void encode(HomeChoicePacket packet, FriendlyByteBuf buf) {
        buf.writeCollection(packet.suits, FriendlyByteBuf::writeUUID);
        buf.writeCollection(packet.places, (b, place) -> place.write(b));
    }

    public static HomeChoicePacket decode(FriendlyByteBuf buf) {
        return new HomeChoicePacket(buf.readList(FriendlyByteBuf::readUUID), buf.readList(Place::read));
    }

    public static void handle(HomeChoicePacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.chooseHome(packet));
    }
}

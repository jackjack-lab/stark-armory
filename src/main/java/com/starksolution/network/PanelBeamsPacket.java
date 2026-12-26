package com.starksolution.network;

import com.starksolution.client.ability.NanoFields;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** The emitters on the back fire: at each of the targets, or as one beam when there is at most one. */
public record PanelBeamsPacket(int entityId, int[] targets, int ticks, float range) {
    public static void encode(PanelBeamsPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeVarIntArray(packet.targets);
        buf.writeVarInt(packet.ticks);
        buf.writeFloat(packet.range);
    }

    public static PanelBeamsPacket decode(FriendlyByteBuf buf) {
        return new PanelBeamsPacket(buf.readVarInt(), buf.readVarIntArray(16), buf.readVarInt(), buf.readFloat());
    }

    public static void handle(PanelBeamsPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NanoFields.fire(packet));
    }
}

package com.starksolution.network;

import com.starksolution.ability.AbilityTuning;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record SyncAbilityTuningPacket(Map<String, Map<String, Float>> sheets) {
    public static void encode(SyncAbilityTuningPacket packet, FriendlyByteBuf buf) {
        buf.writeMap(packet.sheets, FriendlyByteBuf::writeUtf, (b, sheet) -> b.writeMap(sheet, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeFloat));
    }

    public static SyncAbilityTuningPacket decode(FriendlyByteBuf buf) {
        return new SyncAbilityTuningPacket(
            buf.readMap(FriendlyByteBuf::readUtf, b -> b.readMap(LinkedHashMap::new, FriendlyByteBuf::readUtf, FriendlyByteBuf::readFloat))
        );
    }

    public static void handle(SyncAbilityTuningPacket packet, Supplier<Context> context) {
        AbilityTuning.replaceAll(packet.sheets);
    }
}

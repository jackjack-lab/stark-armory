package com.starksolution.network;

import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.client.network.ClientPacketHandler;
import com.starksolution.dressing.Fitter;
import com.starksolution.energy.SuitEnergy;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** What is under the floor of a row, for whoever looks at its panel. */
public record PlatformInfoPacket(BlockPos leader, String name, int energy, int capacity, boolean dressed, boolean lastFirst, List<Place> places) {
    /** @param suit empty when nothing is here @param charge percent @param whole ready to be put on */
    public record Place(BlockPos at, String suit, int charge, boolean whole) {
        private void write(FriendlyByteBuf buf) {
            buf.writeBlockPos(this.at);
            buf.writeUtf(this.suit);
            buf.writeVarInt(this.charge);
            buf.writeBoolean(this.whole);
        }

        private static Place read(FriendlyByteBuf buf) {
            return new Place(buf.readBlockPos(), buf.readUtf(), buf.readVarInt(), buf.readBoolean());
        }
    }

    public static PlatformInfoPacket of(DressingPlatformBlockEntity leader, ServerPlayer player) {
        List<DressingPlatformBlockEntity> row = leader.row();
        return new PlatformInfoPacket(leader.getBlockPos(), leader.name(), leader.stored(), DressingPlatformBlockEntity.CAPACITY * row.size(), Fitter.suitOn(player) != null, leader.lastFirst(), row.stream().map(PlatformInfoPacket::place).toList());
    }

    private static Place place(DressingPlatformBlockEntity module) {
        SuitRack rack = module.rack();
        ItemStack chest = rack.get(EquipmentSlot.CHEST);
        return new Place(
            module.getBlockPos(), rack.suit() == null ? "" : rack.suit().id(), chest.isEmpty() ? 0 : Math.round(SuitEnergy.ratio(chest) * 100.0F), rack.isComplete()
        );
    }

    public static void encode(PlatformInfoPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.leader);
        buf.writeUtf(packet.name);
        buf.writeVarInt(packet.energy);
        buf.writeVarInt(packet.capacity);
        buf.writeBoolean(packet.dressed);
        buf.writeBoolean(packet.lastFirst);
        buf.writeCollection(packet.places, (b, place) -> place.write(b));
    }

    public static PlatformInfoPacket decode(FriendlyByteBuf buf) {
        return new PlatformInfoPacket(buf.readBlockPos(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readList(Place::read));
    }

    public static void handle(PlatformInfoPacket packet, Supplier<Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.showPlatform(packet));
    }
}

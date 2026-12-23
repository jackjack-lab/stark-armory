package com.starkarmory.protocol;

import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.block.HallGallery;
import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.OpenCorePacket;
import com.starkarmory.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class CoreTerminal {
    private CoreTerminal() {
    }

    @Nullable
    public static BlockPos linkedCase(Level level, BlockPos core) {
        return HallGallery.adjacentCase(level, core);
    }

    public static void open(ServerPlayer player, BlockPos core) {
        Level level = player.level();
        BlockPos linked = linkedCase(level, core);
        List<HallOfArmorBlockEntity> cases = linked == null ? List.of() : HallGallery.cases(level, linked);
        if (linked != null) {
            ArmorySavedData.get(player.server).linkCore(player.getUUID(), GlobalPos.of(level.dimension(), core));
        }

        List<CoreEntry> entries = new ArrayList<>();
        String dimension = level.dimension().location().toString();

        for (HallOfArmorBlockEntity hall : cases) {
            SuitDefinition suit = hall.rack().suit();
            if (suit != null) {
                ItemStack chest = hall.rack().get(EquipmentSlot.CHEST);
                int energy = chest.isEmpty() ? 0 : Math.round(SuitEnergy.ratio(chest) * 1000.0F);
                entries.add(new CoreEntry(suit.id(), "hall", energy, dimension, hall.getBlockPos()));
            }
        }

        ModNetwork.sendToPlayer(player, new OpenCorePacket(core, linked != null, cases.size(), entries));
    }
}

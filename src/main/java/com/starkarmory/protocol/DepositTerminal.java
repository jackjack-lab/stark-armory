package com.starkarmory.protocol;

import java.util.List;
import com.starkarmory.suit.NanoReactors;
import com.starkarmory.vesper.Vesper;
import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.Homecoming;
import com.starkarmory.armory.SuitDeposit;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.OpenDepositPacket;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModItems;
import com.starkarmory.registry.ModSounds;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Server side of the deposit screen: every request is checked again here. */
public final class DepositTerminal {
    private DepositTerminal() {
    }

    public static void open(ServerPlayer player) {
        if (Vesper.linked(player)) {
            List<SuitDeposit.Line> lines = new java.util.ArrayList<>(ArmorySavedData.get(player.server).depositOf(player.getUUID()).stream().map(SuitDeposit::line).toList());
            lines.addAll(com.starkarmory.armory.LostPieces.lines(player));
            ModNetwork.sendToPlayer(player, new OpenDepositPacket(lines));
        }
    }

    /** True if the suit left the deposit. */
    public static boolean claim(ServerPlayer player, UUID id, boolean toCase) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        SuitDeposit entry = data.deposited(id);
        if (entry == null && Vesper.linked(player)) {
            return com.starkarmory.armory.LostPieces.recall(player, id);
        }

        if (entry == null || !entry.owner().equals(player.getUUID()) || !Vesper.linked(player)) {
            return false;
        }

        ArmoryRecord record = data.get(entry.record());
        if (toCase) {
            if (record == null || !entry.line().whole() || !Homecoming.toCase(player.server, record, entry.pieces())) {
                player.displayClientMessage(Component.translatable("message.starkarmory.deposit_no_case"), true);
                return false;
            }
        } else {
            List<ItemStack> items = NanoReactors.asItems(entry.pieces().stream().map(ItemStack::copy).toList());
            if (player.getInventory().items.stream().filter(ItemStack::isEmpty).count() < items.size()) {
                player.displayClientMessage(Component.translatable("message.starkarmory.deposit_no_room", items.size()), true);
                return false;
            }

            items.forEach(player.getInventory()::add);
            if (record != null && entry.line().whole()) {
                record.setLoose(player.level().dimension(), player.blockPosition());
                data.changed(record);
            }
        }

        data.withdraw(id);
        player.level().playSound(null, player.blockPosition(), ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 0.7F, 1.2F);
        return true;
    }
}

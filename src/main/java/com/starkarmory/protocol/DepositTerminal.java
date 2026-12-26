package com.starkarmory.protocol;

import java.util.List;
import com.starkarmory.recall.RecallFx;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.NanoReactors;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.vesper.Vesper;
import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.Depot;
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
            List<SuitDeposit.Line> lines = new java.util.ArrayList<>(ArmorySavedData.get(player.server).depositOf(player.getUUID()).stream().map(entry -> entry.line(Depot.waiting(player.server, entry))).toList());
            lines.addAll(com.starkarmory.armory.LostPieces.lines(player));
            ModNetwork.sendToPlayer(player, new OpenDepositPacket(lines, Depot.minerals(player.server, player.getUUID()), Depot.needed(player.server, player.getUUID())));
        }
    }

    /** Minerals from the bag of the player, for whatever has to be mended. */
    public static void load(ServerPlayer player) {
        if (Vesper.linked(player)) {
            boolean needed = Depot.needed(player.server, player.getUUID()) > 0;
            int loaded = needed ? Depot.load(player) : 0;
            RecallFx.say(player, !needed ? "message.starkarmory.deposit_nothing_to_mend" : loaded == 0 ? "message.starkarmory.deposit_no_minerals" : "message.starkarmory.deposit_loaded", loaded);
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

        int wait = Depot.waiting(player.server, entry);
        if (wait > 0) {
            SuitDefinition suit = ModSuits.byId(entry.suitId());
            RecallFx.say(player, "message.starkarmory.deposit_waiting", suit == null ? entry.suitId() : Component.translatable(suit.translationKey()), Depot.clock(wait));
            return false;
        }

        ArmoryRecord record = data.get(entry.record());
        if (toCase) {
            if (record == null || !entry.line().whole() || !Homecoming.toCase(player.server, record, entry.pieces())) {
                com.starkarmory.recall.RecallFx.say(player, "message.starkarmory.deposit_no_case");
                return false;
            }
        } else {
            List<ItemStack> items = NanoReactors.asItems(entry.pieces().stream().map(ItemStack::copy).toList());
            if (player.getInventory().items.stream().filter(ItemStack::isEmpty).count() < items.size()) {
                com.starkarmory.recall.RecallFx.say(player, "message.starkarmory.deposit_no_room", items.size());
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

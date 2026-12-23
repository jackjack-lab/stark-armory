package com.starkarmory.protocol;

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
    private static final int CORE_REACH = 6;

    private DepositTerminal() {
    }

    public static void open(ServerPlayer player) {
        if (mayUse(player)) {
            ModNetwork.sendToPlayer(
                player, new OpenDepositPacket(ArmorySavedData.get(player.server).depositOf(player.getUUID()).stream().map(SuitDeposit::line).toList())
            );
        }
    }

    private static boolean mayUse(ServerPlayer player) {
        if (player.getInventory().hasAnyMatching(stack -> stack.is(ModItems.ARMORY_TABLET.get()))) {
            return true;
        }

        BlockPos at = player.blockPosition();
        return BlockPos.betweenClosedStream(at.offset(-CORE_REACH, -CORE_REACH, -CORE_REACH), at.offset(CORE_REACH, CORE_REACH, CORE_REACH))
            .anyMatch(pos -> player.level().isLoaded(pos) && player.level().getBlockState(pos).is(ModBlocks.JARVIS_CORE.get()));
    }

    /** True if the suit left the deposit. */
    public static boolean claim(ServerPlayer player, UUID id, boolean toCase) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        SuitDeposit entry = data.deposited(id);
        if (entry == null || !entry.owner().equals(player.getUUID()) || !mayUse(player)) {
            return false;
        }

        ArmoryRecord record = data.get(entry.record());
        if (toCase) {
            if (record == null || !entry.line().whole() || !Homecoming.toCase(player.server, record, entry.pieces())) {
                player.displayClientMessage(Component.translatable("message.starkarmory.deposit_no_case"), true);
                return false;
            }
        } else {
            if (player.getInventory().items.stream().filter(ItemStack::isEmpty).count() < entry.pieces().size()) {
                player.displayClientMessage(Component.translatable("message.starkarmory.deposit_no_room", entry.pieces().size()), true);
                return false;
            }

            entry.pieces().forEach(stack -> player.getInventory().add(stack.copy()));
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

package com.starksolution.armory;

import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.item.RecallBraceletsItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.RecallImplant;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.DeployType;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class SuitRegistration {
    private SuitRegistration() {
    }

    public static boolean fromCase(ServerPlayer player, HallOfArmorBlockEntity hall) {
        SuitRack rack = hall.rack();
        SuitDefinition suit = rack.suit();
        if (suit != null && rack.isComplete()) {
            ArmorySavedData data = ArmorySavedData.get(player.server);
            UUID existing = SuitIds.common(rack.stacks());
            ArmoryRecord record = data.get(existing);
            if (record != null) {
                if (record.owner().equals(player.getUUID())) {
                    return false;
                }

                tell(player, "message.starkarmory.suit_registered_other");
                return true;
            } else {
                if (!canRegister(player, suit)) {
                    tell(player, "message.starkarmory.implant_required");
                    return true;
                }

                UUID id = existing != null ? existing : UUID.randomUUID();

                for (ItemStack stack : rack.stacks()) {
                    SuitIds.stamp(stack, id);
                }

                record = data.create(id, player.getUUID(), suit);
                record.setHall(player.level().dimension(), hall.getBlockPos(), rack.stacks());
                data.changed(record);
                hall.piecesEdited();
                registered(player, suit, id, data);
                return true;
            }
        } else {
            return false;
        }
    }

    public static void fromInventory(ServerPlayer player, ItemStack held) {
        if (held.getItem() instanceof SuitArmorItem item) {
            SuitDefinition var14 = item.definition();
            ArmorySavedData data = ArmorySavedData.get(player.server);
            ArmoryRecord known = data.get(SuitIds.get(held));
            if (known != null) {
                tell(
                    player,
                    known.owner().equals(player.getUUID()) ? "message.starkarmory.suit_already_registered" : "message.starkarmory.suit_registered_other"
                );
            } else if (!canRegister(player, var14)) {
                tell(player, "message.starkarmory.implant_required");
            } else {
                List<ItemStack> pieces = new ArrayList<>();
                boolean allWorn = true;

                for (EquipmentSlot slot : SuitRack.SLOTS) {
                    ItemStack worn = player.getItemBySlot(slot);
                    ItemStack piece = free(worn, var14, slot, data) ? worn : carried(player, var14, slot, data);
                    if (piece == null) {
                        tell(player, "message.starkarmory.suit_register_incomplete");
                        return;
                    }

                    allWorn &= piece == worn;
                    pieces.add(piece);
                }

                UUID id = UUID.randomUUID();

                for (ItemStack stack : pieces) {
                    SuitIds.stamp(stack, id);
                }

                ArmoryRecord record = data.create(id, player.getUUID(), var14);
                if (allWorn) {
                    record.setWorn(player.getUUID(), player.level().dimension(), player.blockPosition());
                } else {
                    record.setLoose(player.level().dimension(), player.blockPosition());
                }

                record.takeSnapshot(pieces);
                data.changed(record);
                registered(player, var14, id, data);
            }
        }
    }

    private static boolean canRegister(ServerPlayer player, SuitDefinition suit) {
        return RecallImplant.has(player) || suit.deployType() == DeployType.AUTOCATCH && RecallBraceletsItem.carries(player);
    }

    @Nullable
    private static ItemStack carried(ServerPlayer player, SuitDefinition suit, EquipmentSlot slot, ArmorySavedData data) {
        for (ItemStack stack : player.getInventory().items) {
            if (free(stack, suit, slot, data)) {
                return stack;
            }
        }

        ItemStack offhand = player.getOffhandItem();
        return free(offhand, suit, slot, data) ? offhand : null;
    }

    private static boolean free(ItemStack stack, SuitDefinition suit, EquipmentSlot slot, ArmorySavedData data) {
        return stack.getItem() instanceof SuitArmorItem item
            && item.definition() == suit
            && item.getEquipmentSlot() == slot
            && SuitAssembly.isComplete(stack)
            && data.get(SuitIds.get(stack)) == null;
    }

    private static void registered(ServerPlayer player, SuitDefinition suit, UUID id, ArmorySavedData data) {
        StarkPlayerData.get(player).ifPresent(stark -> {
            if (stark.lastSuit() == null || data.get(stark.lastSuit()) == null) {
                stark.setLastSuit(id);
            }
        });
        ArmorySync.markDirty(player.getUUID());
        player.displayClientMessage(
            Component.translatable("message.starkarmory.suit_registered", Component.translatable(suit.translationKey()), data.owned(player.getUUID()).size()),
            true
        );
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), ModSounds.HUD_BEEP.get(), SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }
}

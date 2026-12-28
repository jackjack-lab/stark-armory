package com.starksolution.suit;

import com.starksolution.energy.SuitPowerHandler;
import com.starksolution.config.CommonConfig;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import java.util.EnumMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

public final class SuitDamage {
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<EquipmentSlot, Float> COVERAGE = Map.of(
        EquipmentSlot.HEAD, 0.15F, EquipmentSlot.CHEST, 0.4F, EquipmentSlot.LEGS, 0.3F, EquipmentSlot.FEET, 0.15F
    );
    /** Plating a piece loses for each point of damage it stops (30 before 3.8). */
    private static final float WEAR_PER_DAMAGE = 20.0F;
    /** Plating lost in a crash for each block per tick of speed (70 before 3.8). */
    private static final double WEAR_PER_CRASH_SPEED = 47.0;
    private static final float MIN_EFFECTIVENESS = 0.35F;

    private SuitDamage() {
    }

    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            EnumMap<EquipmentSlot, Float> weights = new EnumMap<>(EquipmentSlot.class);
            float coverage = 0.0F;

            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.getItem() instanceof SuitArmorItem && !SuitIntegrity.isDamaged(stack)) {
                    float effectiveness = 0.35F + 0.65F * SuitIntegrity.ratio(stack);
                    float weight = COVERAGE.get(slot) * effectiveness;
                    weights.put(slot, weight);
                    coverage += weight;
                }
            }

            if (!(coverage <= 0.0F)) {
                float absorbed = event.getAmount() * coverage * CommonConfig.SUIT_ABSORPTION.get().floatValue();
                if (!SuitPowerHandler.online(player)) {
                    absorbed *= CommonConfig.SUIT_OFF_PROTECTION.get().floatValue();
                }

                event.setAmount(event.getAmount() - absorbed);
                float wear = absorbed * WEAR_PER_DAMAGE * CommonConfig.SUIT_WEAR_MULTIPLIER.get().floatValue();

                for (Entry<EquipmentSlot, Float> entry : weights.entrySet()) {
                    wear(player, entry.getKey(), Math.round(wear * entry.getValue() / coverage));
                }
            }
        }
    }

    public static void crash(ServerPlayer player, double speed) {
        int loss = (int)Math.round(speed * WEAR_PER_CRASH_SPEED * CommonConfig.SUIT_WEAR_MULTIPLIER.get());
        wear(player, EquipmentSlot.HEAD, loss / 2);
        wear(player, EquipmentSlot.CHEST, loss);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SUIT_CRASH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.crash"), true));
    }

    public static void wear(ServerPlayer player, EquipmentSlot slot, int loss) {
        ItemStack stack = player.getItemBySlot(slot);
        if (loss > 0 && stack.getItem() instanceof SuitArmorItem && !SuitIntegrity.isDamaged(stack)) {
            int remaining = SuitIntegrity.get(stack) - loss;
            if (remaining > 0) {
                SuitIntegrity.set(stack, remaining);
            } else {
                SuitIntegrity.setDamaged(stack, true);
                if (NanoReactors.isPiece(stack)) {
                    // Nanites do not fall off: the piece stays, but protects nothing until it is rebuilt.
                    ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.nano_piece_down", stack.getHoverName()), true));
                } else {
                    detach(player, slot);
                }
            }
        }
    }

    public static void detach(ServerPlayer player, EquipmentSlot slot) {
        ItemStack piece = player.getItemBySlot(slot).copy();
        player.setItemSlot(slot, ItemStack.EMPTY);
        giveOrDrop(player, piece);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SPARKS.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.piece_detached", piece.getHoverName()), true));
    }

    public static void ejectDamaged(ServerPlayer player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof SuitArmorItem && !NanoReactors.isPiece(stack) && SuitIntegrity.isDamaged(stack)) {
                detach(player, slot);
            }
        }
    }

    public static void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}

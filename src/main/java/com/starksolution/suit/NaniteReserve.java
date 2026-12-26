package com.starksolution.suit;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.AbilityTuning;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * The nanites a suit keeps for building: suits with a "nanites" passive have that many. A shape that stays out only borrows
 * them, a shape that is thrown away or a repair uses them up; they grow back out of combat.
 */
public final class NaniteReserve {
    private static final String TAG = "Nanites";
    private static final int REGROW_TICKS = 10;
    private static final int CALM_TICKS = 100;

    private NaniteReserve() {
    }

    public static int max(SuitDefinition suit) {
        return Math.round(AbilityTuning.passive(suit, "nanites", 0.0F));
    }

    public static int cost(SuitDefinition suit, Ability ability) {
        return max(suit) == 0 ? 0 : Math.round(AbilityTuning.value(suit, ability, "nanites", 0.0F));
    }

    private static int stored(SuitDefinition suit, ItemStack chest) {
        int max = max(suit);
        return chest.getTag() != null && chest.getTag().contains(TAG) ? Math.min(max, chest.getTag().getInt(TAG)) : max;
    }

    /** What is left to build with, without the shapes that are out. */
    public static int free(SuitDefinition suit, ItemStack chest) {
        int free = stored(suit, chest);
        for (Ability ability : AbilityToggles.active(chest)) {
            free -= cost(suit, ability);
        }

        return Math.max(0, free);
    }

    public static void use(SuitDefinition suit, ItemStack chest, int amount) {
        if (amount > 0) {
            chest.getOrCreateTag().putInt(TAG, Math.max(0, stored(suit, chest) - amount));
        }
    }

    public static void tick(ServerPlayer player, SuitDefinition suit) {
        int max = max(suit);
        if (max > 0 && player.tickCount % REGROW_TICKS == 0 && SuitTraits.outOfCombat(player, CALM_TICKS)) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            int stored = stored(suit, chest);
            if (stored < max) {
                chest.getOrCreateTag().putInt(TAG, stored + 1);
            }
        }
    }
}

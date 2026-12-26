package com.starksolution.ability;

import com.starksolution.ability.impl.NanoBladesAbility;
import com.starksolution.ability.impl.NanoShieldAbility;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitCapabilities;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What each hand of a suit is doing: only one that is there and holds nothing can fire. */
public final class Hands {
    private Hands() {
    }

    /** The blade is worn on the right arm, the shield on the left one. */
    public static boolean ready(LivingEntity wearer, boolean left) {
        return SuitCapabilities.of(wearer).arm(left) && !away(wearer, left) && !(left ? NanoShieldAbility.up(wearer) : blade(wearer));
    }

    /** The glove, or the whole arm, has been sent flying. */
    public static boolean away(LivingEntity wearer, boolean left) {
        ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        return SuitAssembly.isLaunched(chest, left ? SuitPiece.LEFT_GLOVE : SuitPiece.RIGHT_GLOVE)
            || SuitAssembly.isLaunched(chest, left ? SuitPiece.LEFT_ARM : SuitPiece.RIGHT_ARM);
    }

    private static boolean blade(LivingEntity wearer) {
        ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof SuitArmorItem && AbilityToggles.anyActive(chest, NanoBladesAbility.class) && SuitCapabilities.fullSuit(wearer) != null;
    }

    /** What to tell somebody who asks a hand to fire while it cannot. A mech has hands of its own. */
    @Nullable
    public static Component busy(LivingEntity wearer, boolean left) {
        return ready(wearer, left) || SuitAccess.drivenMech(wearer) != null
            ? null
            : Component.translatable(left ? "hud.starkarmory.ability.left_hand_busy" : "hud.starkarmory.ability.right_hand_busy");
    }
}

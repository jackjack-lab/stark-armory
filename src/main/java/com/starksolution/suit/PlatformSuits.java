package com.starksolution.suit;

import com.starksolution.config.CommonConfig;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import com.starksolution.item.SuitArmorItem;

/** The first suits have no way of closing by themselves: machines have to screw them on and off. */
public final class PlatformSuits {
    private static final Set<String> IDS = Set.of("mark_1", "mark_2", "mark_3", "mark_4", "mark_6", "war_machine_mk1");

    private PlatformSuits() {
    }

    public static boolean needs(@Nullable SuitDefinition suit) {
        return suit != null && IDS.contains(suit.id()) && CommonConfig.PLATFORM_REQUIRED.get();
    }

    /** Whether the player has on even one piece only machines can take off. */
    public static boolean worn(Player player) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.isArmor() && needs(SuitArmorItem.suitIn(player, slot))) {
                return true;
            }
        }

        return false;
    }

    public static void refuse(Player player, boolean takingOff) {
        player.displayClientMessage(Component.translatable(takingOff ? "message.starkarmory.platform_to_remove" : "message.starkarmory.platform_to_wear"), true);
    }
}

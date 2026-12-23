package com.starkarmory.client.hud;

import com.starkarmory.config.ClientConfig;
import com.starkarmory.entity.MechEntity;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.suit.SuitAccess;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.suit.SuitDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class HudState {
    private static boolean hidden;

    private HudState() {
    }

    public static void toggleHidden() {
        hidden = !hidden;
    }

    public static boolean visorActive(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || hidden || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) {
            return false;
        }

        if (SuitAccess.drivenMech(player) != null) {
            return true;
        }

        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        return SuitCapabilities.mounted(player).helmet() && SuitBlackout.lit(player) && !SuitArmorItem.isFaceplateOpen(helmet);
    }

    @Nullable
    public static SuitDefinition helmetSuit(Minecraft mc) {
        if (mc.player == null) {
            return null;
        }

        MechEntity mech = SuitAccess.drivenMech(mc.player);
        return mech != null ? mech.suit() : SuitArmorItem.suitIn(mc.player, EquipmentSlot.HEAD);
    }

    public static int color(@Nullable SuitDefinition suit) {
        int configured = ClientConfig.HUD_COLOR.get();
        if (configured >= 0) {
            return configured;
        } else {
            return suit == null ? 5232895 : suit.hudStyle().color();
        }
    }
}

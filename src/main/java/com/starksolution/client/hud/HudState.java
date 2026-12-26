package com.starksolution.client.hud;

import net.minecraft.util.Mth;
import net.minecraft.client.gui.GuiGraphics;
import com.starksolution.client.render.NanoFormation;
import com.starksolution.config.ClientConfig;
import com.starksolution.entity.MechEntity;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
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

    /** 0 = the helmet is off the face, 1 = all there. The picture of the HUD grows and shrinks with a helmet of nanites. */
    public static float shut(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || SuitAccess.drivenMech(player) != null) {
            return 1.0F;
        }

        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.getItem() instanceof SuitArmorItem item && NanoFormation.retracts(item.definition())) {
            return 1.0F - NanoFormation.helmetOpen(player, helmet, NanoFormation.now());
        }

        return SuitArmorItem.isFaceplateOpen(helmet) ? 0.0F : 1.0F;
    }

    /** Only what the helmet already covers may be drawn, from the neck up. Closed again with GuiGraphics.disableScissor. */
    public static void cover(Minecraft mc, GuiGraphics graphics, int width, int height) {
        graphics.enableScissor(0, Math.round(height * (1.0F - shut(mc))), width, height);
    }

    /** The bright edge of the nanites crossing the view. */
    public static void edge(Minecraft mc, GuiGraphics graphics, int width, int height, int color) {
        float shut = shut(mc);
        if (shut > 0.0F && shut < 1.0F) {
            int edge = Math.round(height * (1.0F - shut));
            int cell = 5;
            for (int x = 0; x < width; x += cell) {
                int shade = Mth.murmurHash3Mixer(x * 31 + 7) & 0x7FFFFFFF;
                int rise = shade % 14;
                graphics.fill(x, edge - rise, x + cell - 1, edge - rise + 3, HudWidgets.argb(color, 235));
                graphics.fill(x, edge - rise + 4, x + cell - 1, edge + 8 + shade / 14 % 12, HudWidgets.argb(0x14181E, 170));
            }
        }
    }

    public static boolean visorActive(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || hidden || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) {
            return false;
        }

        if (SuitAccess.drivenMech(player) != null) {
            return true;
        }

        return SuitCapabilities.mounted(player).helmet() && SuitBlackout.lit(player) && shut(mc) > 0.0F;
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
            return suit == null ? 5232895 : suit.mech() ? MechHud.COLOR : suit.hudStyle().color();
        }
    }
}

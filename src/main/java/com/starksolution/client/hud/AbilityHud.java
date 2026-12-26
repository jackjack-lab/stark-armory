package com.starksolution.client.hud;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.InputType;
import com.starksolution.ability.ModAbilities;
import com.starksolution.client.ability.AbilityCooldowns;
import com.starksolution.client.ability.ActionPoses;
import com.starksolution.client.ability.ClientAbilities;
import com.starksolution.client.input.SuitKeys;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class AbilityHud {
    private static final int SLOT = 20;
    private static final int GAP = 4;
    private static final int HAND_BAR = 22;

    private AbilityHud() {
    }

    public static void render(GuiGraphics graphics, Font font, LocalPlayer player, int width, int height, int cx, int cy, int color, float partialTick) {
        SuitDefinition suit = SuitAccess.active(player);
        if (suit != null) {
            List<AbilityHud.Slot> slots = new ArrayList<>(4);
            add(slots, ModAbilities.forSlot(suit, AbilitySlot.REPULSOR), SuitKeys.REPULSOR);
            add(slots, ModAbilities.forSlot(suit, AbilitySlot.UNIBEAM), SuitKeys.UNIBEAM);
            add(slots, ModAbilities.forSlot(suit, AbilitySlot.MISSILES), SuitKeys.MISSILES);
            add(slots, ClientAbilities.selected(suit), SuitKeys.WHEEL);
            slots.removeIf(slot -> !SuitAccess.allows(player, slot.ability));
            ItemStack chest = SuitAccess.reactor(player);
            int x = width - 10 - slots.size() * 24 + 4;
            int y = height - 42;

            for (AbilityHud.Slot slot : slots) {
                drawSlot(graphics, font, slot, chest, x, y, color, partialTick);
                x += 24;
            }

            drawCharge(graphics, player, cx, cy, color, partialTick);
        }
    }

    private static void add(List<AbilityHud.Slot> slots, @Nullable Ability ability, KeyMapping key) {
        if (ability != null) {
            slots.add(new AbilityHud.Slot(ability, key));
        }
    }

    private static void drawSlot(GuiGraphics graphics, Font font, AbilityHud.Slot slot, ItemStack chest, int x, int y, int color, float partialTick) {
        boolean on = slot.ability.input() == InputType.TOGGLE && AbilityToggles.isOn(chest, slot.ability);
        graphics.fill(x, y, x + 20, y + 20, on ? HudWidgets.argb(color, 64) : 1342177280);
        outline(graphics, x, y, HudWidgets.argb(color, on ? 255 : 128));
        graphics.setColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
        graphics.blit(slot.ability.icon(), x + 2, y + 2, 16, 16, 0.0F, 0.0F, 32, 32, 32, 32);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        float cooldown = AbilityCooldowns.fraction(slot.ability, partialTick);
        if (cooldown > 0.0F) {
            int covered = Math.max(1, Math.round(20.0F * cooldown));
            graphics.fill(x + 1, y + 20 - covered, x + 20 - 1, y + 20 - 1, -1342177280);
        }

        String label = slot.key.getTranslatedKeyMessage().getString();
        if (label.length() > 3) {
            label = label.substring(0, 3);
        }

        graphics.drawCenteredString(font, label, x + 10, y + 20 + 2, HudWidgets.argb(color, 192));
    }

    private static void outline(GuiGraphics graphics, int x, int y, int argb) {
        graphics.fill(x, y, x + 20, y + 1, argb);
        graphics.fill(x, y + 20 - 1, x + 20, y + 20, argb);
        graphics.fill(x, y + 1, x + 1, y + 20 - 1, argb);
        graphics.fill(x + 20 - 1, y + 1, x + 20, y + 20 - 1, argb);
    }

    private static void drawCharge(GuiGraphics graphics, LocalPlayer player, int cx, int cy, int color, float partialTick) {
        if (ClientAbilities.aiming()) {
            hand(graphics, player, false, cx + 2, cy + 14, color, partialTick);
            hand(graphics, player, true, cx - 2 - HAND_BAR, cy + 14, color, partialTick);
        } else if (ClientAbilities.charging() != null) {
            float progress = ClientAbilities.chargeProgress();
            int barWidth = 40;
            int x = cx - barWidth / 2;
            int y = cy + 14;
            graphics.fill(x, y, x + barWidth, y + 3, 1610612736);
            int fillColor = progress >= 1.0F ? -1 : HudWidgets.argb(color, 224);
            graphics.fill(x, y, x + Math.round(barWidth * progress), y + 3, fillColor);
        }
    }

    /** A bar for each palm, filling from the crosshair outwards; the line below marks the one that fires next. */
    private static void hand(GuiGraphics graphics, LocalPlayer player, boolean left, int x, int y, int color, float partialTick) {
        if (ActionPoses.aiming(player, left)) {
            float charge = ActionPoses.charge(player, left, partialTick);
            int filled = Math.round(HAND_BAR * charge);
            int from = left ? x + HAND_BAR - filled : x;
            graphics.fill(x, y, x + HAND_BAR, y + 3, 1610612736);
            graphics.fill(from, y, from + filled, y + 3, charge >= 1.0F ? -1 : HudWidgets.argb(color, 224));
            if (ActionPoses.nextLeft(player) == left) {
                graphics.fill(x, y + 4, x + HAND_BAR, y + 5, HudWidgets.argb(color, 224));
            }
        }
    }

    private record Slot(Ability ability, KeyMapping key) {
    }
}

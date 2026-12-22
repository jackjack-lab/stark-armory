package com.starkarmory.client.hud;

import com.starkarmory.entity.MechEntity;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.suit.SuitAccess;
import com.starkarmory.suit.SuitIntegrity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class HudWidgets {
    static final int WARNING_COLOR = 16766287;
    static final int DANGER_COLOR = 16734799;
    private static final int GOOD_COLOR = 6094730;
    private static final String[] COMPASS_POINTS = new String[]{"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    private HudWidgets() {
    }

    public static int argb(int rgb, int alpha) {
        return alpha << 24 | rgb & 16777215;
    }

    static void crosshair(GuiGraphics graphics, int cx, int cy, int color) {
        int main = argb(color, 224);
        graphics.fill(cx, cy, cx + 1, cy + 1, main);
        graphics.fill(cx - 7, cy, cx - 3, cy + 1, main);
        graphics.fill(cx + 4, cy, cx + 8, cy + 1, main);
        graphics.fill(cx, cy - 7, cx + 1, cy - 3, main);
        graphics.fill(cx, cy + 4, cx + 1, cy + 8, main);
        int faint = argb(color, 128);
        int d = 11;
        int len = 3;

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = cx + sx * d;
                int y = cy + sy * d;
                graphics.fill(Math.min(x, x - sx * len), y, Math.max(x, x - sx * len) + 1, y + 1, faint);
                graphics.fill(x, Math.min(y, y - sy * len), x + 1, Math.max(y, y - sy * len) + 1, faint);
            }
        }
    }

    static void compass(GuiGraphics graphics, Font font, int cx, int y, float yaw, int color) {
        int halfWidth = 70;
        float pixelsPerDegree = 1.2F;
        float heading = Mth.positiveModulo(yaw + 180.0F, 360.0F);
        int baseline = y + 10;
        graphics.fill(cx - halfWidth, baseline, cx + halfWidth, baseline + 1, argb(color, 112));
        float span = halfWidth / pixelsPerDegree;
        int first = Mth.floor((heading - span) / 5.0F) * 5;

        for (int degree = first; degree <= heading + span; degree += 5) {
            int x = Math.round(cx + (degree - heading) * pixelsPerDegree);
            if (x >= cx - halfWidth && x <= cx + halfWidth) {
                int normalized = Math.floorMod(degree, 360);
                boolean major = normalized % 45 == 0;
                int tick = major ? 5 : (normalized % 15 == 0 ? 3 : 1);
                graphics.fill(x, baseline - tick, x + 1, baseline, argb(color, major ? 255 : 144));
                if (major) {
                    Component label = Component.translatable("hud.starkarmory.compass." + COMPASS_POINTS[normalized / 45]);
                    graphics.drawCenteredString(font, label, x, y - 2, argb(color, 255));
                }
            }
        }

        graphics.fill(cx, baseline - 2, cx + 1, baseline + 4, argb(16777215, 255));
        graphics.drawCenteredString(font, String.format("%03d", Math.round(heading) % 360), cx, baseline + 5, argb(color, 255));
    }

    static void verticalBar(GuiGraphics graphics, int x, int y, int width, int height, float ratio, int rgb) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, argb(rgb, 64));
        int filled = Math.round(height * Mth.clamp(ratio, 0.0F, 1.0F));
        graphics.fill(x, y + height - filled, x + width, y + height, argb(rgb, 224));

        for (int i = 1; i < 10; i++) {
            int tickY = y + height - Math.round(height * i / 10.0F);
            graphics.fill(x - 3, tickY, x - 1, tickY + 1, argb(rgb, 144));
        }
    }

    static void silhouette(GuiGraphics graphics, int x, int y, Player player) {
        MechEntity mech = SuitAccess.drivenMech(player);
        int whole = mech == null ? 0 : ratioColor(mech.getHealth() / mech.getMaxHealth());
        int head = mech != null ? whole : integrityColor(player.getItemBySlot(EquipmentSlot.HEAD));
        int chest = mech != null ? whole : integrityColor(player.getItemBySlot(EquipmentSlot.CHEST));
        int legs = mech != null ? whole : integrityColor(player.getItemBySlot(EquipmentSlot.LEGS));
        int feet = mech != null ? whole : integrityColor(player.getItemBySlot(EquipmentSlot.FEET));
        graphics.fill(x + 5, y, x + 11, y + 6, head);
        graphics.fill(x + 4, y + 7, x + 12, y + 17, chest);
        graphics.fill(x, y + 7, x + 3, y + 17, chest);
        graphics.fill(x + 13, y + 7, x + 16, y + 17, chest);
        graphics.fill(x + 4, y + 18, x + 7, y + 26, legs);
        graphics.fill(x + 9, y + 18, x + 12, y + 26, legs);
        graphics.fill(x + 4, y + 27, x + 7, y + 30, feet);
        graphics.fill(x + 9, y + 27, x + 12, y + 30, feet);
    }

    static int integrityColor(ItemStack stack) {
        return !(stack.getItem() instanceof SuitArmorItem) ? argb(16777215, 48) : ratioColor(SuitIntegrity.ratio(stack));
    }

    static int ratioColor(float ratio) {
        int rgb = ratio >= 0.5F ? 6094730 : (ratio >= 0.2F ? 16766287 : 16734799);
        return argb(rgb, 208);
    }

    static int levelColor(float ratio, int normal) {
        return ratio > 0.5F ? normal : (ratio > 0.2F ? 16766287 : 16734799);
    }
}

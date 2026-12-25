package com.starkarmory.client.hud;

import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.flight.Attitude;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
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

    /** Three quarters of the usual size, for what is only a reminder. */
    public static void small(GuiGraphics graphics, Font font, Component text, float x, float y, int rgb, int alpha) {
        if (alpha < 8) {
            return;
        }

        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(0.75F, 0.75F, 1.0F);
        graphics.drawString(font, text, 0, 0, argb(rgb, alpha), true);
        graphics.pose().popPose();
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

    /** The real horizon behind the crosshair, with a mark towards the ground: the only way to tell up from down when flying free. */
    static void horizon(GuiGraphics graphics, Font font, int cx, int cy, Attitude attitude, int color) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(cx + 0.5F, cy + 0.5F, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(-attitude.bank()));
        for (int degrees = -90; degrees <= 90; degrees += 15) {
            float y = (degrees + attitude.pitch()) * -1.4F;
            if (Math.abs(y) <= 48.0F) {
                int line = Math.round(y);
                boolean level = degrees == 0;
                int alpha = level ? 208 : 112;
                int inner = level ? 26 : 34;
                int outer = level ? 62 : 46;
                graphics.fill(-outer, line, -inner, line + 1, argb(color, alpha));
                graphics.fill(inner, line, outer, line + 1, argb(color, alpha));
                if (!level) {
                    // The short ends point to the horizon.
                    int end = degrees > 0 ? 3 : -3;
                    graphics.fill(-outer, Math.min(line, line + end), -outer + 1, Math.max(line, line + end), argb(color, alpha));
                    graphics.fill(outer - 1, Math.min(line, line + end), outer, Math.max(line, line + end), argb(color, alpha));
                }
            }
        }

        graphics.fill(-1, 54, 1, 58, argb(color, 208));
        pose.popPose();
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
        if (mech == null) {
            PieceHud.draw(graphics, x, y, player);
            return;
        }

        int whole = ratioColor(mech.getHealth() / mech.getMaxHealth());
        graphics.fill(x + 5, y, x + 11, y + 6, whole);
        graphics.fill(x + 4, y + 7, x + 12, y + 17, whole);
        graphics.fill(x, y + 7, x + 3, y + 17, whole);
        graphics.fill(x + 13, y + 7, x + 16, y + 17, whole);
        graphics.fill(x + 4, y + 18, x + 7, y + 30, whole);
        graphics.fill(x + 9, y + 18, x + 12, y + 30, whole);
    }

    /** The sign of a reactor that fills by itself: a ring with an arrow head and a spark inside, pulsing while it works. 7 pixels wide. */
    static void selfCharge(GuiGraphics graphics, int x, int y, int rgb, float ratio, int age) {
        String[] rows = {"..###.#", ".#...##", "#..#.##", "#.###.#", "#..#..#", ".#...#.", "..###.."};
        int alpha = ratio < 0.999F ? 150 + Math.round(100.0F * Mth.sin(age * 0.2F)) : 130;
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < 7; column++) {
                if (rows[row].charAt(column) == '#') {
                    graphics.fill(x + column, y + row, x + column + 1, y + row + 1, argb(rgb, alpha));
                }
            }
        }
    }

    /** Whether the reactor in the chest is one of those, and is what feeds the suit. */
    static boolean selfCharging(Player player) {
        return StarkPlayerData.get(player).map(data -> data.reactor().selfCharging()).orElse(false);
    }

    static int ratioColor(float ratio) {
        int rgb = ratio >= 0.5F ? 6094730 : (ratio >= 0.2F ? 16766287 : 16734799);
        return argb(rgb, 208);
    }

    static int levelColor(float ratio, int normal) {
        return ratio > 0.5F ? normal : (ratio > 0.2F ? 16766287 : 16734799);
    }
}

package com.starksolution.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class HoloStyle {
    public static final int BACKGROUND = -267709414;
    public static final int PANEL = -1072552912;
    public static final int EDGE = -13730151;
    public static final int ACCENT = -11544321;
    public static final int TEXT = -2558721;
    public static final int MUTED = -8743260;
    public static final int GOOD = -10682486;
    public static final int BAD = -42417;
    public static final int WARN = -10929;
    public static final int RARE = -4158209;

    private HoloStyle() {
    }

    public static void window(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, -267709414);
        graphics.renderOutline(x, y, width, height, -13730151);
        int len = 10;
        graphics.fill(x, y, x + len, y + 2, -11544321);
        graphics.fill(x, y, x + 2, y + len, -11544321);
        graphics.fill(x + width - len, y, x + width, y + 2, -11544321);
        graphics.fill(x + width - 2, y, x + width, y + len, -11544321);
        graphics.fill(x, y + height - 2, x + len, y + height, -11544321);
        graphics.fill(x, y + height - len, x + 2, y + height, -11544321);
        graphics.fill(x + width - len, y + height - 2, x + width, y + height, -11544321);
        graphics.fill(x + width - 2, y + height - len, x + width, y + height, -11544321);
    }

    public static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, -1072552912);
        graphics.renderOutline(x, y, width, height, -2144436583);
    }

    public static void slot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, -16115166);
        graphics.renderOutline(x - 1, y - 1, 18, 18, -13730151);
    }

    public static void slots(GuiGraphics graphics, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                slot(graphics, x + col * 18, y + row * 18);
            }
        }
    }

    public static void playerInventory(GuiGraphics graphics, int x, int y) {
        slots(graphics, x, y, 9, 3);
        slots(graphics, x, y + 58, 9, 1);
    }

    public static void bar(GuiGraphics graphics, int x, int y, int width, int height, float ratio, int color) {
        graphics.fill(x, y, x + width, y + height, -16248296);
        int filled = Math.round(width * Mth.clamp(ratio, 0.0F, 1.0F));
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + height, color);
        }

        graphics.renderOutline(x - 1, y - 1, width + 2, height + 2, -2144436583);
    }

    public static void arrow(GuiGraphics graphics, int x, int y, float ratio) {
        int length = 22;
        int filled = Math.round(length * Mth.clamp(ratio, 0.0F, 1.0F));

        for (int i = 0; i < length; i++) {
            int half = i < length - 6 ? 1 : length - i;
            int color = i < filled ? -11544321 : -14401201;
            graphics.fill(x + i, y + 8 - half, x + i + 1, y + 8 + half, color);
        }
    }

    public static String time(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}

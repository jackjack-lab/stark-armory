package com.starksolution.client.hud;

import com.starksolution.config.ClientConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The writing of the HUD: with a thin dark outline that keeps it readable over the sky, the snow and the shaders. */
public final class HudText {
    private HudText() {
    }

    public static int draw(GuiGraphics graphics, Font font, String text, int x, int y, int color, boolean shadow) {
        return draw(graphics, font, FormattedCharSequence.forward(text, net.minecraft.network.chat.Style.EMPTY), x, y, color, shadow);
    }

    public static int draw(GuiGraphics graphics, Font font, Component text, int x, int y, int color, boolean shadow) {
        return draw(graphics, font, text.getVisualOrderText(), x, y, color, shadow);
    }

    public static int draw(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        if (!ClientConfig.VISOR_DETAILS.get()) {
            return graphics.drawString(font, text, x, y, color, shadow);
        }

        int alpha = color >>> 24 == 0 ? 255 : color >>> 24;
        int outline = Math.round(alpha * 0.55F) << 24 | 0x05080C;
        graphics.drawString(font, text, x - 1, y, outline, false);
        graphics.drawString(font, text, x + 1, y, outline, false);
        graphics.drawString(font, text, x, y - 1, outline, false);
        graphics.drawString(font, text, x, y + 1, outline, false);
        return graphics.drawString(font, text, x, y, color, false);
    }
}

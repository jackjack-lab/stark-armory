package com.starksolution.client.hud;

import com.starksolution.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;

public final class HudMessages {
    private static final int LIFETIME = 100;
    private static final int FADE = 20;
    private static final int MAX_LINES = 4;
    private static final int ALERT_COLOR = 16734799;
    private static final Deque<HudMessages.Message> MESSAGES = new ArrayDeque<>();
    private static long clock;

    private HudMessages() {
    }

    public static void add(Component text, boolean alert) {
        com.starksolution.client.voice.AssistantVoice.hear(text, alert);
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(alert ? ModSounds.HUD_ALERT.get() : ModSounds.HUD_BEEP.get(), 1.0F, alert ? 0.7F : 0.45F));
        if (!HudState.visorActive(mc)) {
            mc.gui.setOverlayMessage(text.copy().withStyle(alert ? ChatFormatting.RED : ChatFormatting.AQUA), false);
        } else {
            MESSAGES.addFirst(new HudMessages.Message(text, alert, clock));

            while (MESSAGES.size() > 4) {
                MESSAGES.removeLast();
            }
        }
    }

    public static void tick() {
        clock++;
        MESSAGES.removeIf(message -> clock - message.created > 100L);
    }

    public static void render(GuiGraphics graphics, Font font, int centerX, int bottomY, int color) {
        int line = 0;

        for (HudMessages.Message message : MESSAGES) {
            long age = clock - message.created;
            float alpha = age < 80L ? 1.0F : (float)(100L - age) / 20.0F;
            int a = (int)(alpha * 255.0F);
            if (a >= 8) {
                int rgb = message.alert ? 16734799 : color;
                graphics.drawCenteredString(font, message.text, centerX, bottomY - line * 11, a << 24 | rgb);
                line++;
            }
        }
    }

    public static void clear() {
        MESSAGES.clear();
    }

    private record Message(Component text, boolean alert, long created) {
    }
}

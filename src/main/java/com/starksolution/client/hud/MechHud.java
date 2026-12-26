package com.starksolution.client.hud;

import com.starksolution.entity.MechEntity;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;

/** What the pilot of a mech has in front: heavier lines, a picture of the machine arm by arm, and alarms that nobody can miss. */
public final class MechHud {
    public static final int COLOR = 0xFF6A2B;
    private static final int RED = 0xFF2A1E;
    private static final int GONE = 0x5A5A5A;
    private static final int ALARM_TICKS = 100;
    private static final int BEEP = 16;
    private static final float CRITICAL = 0.25F;
    private static int lostArms;
    private static boolean critical;
    private static int alarm;

    private MechHud() {
    }

    /** Listens for what breaks: every loss rings for five seconds. */
    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        MechEntity mech = player == null ? null : SuitAccess.drivenMech(player);
        if (mech == null) {
            lostArms = 0;
            critical = false;
            alarm = 0;
            return;
        }

        int lost = (mech.armBroken(0) ? 1 : 0) | (mech.armBroken(1) ? 2 : 0);
        boolean low = mech.getHealth() < mech.getMaxHealth() * CRITICAL;
        if ((lost & ~lostArms) != 0 || low && !critical) {
            alarm = ALARM_TICKS;
        }

        lostArms = lost;
        critical = low;
        if (alarm > 0 && alarm-- % BEEP == 0) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HUD_ALERT.get(), 0.8F, 0.7F));
        }
    }

    /** Four heavy corners around the view, and stripes that close in while something is wrong. */
    static void frame(GuiGraphics graphics, Font font, LocalPlayer player, MechEntity mech, int w, int h, int color) {
        int cx = w / 2;
        int cy = h / 2;
        int line = HudWidgets.argb(color, 200);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                bar(graphics, cx + sx * 74, cy + sy * 46, -sx * 22, sy * 3, line);
                bar(graphics, cx + sx * 74, cy + sy * 46, sx * 3, -sy * 14, line);
                bar(graphics, cx + sx * 9, cy + sy * 9, sx * 8, sy * 2, line);
                bar(graphics, cx + sx * 9, cy + sy * 9, sx * 2, sy * 8, line);
            }
        }

        boolean blink = player.tickCount / 5 % 2 == 0;
        int broken = (mech.armBroken(0) ? 1 : 0) + (mech.armBroken(1) ? 1 : 0);
        if ((alarm > 0 || critical) && blink) {
            for (int i = 0; i < 4; i++) {
                graphics.renderOutline(i, i, w - 2 * i, h - 2 * i, HudWidgets.argb(RED, 220 - i * 45));
            }
        }

        int y = cy + 54;
        if (broken > 0 && (blink || alarm == 0)) {
            String key = broken == 2 ? "both_arms" : mech.armBroken(0) ? "right_arm" : "left_arm";
            y = warning(graphics, font, Component.translatable("hud.starkarmory.mech_lost." + key), cx, y);
        }

        if (critical && blink) {
            warning(graphics, font, Component.translatable("hud.starkarmory.mech_critical"), cx, y);
        }
    }

    private static int warning(GuiGraphics graphics, Font font, Component text, int cx, int y) {
        int half = font.width(text) / 2 + 8;
        graphics.fill(cx - half, y - 3, cx + half, y + 11, HudWidgets.argb(RED, 150));
        graphics.renderOutline(cx - half, y - 3, 2 * half, 14, HudWidgets.argb(0xFFFFFF, 160));
        graphics.drawCenteredString(font, text, cx, y, 0xFFFFFFFF);
        return y + 18;
    }

    private static void bar(GuiGraphics graphics, int x, int y, int dx, int dy, int color) {
        graphics.fill(Math.min(x, x + dx), Math.min(y, y + dy), Math.max(x, x + dx), Math.max(y, y + dy), color);
    }

    /** The machine itself, broad shoulders and big fists: every arm has the color of its own state. 34 wide, 34 high. */
    static void icon(GuiGraphics graphics, int x, int y, Shape state) {
        int body = HudWidgets.ratioColor(state.health);
        graphics.fill(x + 14, y, x + 20, y + 5, body);
        graphics.fill(x + 8, y + 6, x + 26, y + 17, body);
        graphics.fill(x + 11, y + 18, x + 23, y + 21, body);
        graphics.fill(x + 9, y + 22, x + 15, y + 34, body);
        graphics.fill(x + 19, y + 22, x + 25, y + 34, body);
        graphics.fill(x + 15, y + 9, x + 19, y + 13, 0xFFFFFFFF);
        arm(graphics, x, y, state.right, state.blink);
        arm(graphics, x + 27, y, state.left, state.blink);
    }

    private static void arm(GuiGraphics graphics, int x, int y, float left, boolean blink) {
        int color = left <= 0.0F ? HudWidgets.argb(blink ? RED : GONE, blink ? 230 : 110) : HudWidgets.ratioColor(left);
        if (left <= 0.0F) {
            graphics.renderOutline(x, y + 5, 7, 9, color);
            graphics.renderOutline(x, y + 15, 7, 9, color);
        } else {
            graphics.fill(x, y + 5, x + 7, y + 14, color);
            graphics.fill(x, y + 15, x + 7, y + 24, color);
        }
    }

    static Shape state(MechEntity mech, int age) {
        return new Shape(mech.getHealth() / mech.getMaxHealth(), 1.0F - mech.armWear(0), 1.0F - mech.armWear(1), age / 5 % 2 == 0);
    }

    record Shape(float health, float right, float left, boolean blink) {
    }
}

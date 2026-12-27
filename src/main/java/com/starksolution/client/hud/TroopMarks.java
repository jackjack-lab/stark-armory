package com.starksolution.client.hud;

import com.starksolution.acheron.AcheronBoss;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.config.ClientConfig;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** What the glasses and the visors know about the Consortium: who is behind the wall, whether the base is looking for somebody, where a blow hurts. */
public final class TroopMarks {
    public static final double RANGE = 40.0;
    /** As far as the line about the base reaches. */
    private static final double BASE = 64.0;
    private static final int QUIET = 0xC48CFF;
    private static final int ALARM = 0xFF4030;

    private TroopMarks() {
    }

    /** The glasses always tell; a visor while its radar is on. */
    private static boolean seen(LocalPlayer player) {
        return GlassesHud.speaks(player) || ClientConfig.RADAR.get() && HudState.visorActive(Minecraft.getInstance());
    }

    /** Whether its outline shows through walls now. */
    public static boolean marked(Entity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && entity instanceof AcheronMob mob && mob.isAlive() && mob.distanceToSqr(player) < RANGE * RANGE && seen(player);
    }

    public static int color(Entity entity) {
        return entity instanceof AcheronMob mob && (mob.alerted() || mob instanceof AcheronBoss) ? ALARM : QUIET;
    }

    /** Where this kind is weak, in a few words. */
    public static Component weakness(AcheronKind kind) {
        return Component.translatable("hud.starkarmory.weak", Component.translatable("hud.starkarmory.weak." + kind.id()));
    }

    /** One line at the top, only near a base: how many are left and whether they are looking for somebody. */
    static void base(GuiGraphics graphics, Font font, LocalPlayer player, int width, int y, float open) {
        List<AcheronMob> troops = player.level().getEntitiesOfClass(AcheronMob.class, player.getBoundingBox().inflate(BASE), mob -> mob.isAlive() && !(mob instanceof AcheronBoss));
        int alpha = Math.round(255.0F * open);
        if (troops.isEmpty() || alpha < 8) {
            return;
        }

        boolean alarm = troops.stream().anyMatch(AcheronMob::alerted);
        long guards = troops.stream().filter(AcheronMob::defends).count();
        Component text = Component.translatable(alarm ? "hud.starkarmory.base.alarm" : "hud.starkarmory.base.quiet", guards);
        int x = (width - font.width(text)) / 2;
        if (alarm && player.tickCount / 8 % 2 == 0) {
            graphics.fill(x - 6, y - 3, x + font.width(text) + 6, y + 11, HudWidgets.argb(ALARM, Math.round(70.0F * open)));
        }

        HudText.draw(graphics, font, text, x, y, HudWidgets.argb(alarm ? ALARM : QUIET, alpha), true);
    }
}

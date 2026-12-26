package com.starksolution.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.config.ClientConfig;
import com.starksolution.flight.BoostPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** The three seconds before a boost: a ring that closes around the crosshair, with the count inside. */
public final class BoostRing {
    private static final int SEGMENTS = 48;
    private static final int RADIUS = 26;
    private static final float FADE = 8.0F;
    private static float since = FADE;

    private BoostRing() {
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        FlightVisuals.Entry entry = player == null || mc.options.hideGui ? null : FlightVisuals.get(player);
        if (entry == null) {
            since = FADE;
            return;
        }

        boolean charging = entry.boost() == BoostPhase.CHARGING;
        since = charging ? 0.0F : (entry.boost() == BoostPhase.ON ? since + mc.getDeltaFrameTime() : FADE);
        if (since >= FADE) {
            return;
        }

        int color = HudState.color(HudState.helmetSuit(mc));
        float charge = entry.charge(partialTick);
        // At the start the full ring bursts outwards.
        float burst = since / FADE;
        PoseStack pose = graphics.pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        pose.pushPose();
        pose.translate(width / 2.0F, height / 2.0F, 0.0F);
        float scale = ClientConfig.HUD_SCALE.get().floatValue() * (1.0F + burst * 0.9F);
        pose.scale(scale, scale, 1.0F);
        for (int i = 0; i < SEGMENTS; i++) {
            boolean lit = i < charge * SEGMENTS;
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 360.0F / SEGMENTS));
            int alpha = Math.round((lit ? 232 : 56) * (1.0F - burst));
            graphics.fill(-1, -RADIUS - (lit ? 3 : 1), 1, -RADIUS + 1, HudWidgets.argb(lit && charge > 0.95F ? 0xFFFFFF : color, alpha));
            pose.popPose();
        }

        if (charging) {
            int left = Mth.clamp(Mth.ceil((1.0F - charge) * entry.chargeTicks() / 20.0F), 1, 99);
            pose.pushPose();
            pose.translate(0.0F, RADIUS + 8.0F, 0.0F);
            pose.scale(1.5F, 1.5F, 1.0F);
            graphics.drawCenteredString(mc.font, Integer.toString(left), 0, 0, HudWidgets.argb(color, 255));
            pose.popPose();
        }

        pose.popPose();
        RenderSystem.disableBlend();
    }
}

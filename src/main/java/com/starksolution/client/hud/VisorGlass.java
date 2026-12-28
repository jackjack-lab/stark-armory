package com.starksolution.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.StarkSolution;
import com.starksolution.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The glass of the visor: its reflection at the edges. */
public final class VisorGlass {
    private static final ResourceLocation GLASS = StarkSolution.id("textures/gui/visor_glass.png");

    private VisorGlass() {
    }

    public static void render(GuiGraphics graphics, int width, int height, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !ClientConfig.VISOR_DETAILS.get()) {
            return;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0F, 1.0F, 1.0F, 0.16F);
        graphics.blit(GLASS, 0, 0, 0.0F, 0.0F, width, height, width, height);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}

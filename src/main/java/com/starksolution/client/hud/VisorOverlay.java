package com.starksolution.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.StarkSolution;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;

public final class VisorOverlay {
    private static final ResourceLocation TEXTURE = StarkSolution.id("textures/gui/hud_visor.png");
    private static final float ALPHA = 0.6F;

    private VisorOverlay() {
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (HudState.visorActive(mc)) {
            int color = HudState.color(HudState.helmetSuit(mc));
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.setColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 0.6F);
            HudState.cover(mc, graphics, width, height);
            graphics.blit(TEXTURE, 0, 0, 0.0F, 0.0F, width, height, width, height);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            VisorGlass.render(graphics, width, height, partialTick);
            graphics.disableScissor();
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
        }
    }
}

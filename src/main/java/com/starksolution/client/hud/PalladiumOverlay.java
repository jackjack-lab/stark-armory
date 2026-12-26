package com.starksolution.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.StarkSolution;
import com.starksolution.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.gui.overlay.ForgeGui;

public final class PalladiumOverlay {
    private static final ResourceLocation TEXTURE = StarkSolution.id("textures/gui/palladium_veins.png");

    private PalladiumOverlay() {
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && !mc.options.hideGui) {
            MobEffectInstance effect = player.getEffect(ModEffects.PALLADIUM_POISONING.get());
            if (effect != null) {
                float pulse = 0.85F + 0.15F * Mth.sin((player.tickCount + partialTick) * 0.08F);
                float alpha = (effect.getAmplifier() >= 1 ? 0.75F : 0.45F) * pulse;
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                graphics.setColor(0.36F, 0.3F, 0.42F, alpha);
                graphics.blit(TEXTURE, 0, 0, 0.0F, 0.0F, width, height, width, height);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.disableBlend();
            }
        }
    }
}

package com.starksolution.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.StarkSolution;
import com.starksolution.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

/** What sits on the glass of the visor: its reflection at the edges, rain and water running down it, frost high up. */
public final class VisorGlass {
    private static final ResourceLocation GLASS = StarkSolution.id("textures/gui/visor_glass.png");
    private static final ResourceLocation DROPS = StarkSolution.id("textures/gui/visor_drops.png");
    private static final ResourceLocation FROST = StarkSolution.id("textures/gui/visor_frost.png");
    private static final int TILE = 256;
    /** Where the air gets cold enough to freeze on the glass, and where it covers its edges. */
    private static final double COLD_FROM = 170.0;
    private static final double COLD_FULL = 280.0;
    private static float rain;
    private static float wet;
    private static float wash;
    private static float frost;
    private static boolean underWater;
    private static double lastTime = -1.0;
    private static float scroll;

    private VisorGlass() {
    }

    public static void render(GuiGraphics graphics, int width, int height, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !ClientConfig.VISOR_DETAILS.get()) {
            return;
        }

        double now = mc.level.getGameTime() + partialTick;
        // Drawn only in first person: the time spent looking from outside counts too, or the water would stay on the glass.
        float step = lastTime < 0.0 ? 0.0F : (float)Mth.clamp(now - lastTime, 0.0, 1200.0);
        lastTime = now;
        update(mc, step);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        float glass = 0.16F + 0.1F * wet;
        graphics.setColor(1.0F, 1.0F, 1.0F, glass);
        graphics.blit(GLASS, 0, 0, 0.0F, 0.0F, width, height, width, height);
        if (frost > 0.01F) {
            graphics.setColor(1.0F, 1.0F, 1.0F, frost * 0.8F);
            graphics.blit(FROST, 0, 0, 0.0F, 0.0F, width, height, width, height);
        }

        float drops = Math.max(rain * 0.7F, wet);
        if (drops > 0.01F && !underWater) {
            graphics.setColor(1.0F, 1.0F, 1.0F, drops * 0.75F);
            // The drops run down the glass, faster as long as there is a lot of water on it.
            int offset = Mth.floor(scroll) % TILE;
            graphics.blit(DROPS, 0, -TILE + offset, 0.0F, 0.0F, width, height + TILE, TILE, TILE);
        }

        if (wash > 0.01F) {
            // The water still running off the whole glass.
            graphics.setColor(0.75F, 0.88F, 1.0F, wash * 0.35F);
            graphics.blit(DROPS, 0, 0, 0.0F, 0.0F, width, height, width / 3, height / 3);
            graphics.fill(0, 0, width, height, HudWidgets.argb(0xBFD8EE, Math.round(wash * 50.0F)));
        }

        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void update(Minecraft mc, float step) {
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        boolean inWater = mc.gameRenderer.getMainCamera().getFluidInCamera() == FogType.WATER;
        if (underWater && !inWater) {
            wet = 1.0F;
            wash = 1.0F;
        }

        underWater = inWater;
        boolean raining = ClientConfig.WEATHER_DETAILS.get() && mc.level.isRainingAt(BlockPos.containing(eye).above());
        rain = Mth.approach(rain, raining ? 1.0F : 0.0F, step * (raining ? 0.01F : 0.004F));
        wet = Mth.approach(wet, 0.0F, step / 90.0F);
        wash = Mth.approach(wash, 0.0F, step / 15.0F);
        float cold = ClientConfig.WEATHER_DETAILS.get() ? (float)Mth.clamp((eye.y - COLD_FROM) / (COLD_FULL - COLD_FROM), 0.0, 1.0) : 0.0F;
        // Frost builds up slowly and goes away a little faster.
        frost = Mth.approach(frost, cold, step * (cold > frost ? 0.004F : 0.008F));
        scroll += step * (0.25F + 1.5F * wet);
    }
}

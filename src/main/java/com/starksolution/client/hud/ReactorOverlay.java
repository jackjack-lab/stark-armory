package com.starksolution.client.hud;

import com.starksolution.suit.SuitCapabilities;
import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.energy.SuitPowerHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** What the reactor in the chest shows without a visor: its charge, a dark suit waiting for power, and the dark edges of an empty one. */
public final class ReactorOverlay {
    private static final ResourceLocation VIGNETTE = new ResourceLocation("textures/misc/vignette.png");
    private static float dark;

    private ReactorOverlay() {
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }

        ChestReactor reactor = StarkPlayerData.get(player).map(StarkPlayerData::reactor).orElse(null);
        if (reactor != null) {
            dark = Mth.lerp(0.05F, dark, reactor.exhausted() ? 1.0F : 0.0F);
            if (dark > 0.02F) {
                edges(graphics, width, height, dark * (0.9F + 0.1F * Mth.sin((player.tickCount + partialTick) * 0.12F)));
            }

            if (reactor.power() != ChestReactor.Power.ON) {
                waiting(graphics, mc, player, reactor, width, height);
            } else if (reactor.installed() && reactor.ratio() < 0.995F && !GlassesHud.speaks(player) && !HudState.visorActive(mc) && !SuitCapabilities.mounted(player).any()) {
                int color = HudWidgets.levelColor(reactor.ratio(), 0x9FE8FF);
                Component text = Component.translatable("hud.starkarmory.chest_reactor", Math.round(reactor.ratio() * 100.0F));
                if (reactor.selfCharging()) {
                    HudWidgets.selfCharge(graphics, width / 2 - 108 - mc.font.width(text), height - 12, color, reactor.ratio(), player.tickCount);
                }

                HudText.draw(graphics, mc.font, text, width / 2 - 98 - mc.font.width(text), height - 12, HudWidgets.argb(color, 210), true);
            }
        }
    }

    private static void waiting(GuiGraphics graphics, Minecraft mc, LocalPlayer player, ChestReactor reactor, int width, int height) {
        double goal = CommonConfig.SUIT_ON_AT.get();
        float ratio = SuitEnergy.ratio(player);
        boolean booting = reactor.power() == ChestReactor.Power.BOOTING;
        Component text = booting
            ? Component.translatable("hud.starkarmory.suit_booting")
            : Component.translatable("hud.starkarmory.suit_waiting", Math.round(ratio * 100.0F), SuitPowerHandler.percent(goal));
        int y = height - 96;
        int color = booting ? 0x9FE8FF : 0xFF6A5A;
        graphics.drawCenteredString(mc.font, text, width / 2, y, HudWidgets.argb(color, 200));
        int filled = (int)(80.0 * Mth.clamp(ratio / goal, 0.0, 1.0));
        graphics.fill(width / 2 - 41, y + 11, width / 2 + 41, y + 14, HudWidgets.argb(0, 120));
        graphics.fill(width / 2 - 40, y + 12, width / 2 - 40 + filled, y + 13, HudWidgets.argb(color, 220));
    }

    private static void edges(GuiGraphics graphics, int width, int height, float strength) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
            com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO,
            com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
            com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
            com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO
        );
        graphics.setColor(strength, strength, strength, 1.0F);
        graphics.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}

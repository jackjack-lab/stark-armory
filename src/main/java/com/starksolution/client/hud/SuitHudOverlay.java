package com.starksolution.client.hud;

import com.starksolution.entity.MechEntity;
import net.minecraft.world.entity.player.Player;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.client.flight.FreeFlight;
import com.starksolution.client.input.SuitKeys;
import net.minecraft.world.entity.EquipmentSlot;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.NaniteReserve;
import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.client.flight.FlightVisuals;
import com.starksolution.config.ClientConfig;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.flight.FlightState;
import com.starksolution.registry.ModEffects;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitDefinition;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;

public final class SuitHudOverlay {
    private SuitHudOverlay() {
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && !HudState.visorActive(mc)) {
            PieceHud.minimal(graphics, mc, player, width, height);
        } else if (player != null) {
            SuitDefinition suit = HudState.helmetSuit(mc);
            int color = HudState.color(suit);
            boolean minimal = ClientConfig.HUD_MINIMAL.get();
            Font font = mc.font;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            HudState.cover(mc, graphics, width, height);
            if (!minimal) {
                TargetTracker.render(graphics, font, player, width, height, partialTick, color);
            }

            float scale = ClientConfig.HUD_SCALE.get().floatValue();
            graphics.pose().pushPose();
            graphics.pose().scale(scale, scale, 1.0F);
            int w = Math.round(width / scale);
            int h = Math.round(height / scale);
            int cx = w / 2;
            int cy = h / 2;
            MechEntity mech = SuitAccess.drivenMech(player);
            if (mech != null) {
                MechHud.frame(graphics, font, player, mech, w, h, color);
            } else {
                HudWidgets.crosshair(graphics, cx, cy, color);
            }

            if (FreeFlight.turned()) {
                HudWidgets.horizon(graphics, font, cx, cy, FreeFlight.attitude(partialTick), color);
            }

            drawEnergy(graphics, font, player, w, cy, color);
            AbilityHud.render(graphics, font, player, w, h, cx, cy, color, partialTick);
            if (!minimal) {
                HudWidgets.compass(graphics, font, cx, 8, player.getViewYRot(partialTick), color);
                drawStatus(graphics, font, player, cx, 34, color);
                // Under the state of the flight and the palladium.
                TroopMarks.base(graphics, font, player, w, 58, 1.0F);
                drawFlightData(graphics, font, player, cy, color);
                drawIntegrity(graphics, font, player, h, color);
                if (suit != null) {
                    HudText.draw(graphics,
                        font,
                        Component.literal(ClientArmory.assistant()),
                        10,
                        8,
                        HudWidgets.argb(color, 255),
                        true
                    );
                    HudText.draw(graphics, font, Component.translatable(suit.translationKey()), 10, 19, HudWidgets.argb(color, 176), true);
                }

                Component radar = Component.translatable(ClientConfig.RADAR.get() ? "hud.starkarmory.radar_off" : "hud.starkarmory.radar_on", SuitKeys.DETAILS.getTranslatedKeyMessage());
                HudWidgets.small(graphics, font, radar, 10.0F, 31.0F, color, 220);
            }

            HudMessages.render(graphics, font, cx, h - 72, color);
            graphics.pose().popPose();
            graphics.disableScissor();
            HudState.edge(mc, graphics, width, height, color);
            RenderSystem.disableBlend();
        }
    }

    private static void drawEnergy(GuiGraphics graphics, Font font, LocalPlayer player, int w, int cy, int color) {
        float ratio = SuitEnergy.sourceRatio(player);
        int rgb = HudWidgets.levelColor(ratio, color);
        boolean blinkOff = ratio < 0.1F && player.tickCount / 5 % 2 == 0;
        int barX = w - 14;
        int barY = cy - 40;
        if (!blinkOff) {
            HudWidgets.verticalBar(graphics, barX, barY, 5, 80, ratio, rgb);
        }

        Component label = source(player, ratio);
        HudText.draw(graphics, font, label, w - 8 - font.width(label), barY - 12, HudWidgets.argb(rgb, 255), true);
        if (SuitEnergy.source(player) == SuitEnergy.Source.REACTOR && HudWidgets.selfCharging(player)) {
            HudWidgets.selfCharge(graphics, w - 18 - font.width(label), barY - 12, rgb, ratio, player.tickCount);
        }
    }

    /** "REACTOR 78%" or "BATTERY 40%": what the suit is running on. */
    static Component source(Player player, float ratio) {
        int percent = Math.round(ratio * 100.0F);
        return switch (SuitEnergy.source(player)) {
            case REACTOR -> Component.translatable("hud.starkarmory.energy_reactor", percent);
            case BATTERY -> Component.translatable("hud.starkarmory.energy_battery", percent);
            case NONE -> Component.translatable("hud.starkarmory.energy_none");
        };
    }

    private static void drawFlightData(GuiGraphics graphics, Font font, LocalPlayer player, int cy, int color) {
        double dx = player.getX() - player.xo;
        double dy = player.getY() - player.yo;
        double dz = player.getZ() - player.zo;
        double speed = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
        int argb = HudWidgets.argb(color, 255);
        HudText.draw(graphics, font, Component.translatable("hud.starkarmory.altitude", Mth.floor(player.getY())), 10, cy - 12, argb, true);
        HudText.draw(graphics, font, Component.translatable("hud.starkarmory.speed", String.format(Locale.ROOT, "%.1f", speed)), 10, cy + 2, argb, true);
    }

    private static void drawStatus(GuiGraphics graphics, Font font, LocalPlayer player, int cx, int y, int color) {
        FlightState state = FlightVisuals.state(player);
        MutableComponent line = Component.empty();
        if (state != FlightState.NONE) {
            line.append(Component.translatable("hud.starkarmory.state." + state.name().toLowerCase(Locale.ROOT)));
        }

        if (player.hasEffect(MobEffects.NIGHT_VISION)) {
            if (!line.getString().isEmpty()) {
                line.append("  ");
            }

            line.append(Component.translatable("hud.starkarmory.night_vision"));
        }

        int stateColor = state == FlightState.ICED ? 16766287 : color;
        if (!line.getString().isEmpty()) {
            graphics.drawCenteredString(font, line, cx, y, HudWidgets.argb(stateColor, 255));
        }

        if (player.hasEffect(ModEffects.PALLADIUM_POISONING.get())) {
            graphics.drawCenteredString(font, Component.translatable("hud.starkarmory.palladium"), cx, y + 11, HudWidgets.argb(16734799, 255));
        }
    }

    private static void drawIntegrity(GuiGraphics graphics, Font font, LocalPlayer player, int h, int color) {
        int y = h - 64;
        HudText.draw(graphics, font, Component.translatable("hud.starkarmory.integrity"), 10, y - 11, HudWidgets.argb(color, 192), true);
        HudWidgets.silhouette(graphics, 12, y, player);
        MechEntity mech = SuitAccess.drivenMech(player);
        if (mech != null) {
            float ratio = mech.getHealth() / mech.getMaxHealth();
            HudText.draw(graphics, font, Component.literal(Math.round(ratio * 100.0F) + "%"), 52, y + 8, HudWidgets.argb(HudWidgets.levelColor(ratio, color), 255), true);
        }

        SuitDefinition suit = SuitCapabilities.fullSuit(player);
        int most = suit == null ? 0 : NaniteReserve.max(suit);
        if (most > 0) {
            int free = NaniteReserve.free(suit, player.getItemBySlot(EquipmentSlot.CHEST));
            Component nanites = Component.translatable("hud.starkarmory.nanites", free, most);
            HudText.draw(graphics, font, nanites, 34, y + 10, HudWidgets.argb(HudWidgets.levelColor((float)free / most, color), 255), true);
        }
    }
}

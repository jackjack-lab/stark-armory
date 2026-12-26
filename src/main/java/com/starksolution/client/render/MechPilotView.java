package com.starksolution.client.render;

import com.starksolution.entity.MechEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;

public final class MechPilotView {
    private MechPilotView() {
    }

    public static void hidePilot(Pre event) {
        if (event.getEntity().getVehicle() instanceof MechEntity) {
            event.setCanceled(true);
        }
    }

    public static boolean hideHands(RenderHandEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof MechEntity) {
            event.setCanceled(true);
            return true;
        } else {
            return false;
        }
    }
}

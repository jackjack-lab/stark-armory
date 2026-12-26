package com.starksolution.client.flight;

import com.starksolution.client.protocol.RemoteView;
import com.starksolution.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;

/** The camera leans a little with the body in turns, and all the way in free flight. */
public final class FlightCamera {
    private FlightCamera() {
    }

    public static void apply(ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || RemoteView.active()) {
            return;
        }

        float partialTick = (float)event.getPartialTick();
        float roll = FreeFlight.turned() ? FreeFlight.bank() : 0.0F;
        FlightVisuals.Entry entry = FlightVisuals.get(player);
        if (entry != null) {
            roll += entry.cameraRoll(partialTick) * ClientConfig.CAMERA_BANK.get().floatValue();
        }

        if (Math.abs(roll) > 0.01F) {
            boolean mirrored = Minecraft.getInstance().options.getCameraType().isMirrored();
            event.setRoll(event.getRoll() + (mirrored ? -roll : roll));
            // Particles face the camera: they have to know it is tilted.
            event.getCamera().rotation().rotateZ((mirrored ? -roll : roll) * Mth.DEG_TO_RAD);
        }
    }
}

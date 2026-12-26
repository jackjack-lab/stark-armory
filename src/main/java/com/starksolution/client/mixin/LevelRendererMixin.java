package com.starksolution.client.mixin;

import com.starksolution.client.protocol.RemoteView;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The terrain is drawn around the player's body: while piloting it has to be drawn around the suit. Embeddium and its kin replace
 * the whole method and already follow the camera: applied after them, these find nothing to change and must not insist.
 */
@Mixin(value = LevelRenderer.class, priority = 1100)
public abstract class LevelRendererMixin {
    @Redirect(method = "setupRender", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getX()D"))
    private double starkarmory$x(LocalPlayer player) {
        return RemoteView.eyes(player).getX();
    }

    @Redirect(method = "setupRender", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getY()D"))
    private double starkarmory$y(LocalPlayer player) {
        return RemoteView.eyes(player).getY();
    }

    @Redirect(method = "setupRender", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getZ()D"))
    private double starkarmory$z(LocalPlayer player) {
        return RemoteView.eyes(player).getZ();
    }
}

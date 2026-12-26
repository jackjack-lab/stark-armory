package com.starksolution.client.mixin;

import com.starksolution.client.flight.FreeFlight;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In free flight the mouse turns the whole pilot, without the stop at 90 degrees. */
@Mixin(Entity.class)
public abstract class EntityTurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void starkarmory$freeFlight(double x, double y, CallbackInfo ci) {
        if ((Object)this instanceof LocalPlayer player && FreeFlight.steer(player, x, y)) {
            ci.cancel();
        }
    }
}

package com.starksolution.client.mixin;

import com.starksolution.client.ability.ScanWave;
import com.starksolution.client.hud.TroopMarks;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The outline of whoever a scan or the glasses have found says what it is. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void starkarmory$scanned(CallbackInfoReturnable<Integer> cir) {
        Entity entity = (Entity)(Object)this;
        if (entity.level().isClientSide && ScanWave.marked(entity)) {
            cir.setReturnValue(ScanWave.color(entity));
        } else if (entity.level().isClientSide && TroopMarks.marked(entity)) {
            cir.setReturnValue(TroopMarks.color(entity));
        }
    }
}

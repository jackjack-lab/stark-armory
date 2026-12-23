package com.starkarmory.mixin;

import com.starkarmory.suit.NanoReactors;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A formed nanotech suit stays on in creative too, where the game ignores what cannot be taken off. */
@Mixin(Slot.class)
public abstract class SlotMixin {
    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void starkarmory$locked(Player player, CallbackInfoReturnable<Boolean> cir) {
        Slot slot = (Slot)(Object)this;
        ItemStack stack = slot.getItem();
        if (slot.container instanceof Inventory && NanoReactors.isPiece(stack) && NanoReactors.isMade(stack)) {
            cir.setReturnValue(false);
        }
    }
}

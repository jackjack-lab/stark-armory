package com.starksolution.mixin;

import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.PlatformSuits;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Formed nanotech suits and those only machines take off stay on in creative too, where the game ignores what cannot be taken off. */
@Mixin(Slot.class)
public abstract class SlotMixin {
    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void starkarmory$locked(Player player, CallbackInfoReturnable<Boolean> cir) {
        Slot slot = (Slot)(Object)this;
        ItemStack stack = slot.getItem();
        boolean formed = NanoReactors.isPiece(stack) && NanoReactors.isMade(stack);
        // Those only machines screw on: worn, not in the bag.
        boolean screwed = slot.getContainerSlot() >= Inventory.INVENTORY_SIZE && slot.getContainerSlot() < Inventory.INVENTORY_SIZE + 4
            && stack.getItem() instanceof SuitArmorItem item && PlatformSuits.needs(item.definition());
        if (slot.container instanceof Inventory && (formed || screwed)) {
            cir.setReturnValue(false);
        }
    }
}

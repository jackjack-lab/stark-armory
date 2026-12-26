package com.starksolution.mixin;

import com.starksolution.armory.LostPieces;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Suits taken away by the clear command are gone for good, like those thrown away in the creative inventory. */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
    @Inject(method = "clearOrCountMatchingItems", at = @At("HEAD"))
    private void starkarmory$cleared(Predicate<ItemStack> which, int most, Container grid, CallbackInfoReturnable<Integer> cir) {
        Inventory self = (Inventory)(Object)this;
        if (most != 0 && self.player instanceof ServerPlayer player) {
            for (int i = 0; i < self.getContainerSize(); i++) {
                ItemStack stack = self.getItem(i);
                if (!stack.isEmpty() && which.test(stack)) {
                    LostPieces.deleted(player, stack);
                }
            }
        }
    }
}

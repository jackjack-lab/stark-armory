package com.starksolution.client.mixin;

import com.starksolution.registry.ModCreativeTabs;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A tab cannot list empty slots, so the suits are spaced out only on the screen. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenMixin {
    @Shadow
    private static CreativeModeTab selectedTab;
    @Shadow
    private float scrollOffs;

    @Inject(method = {"selectTab", "refreshCurrentTabContents"}, at = @At("TAIL"), require = 0)
    private void starkarmory$spaceSuits(CallbackInfo ci) {
        if (selectedTab == ModCreativeTabs.SUITS.get()) {
            CreativeModeInventoryScreen.ItemPickerMenu menu = ((CreativeModeInventoryScreen)(Object)this).getMenu();
            List<ItemStack> rows = ModCreativeTabs.suitRows(menu.items.stream().filter(stack -> !stack.isEmpty()).toList());
            menu.items.clear();
            menu.items.addAll(rows);
            menu.scrollTo(this.scrollOffs);
        }
    }
}

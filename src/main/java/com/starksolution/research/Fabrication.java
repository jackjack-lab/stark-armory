package com.starksolution.research;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public record Fabrication(Supplier<ItemStack> result, Supplier<List<MaterialCost>> cost) {
    public ItemStack create() {
        return this.result.get().copy();
    }

    public Component name() {
        return this.result.get().getHoverName();
    }
}

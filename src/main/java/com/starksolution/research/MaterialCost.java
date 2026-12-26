package com.starksolution.research;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

public record MaterialCost(Ingredient ingredient, int count) {
    public static MaterialCost of(ItemLike item, int count) {
        return new MaterialCost(Ingredient.of(item), count);
    }

    public static MaterialCost of(TagKey<Item> tag, int count) {
        return new MaterialCost(Ingredient.of(tag), count);
    }

    public ItemStack display(long gameTime) {
        ItemStack[] items = this.ingredient.getItems();
        if (items.length == 0) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = items[(int)(gameTime / 20L % items.length)].copy();
        stack.setCount(this.count);
        return stack;
    }
}

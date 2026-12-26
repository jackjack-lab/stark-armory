package com.starksolution.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Asks the block for its name, which may change: that of the core has the name of the assistant in it. */
public class NamedBlockItem extends BlockItem {
    public NamedBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getDescription() {
        return this.getBlock().getName();
    }

    @Override
    public Component getName(ItemStack stack) {
        return this.getBlock().getName();
    }
}

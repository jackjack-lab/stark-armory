package com.starksolution.block;

import com.starksolution.config.CommonConfig;
import com.starksolution.registry.ModItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The levels of a reactor block, from the weakest. */
public enum ReactorTier implements StringRepresentable {
    PALLADIUM("palladium", 11),
    ALLOY("alloy", 13),
    NEW_ELEMENT("new_element", 15),
    NANITE("nanite", 15);

    private final String name;
    private final int light;

    ReactorTier(String name, int light) {
        this.name = name;
        this.light = light;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    public int level() {
        return this.ordinal() + 1;
    }

    public int light() {
        return this.light;
    }

    public int capacity() {
        return CommonConfig.ARC_REACTOR_CAPACITY[this.ordinal()].get();
    }

    public int output() {
        return CommonConfig.ARC_REACTOR_OUTPUT[this.ordinal()].get();
    }

    /** The level this material brings a reactor to, or null if it does nothing for this one. */
    @Nullable
    public ReactorTier upgradedBy(ItemStack held) {
        if (held.is(ModItems.GOLD_TITANIUM_ALLOY.get()) && this == PALLADIUM) {
            return ALLOY;
        } else if (held.is(ModItems.NEW_ELEMENT.get()) && this.ordinal() < NEW_ELEMENT.ordinal()) {
            return NEW_ELEMENT;
        } else {
            return held.is(ModItems.NANITES.get()) && this == NEW_ELEMENT ? NANITE : null;
        }
    }

    /** How many of that material one block takes. */
    public int cost() {
        return this == NANITE ? 8 : this == ALLOY ? 4 : 1;
    }
}

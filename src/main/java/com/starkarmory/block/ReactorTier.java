package com.starkarmory.block;

import net.minecraft.util.StringRepresentable;

public enum ReactorTier implements StringRepresentable {
    PALLADIUM("palladium"),
    NEW_ELEMENT("new_element");

    private final String name;

    ReactorTier(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}

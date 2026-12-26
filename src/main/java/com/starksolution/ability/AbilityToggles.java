package com.starksolution.ability;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class AbilityToggles {
    private static final String TAG = "Toggles";

    private AbilityToggles() {
    }

    public static boolean isOn(ItemStack chest, Ability ability) {
        CompoundTag tag = chest.getTagElement("Toggles");
        return tag != null && tag.getBoolean(ability.id().toString());
    }

    public static void set(ItemStack chest, Ability ability, boolean on) {
        CompoundTag tag = chest.getOrCreateTagElement("Toggles");
        if (on) {
            tag.putBoolean(ability.id().toString(), true);
        } else {
            tag.remove(ability.id().toString());
        }

        if (tag.isEmpty()) {
            chest.removeTagKey("Toggles");
        }
    }

    public static boolean anyActive(ItemStack chest, Class<? extends Ability> kind) {
        if (chest.getTagElement("Toggles") == null) {
            return false;
        }

        for (Ability ability : active(chest)) {
            if (kind.isInstance(ability)) {
                return true;
            }
        }

        return false;
    }

    public static boolean anyOn(ItemStack chest) {
        return chest.getTagElement("Toggles") != null;
    }

    public static void clear(ItemStack chest) {
        chest.removeTagKey("Toggles");
    }

    public static List<Ability> active(ItemStack chest) {
        CompoundTag tag = chest.getTagElement("Toggles");
        if (tag == null) {
            return List.of();
        }

        List<Ability> list = new ArrayList<>();

        for (String key : tag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            Ability ability = id == null ? null : ModAbilities.get(id);
            if (ability != null && tag.getBoolean(key)) {
                list.add(ability);
            }
        }

        return list;
    }
}

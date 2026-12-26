package com.starksolution.item;

import com.starksolution.suit.SuitDefinition;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.crafting.Ingredient;

public final class SuitArmorMaterial implements ArmorMaterial {
    private final SuitDefinition definition;

    public SuitArmorMaterial(SuitDefinition definition) {
        this.definition = definition;
    }

    @Override
    public int getDurabilityForType(Type type) {
        return 0;
    }

    @Override
    public int getDefenseForType(Type type) {
        return this.definition.defaultStats().armorFor(type);
    }

    @Override
    public int getEnchantmentValue() {
        return 12;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_NETHERITE;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.EMPTY;
    }

    @Override
    public String getName() {
        return "starkarmory:" + this.definition.id();
    }

    @Override
    public float getToughness() {
        return this.definition.defaultStats().toughness();
    }

    @Override
    public float getKnockbackResistance() {
        return this.definition.defaultStats().knockbackResistance();
    }
}

package com.starkarmory.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

public final class NanoHousingClientExtensions implements IClientItemExtensions {
    private NanoHousingRenderer renderer;

    private NanoHousingClientExtensions() {
    }

    public static IClientItemExtensions create() {
        return new NanoHousingClientExtensions();
    }

    @NotNull
    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        if (this.renderer == null) {
            this.renderer = new NanoHousingRenderer();
        }

        this.renderer.prepForRender(entity, stack, slot, original);
        return this.renderer;
    }
}

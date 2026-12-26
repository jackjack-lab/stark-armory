package com.starksolution.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

public final class SuitArmorClientExtensions implements IClientItemExtensions {
    private SuitArmorRenderer renderer;

    private SuitArmorClientExtensions() {
    }

    public static IClientItemExtensions create() {
        return new SuitArmorClientExtensions();
    }

    @NotNull
    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        if (this.renderer == null) {
            this.renderer = new SuitArmorRenderer();
        }

        this.renderer.prepForRender(entity, stack, slot, original);
        return this.renderer;
    }
}

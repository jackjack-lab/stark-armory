package com.starkarmory.suit;

import com.starkarmory.entity.MechEntity;
import com.starkarmory.item.SuitArmorItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class SuitAccess {
    private SuitAccess() {
    }

    @Nullable
    public static SuitDefinition active(LivingEntity entity) {
        MechEntity mech = drivenMech(entity);
        return mech != null ? mech.suit() : SuitArmorItem.fullSet(entity);
    }

    public static ItemStack reactor(LivingEntity entity) {
        MechEntity mech = drivenMech(entity);
        if (mech != null) {
            return mech.reactor();
        }

        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof SuitArmorItem ? chest : ItemStack.EMPTY;
    }

    @Nullable
    public static MechEntity drivenMech(LivingEntity entity) {
        return entity.getVehicle() instanceof MechEntity mech && mech.getControllingPassenger() == entity ? mech : null;
    }
}

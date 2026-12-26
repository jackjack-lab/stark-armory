package com.starksolution.suit;

import com.starksolution.ability.Ability;
import com.starksolution.entity.MechEntity;
import com.starksolution.item.SuitArmorItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class SuitAccess {
    private SuitAccess() {
    }

    /** The suit whose reactor is online: weapons still have to ask {@link #allows}. */
    @Nullable
    public static SuitDefinition active(LivingEntity entity) {
        MechEntity mech = drivenMech(entity);
        if (mech != null) {
            return mech.suit();
        }

        SuitCapabilities caps = SuitCapabilities.of(entity);
        return caps.chest() ? caps.suit() : null;
    }

    public static boolean allows(LivingEntity entity, Ability ability) {
        return drivenMech(entity) != null || SuitCapabilities.of(entity).allows(ability);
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

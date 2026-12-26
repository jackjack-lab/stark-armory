package com.starksolution.registry;

import com.starksolution.StarkSolution;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ModDamageTypes {
    public static final ResourceKey<DamageType> REPULSOR = key("repulsor");
    public static final ResourceKey<DamageType> UNIBEAM = key("unibeam");
    public static final ResourceKey<DamageType> LASER = key("laser");
    public static final ResourceKey<DamageType> SUIT_PIECE = key("suit_piece");
    public static final ResourceKey<DamageType> IMPLANT = key("implant");
    public static final ResourceKey<DamageType> ELECTRIC = key("electric");
    public static final ResourceKey<DamageType> ARMOR_PIERCING = key("armor_piercing");
    public static final ResourceKey<DamageType> HEAT = key("heat");

    private ModDamageTypes() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, StarkSolution.id(name));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, causing);
    }
}

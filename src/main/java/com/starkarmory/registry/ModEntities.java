package com.starkarmory.registry;

import com.starkarmory.entity.PulseGrenadeEntity;
import com.starkarmory.entity.HelperDroneEntity;
import com.starkarmory.StarkArmory;
import com.starkarmory.entity.DropPodEntity;
import com.starkarmory.entity.MechEntity;
import com.starkarmory.entity.MicroMissileEntity;
import com.starkarmory.entity.RepulsorBlastEntity;
import com.starkarmory.entity.SuitPieceEntity;
import com.starkarmory.entity.SuitShellEntity;
import com.starkarmory.entity.SuitcaseEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "starkarmory");
    public static final RegistryObject<EntityType<RepulsorBlastEntity>> REPULSOR_BLAST = ENTITIES.register(
        "repulsor_blast",
        () -> Builder.of(RepulsorBlastEntity::new, MobCategory.MISC)
            .sized(0.3F, 0.3F)
            .clientTrackingRange(8)
            .updateInterval(10)
            .noSave()
            .build(StarkArmory.id("repulsor_blast").toString())
    );
    public static final RegistryObject<EntityType<MicroMissileEntity>> MICRO_MISSILE = ENTITIES.register(
        "micro_missile",
        () -> Builder.of(MicroMissileEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(8)
            .updateInterval(1)
            .noSave()
            .build(StarkArmory.id("micro_missile").toString())
    );
    public static final RegistryObject<EntityType<HelperDroneEntity>> HELPER_DRONE = ENTITIES.register(
        "helper_drone",
        () -> Builder.of(HelperDroneEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.4F)
            .clientTrackingRange(8)
            .updateInterval(2)
            .fireImmune()
            .build(StarkArmory.id("helper_drone").toString())
    );
    public static final RegistryObject<EntityType<PulseGrenadeEntity>> PULSE_GRENADE = ENTITIES.register(
        "pulse_grenade",
        () -> Builder.<PulseGrenadeEntity>of(PulseGrenadeEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(6)
            .updateInterval(10)
            .build(StarkArmory.id("pulse_grenade").toString())
    );
    public static final RegistryObject<EntityType<SuitPieceEntity>> SUIT_PIECE = ENTITIES.register(
        "suit_piece",
        () -> Builder.of(SuitPieceEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.6F)
            .clientTrackingRange(12)
            .updateInterval(1)
            .noSave()
            .fireImmune()
            .build(StarkArmory.id("suit_piece").toString())
    );
    public static final RegistryObject<EntityType<SuitShellEntity>> SUIT_SHELL = ENTITIES.register(
        "suit_shell",
        () -> Builder.of(SuitShellEntity::new, MobCategory.MISC)
            .sized(0.6F, 1.9F)
            .clientTrackingRange(10)
            .updateInterval(2)
            .fireImmune()
            .build(StarkArmory.id("suit_shell").toString())
    );
    public static final RegistryObject<EntityType<MechEntity>> MECH = ENTITIES.register(
        "mech",
        () -> Builder.of(MechEntity::new, MobCategory.MISC)
            .sized(1.5F, 3.0F)
            .clientTrackingRange(10)
            .updateInterval(2)
            .fireImmune()
            .build(StarkArmory.id("mech").toString())
    );
    public static final RegistryObject<EntityType<DropPodEntity>> DROP_POD = ENTITIES.register(
        "drop_pod",
        () -> Builder.of(DropPodEntity::new, MobCategory.MISC)
            .sized(1.6F, 3.4F)
            .clientTrackingRange(16)
            .updateInterval(1)
            .noSave()
            .fireImmune()
            .build(StarkArmory.id("drop_pod").toString())
    );
    public static final RegistryObject<EntityType<SuitcaseEntity>> SUITCASE = ENTITIES.register(
        "suitcase",
        () -> Builder.of(SuitcaseEntity::new, MobCategory.MISC)
            .sized(0.8F, 0.3F)
            .clientTrackingRange(8)
            .updateInterval(4)
            .noSave()
            .build(StarkArmory.id("suitcase").toString())
    );

    private ModEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(ModEntities::registerAttributes);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(SUIT_SHELL.get(), SuitShellEntity.createAttributes().build());
        event.put(MECH.get(), MechEntity.createAttributes().build());
    }
}

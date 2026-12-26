package com.starksolution.registry;

import com.starksolution.acheron.AcheronAuditor;
import com.starksolution.acheron.AcheronFlock;
import com.starksolution.acheron.AcheronSmelter;
import com.starksolution.acheron.AcheronTurret;
import com.starksolution.acheron.AcheronScout;
import com.starksolution.acheron.AcheronTechnician;
import com.starksolution.acheron.AcheronSoldier;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.acheron.AcheronShieldBearer;
import com.starksolution.acheron.AcheronSniper;
import com.starksolution.acheron.AcheronRaider;
import com.starksolution.acheron.AcheronMortar;
import com.starksolution.acheron.AcheronHound;
import com.starksolution.acheron.AcheronJammer;
import com.starksolution.acheron.AcheronCaptain;
import com.starksolution.acheron.AcheronCastellan;
import com.starksolution.entity.PulseGrenadeEntity;
import com.starksolution.entity.HelperDroneEntity;
import com.starksolution.StarkSolution;
import com.starksolution.entity.DropPodEntity;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.MicroMissileEntity;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.entity.SuitcaseEntity;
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
            .build(StarkSolution.id("repulsor_blast").toString())
    );
    public static final RegistryObject<EntityType<MicroMissileEntity>> MICRO_MISSILE = ENTITIES.register(
        "micro_missile",
        () -> Builder.of(MicroMissileEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(8)
            .updateInterval(1)
            .noSave()
            .build(StarkSolution.id("micro_missile").toString())
    );
    public static final RegistryObject<EntityType<HelperDroneEntity>> HELPER_DRONE = ENTITIES.register(
        "helper_drone",
        () -> Builder.of(HelperDroneEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.4F)
            .clientTrackingRange(8)
            .updateInterval(2)
            .fireImmune()
            .build(StarkSolution.id("helper_drone").toString())
    );
    public static final RegistryObject<EntityType<PulseGrenadeEntity>> PULSE_GRENADE = ENTITIES.register(
        "pulse_grenade",
        () -> Builder.<PulseGrenadeEntity>of(PulseGrenadeEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(6)
            .updateInterval(10)
            .build(StarkSolution.id("pulse_grenade").toString())
    );
    public static final RegistryObject<EntityType<SuitPieceEntity>> SUIT_PIECE = ENTITIES.register(
        "suit_piece",
        () -> Builder.of(SuitPieceEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.6F)
            .clientTrackingRange(12)
            .updateInterval(1)
            .noSave()
            .fireImmune()
            .build(StarkSolution.id("suit_piece").toString())
    );
    public static final RegistryObject<EntityType<SuitShellEntity>> SUIT_SHELL = ENTITIES.register(
        "suit_shell",
        () -> Builder.of(SuitShellEntity::new, MobCategory.MISC)
            .sized(0.6F, 1.9F)
            .clientTrackingRange(10)
            .updateInterval(2)
            .fireImmune()
            .build(StarkSolution.id("suit_shell").toString())
    );
    public static final RegistryObject<EntityType<MechEntity>> MECH = ENTITIES.register(
        "mech",
        () -> Builder.of(MechEntity::new, MobCategory.MISC)
            .sized(1.5F, 3.0F)
            .clientTrackingRange(10)
            .updateInterval(2)
            .fireImmune()
            .build(StarkSolution.id("mech").toString())
    );
    public static final RegistryObject<EntityType<DropPodEntity>> DROP_POD = ENTITIES.register(
        "drop_pod",
        () -> Builder.of(DropPodEntity::new, MobCategory.MISC)
            .sized(1.6F, 3.4F)
            .clientTrackingRange(16)
            .updateInterval(1)
            .noSave()
            .fireImmune()
            .build(StarkSolution.id("drop_pod").toString())
    );
    public static final RegistryObject<EntityType<SuitcaseEntity>> SUITCASE = ENTITIES.register(
        "suitcase",
        () -> Builder.of(SuitcaseEntity::new, MobCategory.MISC)
            .sized(0.8F, 0.3F)
            .clientTrackingRange(8)
            .updateInterval(4)
            .noSave()
            .build(StarkSolution.id("suitcase").toString())
    );

    public static final RegistryObject<EntityType<AcheronSoldier>> ACHERON_SOLDIER = acheron("soldier", AcheronSoldier::new, 0.7F, 1.95F, false);
    public static final RegistryObject<EntityType<AcheronTechnician>> ACHERON_TECHNICIAN = acheron("technician", AcheronTechnician::new, 0.65F, 1.85F, false);
    public static final RegistryObject<EntityType<AcheronScout>> ACHERON_SCOUT = acheron("scout", AcheronScout::new, 0.75F, 0.6F, false);
    public static final RegistryObject<EntityType<AcheronTurret>> ACHERON_TURRET = acheron("turret", AcheronTurret::new, 0.95F, 1.5F, false);
    public static final RegistryObject<EntityType<AcheronSmelter>> ACHERON_SMELTER = acheron("smelter", AcheronSmelter::new, 1.5F, 3.2F, true);
    public static final RegistryObject<EntityType<AcheronFlock>> ACHERON_FLOCK = acheron("flock", AcheronFlock::new, 0.95F, 2.4F, true);
    public static final RegistryObject<EntityType<AcheronAuditor>> ACHERON_AUDITOR = acheron("auditor", AcheronAuditor::new, 1.0F, 2.8F, true);
    public static final RegistryObject<EntityType<AcheronShieldBearer>> ACHERON_SHIELD = acheron("shield", AcheronShieldBearer::new, 0.8F, 1.95F, false);
    public static final RegistryObject<EntityType<AcheronSniper>> ACHERON_SNIPER = acheron("sniper", AcheronSniper::new, 0.65F, 1.95F, false);
    public static final RegistryObject<EntityType<AcheronRaider>> ACHERON_RAIDER = acheron("raider", AcheronRaider::new, 0.7F, 1.95F, false);
    public static final RegistryObject<EntityType<AcheronMortar>> ACHERON_MORTAR = acheron("mortar", AcheronMortar::new, 0.8F, 1.95F, false);
    public static final RegistryObject<EntityType<AcheronHound>> ACHERON_HOUND = acheron("hound", AcheronHound::new, 0.9F, 1.0F, false);
    public static final RegistryObject<EntityType<AcheronJammer>> ACHERON_JAMMER = acheron("jammer", AcheronJammer::new, 0.9F, 2.2F, false);
    public static final RegistryObject<EntityType<AcheronCaptain>> ACHERON_CAPTAIN = acheron("captain", AcheronCaptain::new, 0.7F, 2.0F, false);
    public static final RegistryObject<EntityType<AcheronCastellan>> ACHERON_CASTELLAN = acheron("castellan", AcheronCastellan::new, 1.3F, 3.0F, true);

    private ModEntities() {
    }

    private static <T extends AcheronMob> RegistryObject<EntityType<T>> acheron(String name, EntityType.EntityFactory<T> factory, float width, float height, boolean boss) {
        return ENTITIES.register("acheron_" + name, () -> {
            Builder<T> builder = Builder.of(factory, MobCategory.MONSTER).sized(width, height).clientTrackingRange(boss ? 12 : 8).updateInterval(boss ? 1 : 3);
            return (boss ? builder.fireImmune() : builder).build(StarkSolution.id("acheron_" + name).toString());
        });
    }

    public static EntityType<? extends AcheronMob> acheron(AcheronKind kind) {
        return switch (kind) {
            case SOLDIER -> ACHERON_SOLDIER.get();
            case TECHNICIAN -> ACHERON_TECHNICIAN.get();
            case SCOUT -> ACHERON_SCOUT.get();
            case TURRET -> ACHERON_TURRET.get();
            case SMELTER -> ACHERON_SMELTER.get();
            case FLOCK -> ACHERON_FLOCK.get();
            case AUDITOR -> ACHERON_AUDITOR.get();
            case SHIELD -> ACHERON_SHIELD.get();
            case SNIPER -> ACHERON_SNIPER.get();
            case RAIDER -> ACHERON_RAIDER.get();
            case MORTAR -> ACHERON_MORTAR.get();
            case HOUND -> ACHERON_HOUND.get();
            case JAMMER -> ACHERON_JAMMER.get();
            case CAPTAIN -> ACHERON_CAPTAIN.get();
            case CASTELLAN -> ACHERON_CASTELLAN.get();
        };
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(ModEntities::registerAttributes);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(SUIT_SHELL.get(), SuitShellEntity.createAttributes().build());
        event.put(MECH.get(), MechEntity.createAttributes().build());
        for (AcheronKind kind : AcheronKind.values()) {
            event.put(acheron(kind), kind.attributes());
        }
    }
}

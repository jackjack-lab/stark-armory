package com.starkarmory.registry;

import com.starkarmory.block.entity.AcheronConsoleBlockEntity;
import com.starkarmory.block.entity.HoloTableBlockEntity;
import com.starkarmory.block.entity.CarouselBlockEntity;
import com.starkarmory.block.entity.DressingPlatformBlockEntity;
import com.starkarmory.block.entity.CrudeFrameBlockEntity;
import com.starkarmory.block.entity.PrototypeBenchBlockEntity;
import com.starkarmory.block.entity.RepeaterBlockEntity;
import com.starkarmory.block.entity.ArcReactorBlockEntity;
import com.starkarmory.block.entity.GantryBlockEntity;
import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import com.starkarmory.block.entity.RepairStationBlockEntity;
import com.starkarmory.block.entity.StarkWorkbenchBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "starkarmory");
    public static final RegistryObject<BlockEntityType<StarkWorkbenchBlockEntity>> STARK_WORKBENCH = BLOCK_ENTITIES.register(
        "stark_workbench", () -> Builder.of(StarkWorkbenchBlockEntity::new, ModBlocks.STARK_WORKBENCH.get(), ModBlocks.CRUDE_WORKBENCH.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<ArcReactorBlockEntity>> ARC_REACTOR = BLOCK_ENTITIES.register(
        "arc_reactor", () -> Builder.of(ArcReactorBlockEntity::new, ModBlocks.ARC_REACTOR.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<HallOfArmorBlockEntity>> HALL_OF_ARMOR = BLOCK_ENTITIES.register(
        "hall_of_armor", () -> Builder.of(HallOfArmorBlockEntity::new, ModBlocks.HALL_OF_ARMOR.get(), ModBlocks.MECH_CASE.get(), ModBlocks.CAROUSEL.get(), ModBlocks.OLD_CAROUSEL.get(), ModBlocks.CAROUSEL_SEAT.get(), ModBlocks.CAROUSEL_SPACE_SEAT.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<com.starkarmory.block.entity.CasePartBlockEntity>> CASE_PART = BLOCK_ENTITIES.register(
        "case_part", () -> Builder.of(com.starkarmory.block.entity.CasePartBlockEntity::new, ModBlocks.MECH_CASE.get(), ModBlocks.CAROUSEL_MODULE.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<RepairStationBlockEntity>> REPAIR_STATION = BLOCK_ENTITIES.register(
        "repair_station", () -> Builder.of(RepairStationBlockEntity::new, ModBlocks.REPAIR_STATION.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<RepeaterBlockEntity>> REPEATER = BLOCK_ENTITIES.register(
        "energy_repeater", () -> Builder.of(RepeaterBlockEntity::new, ModBlocks.ENERGY_REPEATER.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<PrototypeBenchBlockEntity>> PROTOTYPE_BENCH = BLOCK_ENTITIES.register(
        "prototype_bench", () -> Builder.of(PrototypeBenchBlockEntity::new, ModBlocks.PROTOTYPE_BENCH.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<GantryBlockEntity>> GANTRY = BLOCK_ENTITIES.register(
        "gantry", () -> Builder.of(GantryBlockEntity::new, ModBlocks.GANTRY.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<CrudeFrameBlockEntity>> CRUDE_FRAME = BLOCK_ENTITIES.register(
        "crude_frame", () -> Builder.of(CrudeFrameBlockEntity::new, ModBlocks.CRUDE_FRAME.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<DressingPlatformBlockEntity>> DRESSING_PLATFORM = BLOCK_ENTITIES.register(
        "dressing_platform", () -> Builder.of(DressingPlatformBlockEntity::new, ModBlocks.DRESSING_PLATFORM.get()).build(null)
    );
    public static final RegistryObject<BlockEntityType<CarouselBlockEntity>> CAROUSEL = BLOCK_ENTITIES.register(
        "carousel", () -> Builder.of(CarouselBlockEntity::new, ModBlocks.CAROUSEL.get(), ModBlocks.OLD_CAROUSEL.get(), ModBlocks.CAROUSEL_CORE.get()).build(null)
    );

    public static final RegistryObject<BlockEntityType<HoloTableBlockEntity>> HOLO_TABLE = BLOCK_ENTITIES.register(
        "holo_table", () -> Builder.of(HoloTableBlockEntity::new, ModBlocks.HOLO_TABLE.get()).build(null)
    );

    public static final RegistryObject<BlockEntityType<AcheronConsoleBlockEntity>> ACHERON_CONSOLE = BLOCK_ENTITIES.register(
        "acheron_console", () -> Builder.of(AcheronConsoleBlockEntity::new, ModBlocks.ACHERON_CONSOLE.get()).build(null)
    );

    public static final RegistryObject<BlockEntityType<com.starkarmory.block.entity.AcheronEngineBlockEntity>> ACHERON_ENGINE = BLOCK_ENTITIES.register(
        "acheron_engine", () -> Builder.of(com.starkarmory.block.entity.AcheronEngineBlockEntity::new, ModBlocks.ACHERON_ENGINE.get()).build(null)
    );

    private ModBlockEntities() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}

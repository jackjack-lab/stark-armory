package com.starksolution.registry;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import com.starksolution.carousel.CarouselShape;
import com.starksolution.block.CarouselSpaceBlock;
import com.starksolution.block.CarouselPostBlock;
import com.starksolution.block.CarouselPartBlock;
import com.starksolution.block.CarouselModuleBlock;
import com.starksolution.item.NamedBlockItem;
import com.starksolution.block.AcheronConsoleBlock;
import com.starksolution.block.AcheronDoorBlock;
import com.starksolution.block.AcheronEngineBlock;
import com.starksolution.block.AcheronLampBlock;
import com.starksolution.block.AcheronLaserBlock;
import com.starksolution.block.AcheronMembraneBlock;
import com.starksolution.block.AcheronPipeBlock;
import com.starksolution.block.AcheronScreenBlock;
import com.starksolution.block.AcheronSwitchBlock;
import com.starksolution.block.AcheronValveBlock;
import com.starksolution.block.AcheronVaultBlock;
import com.starksolution.block.AcheronVaultDoorBlock;
import com.starksolution.block.HoloTableBlock;
import com.starksolution.block.CarouselBlock;
import com.starksolution.block.DressingPlatformBlock;
import com.starksolution.block.CrudeFrameBlock;
import com.starksolution.block.DroneLightBlock;
import com.starksolution.block.PrototypeBenchBlock;
import com.starksolution.block.RepeaterBlock;
import com.starksolution.block.ArcReactorBlock;
import com.starksolution.block.ContainmentBarsBlock;
import com.starksolution.block.GantryBlock;
import com.starksolution.block.HallOfArmorBlock;
import com.starksolution.block.MechCaseBlock;
import com.starksolution.block.CoreBlock;
import com.starksolution.block.RepairStationBlock;
import com.starksolution.block.StarkWorkbenchBlock;
import com.starksolution.block.TrophyBlock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "starkarmory");
    private static final List<RegistryObject<? extends Block>> CREATIVE_ORDER = new ArrayList<>();
    public static final RegistryObject<Block> TITANIUM_ORE = block(
        "titanium_ore", () -> new DropExperienceBlock(Properties.copy(Blocks.IRON_ORE), UniformInt.of(0, 2))
    );
    public static final RegistryObject<Block> DEEPSLATE_TITANIUM_ORE = block(
        "deepslate_titanium_ore", () -> new DropExperienceBlock(Properties.copy(Blocks.DEEPSLATE_IRON_ORE), UniformInt.of(0, 2))
    );
    public static final RegistryObject<Block> DEEPSLATE_PALLADIUM_ORE = block(
        "deepslate_palladium_ore", () -> new DropExperienceBlock(Properties.copy(Blocks.DEEPSLATE_DIAMOND_ORE).lightLevel(s -> 3), UniformInt.of(3, 7))
    );
    public static final RegistryObject<Block> TITANIUM_BLOCK = block(
        "titanium_block", () -> new Block(Properties.copy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_LIGHT_GRAY))
    );
    public static final RegistryObject<Block> PALLADIUM_BLOCK = block(
        "palladium_block", () -> new Block(Properties.copy(Blocks.IRON_BLOCK).mapColor(MapColor.TERRACOTTA_WHITE))
    );
    public static final RegistryObject<StarkWorkbenchBlock> STARK_WORKBENCH = block(
        "stark_workbench", () -> new StarkWorkbenchBlock(machine().noOcclusion().lightLevel(s -> 7), false)
    );
    public static final RegistryObject<StarkWorkbenchBlock> CRUDE_WORKBENCH = block(
        "crude_workbench", () -> new StarkWorkbenchBlock(Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD), true)
    );
    public static final RegistryObject<ArcReactorBlock> ARC_REACTOR = block(
        "arc_reactor", () -> new ArcReactorBlock(machine().lightLevel(ArcReactorBlock::light))
    );
    public static final RegistryObject<RepeaterBlock> ENERGY_REPEATER = block(
        "energy_repeater", () -> new RepeaterBlock(machine().noOcclusion().lightLevel(state -> state.getValue(RepeaterBlock.LIT) ? 9 : 0))
    );
    public static final RegistryObject<PrototypeBenchBlock> PROTOTYPE_BENCH = block("prototype_bench", () -> new PrototypeBenchBlock(machine().noOcclusion().lightLevel(s -> 5)));
    public static final RegistryObject<DroneLightBlock> DRONE_LIGHT = BLOCKS.register(
        "drone_light", () -> new DroneLightBlock(Properties.of().replaceable().noCollission().noOcclusion().noLootTable().instabreak().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).lightLevel(s -> 14))
    );
    public static final RegistryObject<com.starksolution.block.SuitLightBlock> SUIT_LIGHT = BLOCKS.register(
        "suit_light", () -> new com.starksolution.block.SuitLightBlock(Properties.of().replaceable().noCollission().noOcclusion().noLootTable().instabreak().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).lightLevel(s -> s.getValue(com.starksolution.block.SuitLightBlock.LEVEL)))
    );
    public static final RegistryObject<RepairStationBlock> REPAIR_STATION = block("repair_station", () -> new RepairStationBlock(machine().noOcclusion()));
    /** The old platform of one block: no longer made or shown, but it still works where somebody has put it down. */
    public static final RegistryObject<GantryBlock> GANTRY = retired("gantry", () -> new GantryBlock(machine().noOcclusion()));
    public static final RegistryObject<CrudeFrameBlock> CRUDE_FRAME = block(
        "crude_frame", () -> new CrudeFrameBlock(Properties.of().mapColor(MapColor.METAL).strength(2.0F, 4.0F).sound(SoundType.CHAIN).noOcclusion())
    );
    public static final RegistryObject<DressingPlatformBlock> DRESSING_PLATFORM = block(
        "dressing_platform", () -> new DressingPlatformBlock(machine().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK))
    );
    public static final RegistryObject<CoreBlock> ASSISTANT_CORE = block("jarvis_core", () -> new CoreBlock(machine().lightLevel(s -> 9)));
    public static final RegistryObject<HallOfArmorBlock> HALL_OF_ARMOR = registerHall();
    public static final RegistryObject<MechCaseBlock> MECH_CASE = block(
        "mech_case", () -> new MechCaseBlock(machine().noOcclusion().lightLevel(s -> 8).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK))
    );
    public static final RegistryObject<CarouselBlock> CAROUSEL = registerCarousel();
    /** What the carousels of before 0.9 are saved as; the item with this name places one of 7x7, ready to use. */
    public static final RegistryObject<com.starksolution.block.OldCarouselBlock> OLD_CAROUSEL = BLOCKS.register("carousel", () -> new com.starksolution.block.OldCarouselBlock(carousel()));
    public static final RegistryObject<CarouselModuleBlock> CAROUSEL_MODULE = block("carousel_module", () -> new CarouselModuleBlock(carousel(), CarouselShape.Part.MODULE));
    public static final RegistryObject<CarouselPostBlock> CAROUSEL_POST = block("carousel_post", () -> new CarouselPostBlock(carousel()));
    /** Parts of a carousel that stands; none of them exists as an item. */
    public static final RegistryObject<CarouselModuleBlock> CAROUSEL_CORE = BLOCKS.register("carousel_core", () -> new CarouselModuleBlock(carousel(), CarouselShape.Part.CORE));
    public static final RegistryObject<CarouselModuleBlock> CAROUSEL_SEAT = BLOCKS.register("carousel_seat", () -> new CarouselModuleBlock(carousel(), CarouselShape.Part.SEAT));
    public static final RegistryObject<CarouselSpaceBlock> CAROUSEL_SPACE = BLOCKS.register("carousel_space", () -> new CarouselSpaceBlock(carousel().strength(-1.0F, 3600000.0F).noLootTable(), false));
    public static final RegistryObject<CarouselSpaceBlock> CAROUSEL_SPACE_SEAT = BLOCKS.register("carousel_space_seat", () -> new CarouselSpaceBlock(carousel().strength(-1.0F, 3600000.0F).noLootTable(), true));
    public static final RegistryObject<HoloTableBlock> HOLO_TABLE = block(
        "holo_table", () -> new HoloTableBlock(machine().noOcclusion().lightLevel(s -> 9).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK))
    );
    public static final RegistryObject<Block> ACHERON_PLATING = block("acheron_plating", () -> new Block(machine().strength(5.0F, 12.0F)));
    public static final RegistryObject<AcheronLampBlock> ACHERON_LAMP = block("acheron_lamp", () -> new AcheronLampBlock(machine().lightLevel(s -> 14)));
    public static final RegistryObject<Block> ACHERON_DARK_PLATING = block("acheron_dark_plating", () -> new Block(machine().strength(5.0F, 12.0F)));
    public static final RegistryObject<StairBlock> ACHERON_PLATING_STAIRS = block("acheron_plating_stairs", () -> new StairBlock(() -> ACHERON_PLATING.get().defaultBlockState(), machine().strength(5.0F, 12.0F)));
    public static final RegistryObject<SlabBlock> ACHERON_PLATING_SLAB = block("acheron_plating_slab", () -> new SlabBlock(machine().strength(5.0F, 12.0F)));
    public static final RegistryObject<StairBlock> ACHERON_DARK_STAIRS = block("acheron_dark_stairs", () -> new StairBlock(() -> ACHERON_DARK_PLATING.get().defaultBlockState(), machine().strength(5.0F, 12.0F)));
    public static final RegistryObject<SlabBlock> ACHERON_DARK_SLAB = block("acheron_dark_slab", () -> new SlabBlock(machine().strength(5.0F, 12.0F)));
    public static final RegistryObject<RotatedPillarBlock> ACHERON_BEAM = block("acheron_beam", () -> new RotatedPillarBlock(machine().strength(5.0F, 12.0F)));
    public static final RegistryObject<Block> ACHERON_PANEL = block("acheron_panel", () -> new Block(machine().lightLevel(s -> 7)));
    /** Weak on purpose: this is how one gets in through the ducts. */
    public static final RegistryObject<Block> ACHERON_GRATE = block("acheron_grate", () -> new Block(machine().strength(0.6F, 1.0F).noOcclusion().isViewBlocking((s, l, p) -> false)));
    public static final RegistryObject<net.minecraft.world.level.block.TrapDoorBlock> ACHERON_SHUTTER = block("acheron_shutter", () -> new net.minecraft.world.level.block.TrapDoorBlock(machine().strength(3.0F, 6.0F).noOcclusion(), net.minecraft.world.level.block.state.properties.BlockSetType.DARK_OAK));
    public static final RegistryObject<AcheronPipeBlock> ACHERON_PIPE = block("acheron_pipe", () -> new AcheronPipeBlock(8, machine().noOcclusion()));
    public static final RegistryObject<AcheronPipeBlock> ACHERON_CABLE = block("acheron_cable", () -> new AcheronPipeBlock(4, machine().noOcclusion()));
    public static final RegistryObject<GlassBlock> ACHERON_GLASS = block("acheron_glass", () -> new GlassBlock(Properties.copy(Blocks.PURPLE_STAINED_GLASS).strength(1.5F, 6.0F)));
    public static final RegistryObject<Block> ACHERON_CRATE = block("acheron_crate", () -> new Block(machine().strength(2.0F, 4.0F)));
    public static final RegistryObject<AcheronScreenBlock> ACHERON_SCREEN = block("acheron_screen", () -> new AcheronScreenBlock(machine().lightLevel(s -> 9)));
    public static final RegistryObject<AcheronDoorBlock> ACHERON_DOOR = block("acheron_door", () -> new AcheronDoorBlock(machine().strength(30.0F, 6.0F).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<AcheronLaserBlock> ACHERON_LASER = block("acheron_laser", () -> new AcheronLaserBlock(machine().noCollission().noOcclusion().lightLevel(s -> s.getValue(AcheronLaserBlock.LIT) ? 6 : 0)));
    public static final RegistryObject<AcheronSwitchBlock> ACHERON_SWITCH = block("acheron_switch", () -> new AcheronSwitchBlock(machine().lightLevel(s -> 5)));
    public static final RegistryObject<AcheronValveBlock> ACHERON_VALVE = block("acheron_valve", () -> new AcheronValveBlock(machine()));
    public static final RegistryObject<AcheronEngineBlock> ACHERON_ENGINE = block("acheron_engine", () -> new AcheronEngineBlock(machine().strength(5.0F, 12.0F).lightLevel(s -> s.getValue(AcheronEngineBlock.LIT) ? 15 : 0)));
    public static final RegistryObject<AcheronMembraneBlock> ACHERON_MEMBRANE = block("acheron_membrane", () -> new AcheronMembraneBlock(machine().noCollission().strength(1.0F, 6.0F).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 7)));
    /** Harder than obsidian even when nothing seals it any more. */
    public static final RegistryObject<AcheronVaultBlock> ACHERON_VAULT = block("acheron_vault", () -> new AcheronVaultBlock(vault()));
    public static final RegistryObject<AcheronVaultDoorBlock> ACHERON_VAULT_DOOR = block("acheron_vault_door", () -> new AcheronVaultDoorBlock(vault().noOcclusion()));
    private static final java.util.Map<com.starksolution.acheron.AcheronKind, RegistryObject<? extends Block>> TROPHIES = trophies();
    /** Nobody can take it away: other players need it too. */
    public static final RegistryObject<AcheronConsoleBlock> ACHERON_CONSOLE = block(
        "acheron_console", () -> new AcheronConsoleBlock(machine().strength(-1.0F, 3600000.0F).noLootTable().lightLevel(s -> 7).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK))
    );
    public static final RegistryObject<ContainmentBarsBlock> CONTAINMENT_BARS = BLOCKS.register(
        "containment_bars", () -> new ContainmentBarsBlock(Properties.copy(Blocks.IRON_BARS).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion())
    );

    private ModBlocks() {
    }

    private static Properties vault() {
        return machine().strength(60.0F, 1200.0F).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
    }

    private static java.util.Map<com.starksolution.acheron.AcheronKind, RegistryObject<? extends Block>> trophies() {
        java.util.Map<com.starksolution.acheron.AcheronKind, RegistryObject<? extends Block>> trophies = new java.util.EnumMap<>(com.starksolution.acheron.AcheronKind.class);
        for (com.starksolution.acheron.AcheronKind kind : com.starksolution.acheron.AcheronKind.values()) {
            if (kind.boss()) {
                trophies.put(kind, block("trophy_" + kind.id(), () -> new TrophyBlock(kind, machine().strength(2.0F, 1200.0F).noOcclusion().lightLevel(s -> 5))));
            }
        }

        return trophies;
    }

    /** What the boss of this kind leaves behind. */
    public static Block trophy(com.starksolution.acheron.AcheronKind kind) {
        return TROPHIES.get(kind).get();
    }

    private static Properties machine() {
        return Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static <B extends Block> RegistryObject<B> block(String name, Supplier<B> factory) {
        RegistryObject<B> block = retired(name, factory);
        CREATIVE_ORDER.add(block);
        return block;
    }

    private static <B extends Block> RegistryObject<B> retired(String name, Supplier<B> factory) {
        RegistryObject<B> block = BLOCKS.register(name, factory);
        ModItems.ITEMS.register(name, () -> new NamedBlockItem(block.get(), new net.minecraft.world.item.Item.Properties()));
        return block;
    }

    private static Properties carousel() {
        return machine()
            .noOcclusion()
            .lightLevel(s -> 8)
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false)
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
    }

    /** The block a carousel of this shape has there. */
    public static BlockState carousel(CarouselShape shape, BlockPos pos, List<BlockPos> seats) {
        BlockState state = switch (shape.part(pos, seats)) {
            case CORE -> CAROUSEL_CORE.get().defaultBlockState();
            case SEAT -> CAROUSEL_SEAT.get().defaultBlockState();
            case MODULE -> CAROUSEL_MODULE.get().defaultBlockState();
            case POST -> CAROUSEL_POST.get().defaultBlockState().setValue(CarouselPostBlock.FOOT, pos.getY() == shape.origin().getY() + 1);
            case SPACE -> CAROUSEL_SPACE.get().defaultBlockState();
            case SPACE_SEAT -> CAROUSEL_SPACE_SEAT.get().defaultBlockState();
        };
        if (state.hasProperty(CarouselPartBlock.FORMED)) {
            state = state.setValue(CarouselPartBlock.FORMED, true);
        }

        if (state.hasProperty(CarouselModuleBlock.EAST)) {
            state = state.setValue(CarouselModuleBlock.EAST, pos.getX() - shape.origin().getX()).setValue(CarouselModuleBlock.SOUTH, pos.getZ() - shape.origin().getZ());
        }

        return state.setValue(CarouselPartBlock.SOLID, shape.solid(pos));
    }

    private static RegistryObject<CarouselBlock> registerCarousel() {
        RegistryObject<CarouselBlock> block = BLOCKS.register("carousel_large", () -> new CarouselBlock(carousel()));
        ModItems.ITEMS.register("carousel", () -> new NamedBlockItem(block.get(), new net.minecraft.world.item.Item.Properties()));
        CREATIVE_ORDER.add(block);
        return block;
    }

    private static RegistryObject<HallOfArmorBlock> registerHall() {
        RegistryObject<HallOfArmorBlock> block = BLOCKS.register("hall_of_armor", () -> new HallOfArmorBlock(machine().noOcclusion().lightLevel(s -> 6)));
        ModItems.ITEMS
            .register("hall_of_armor", () -> new DoubleHighBlockItem(block.get(), new net.minecraft.world.item.Item.Properties().rarity(Rarity.UNCOMMON)));
        CREATIVE_ORDER.add(block);
        return block;
    }

    public static List<RegistryObject<? extends Block>> creativeOrder() {
        return Collections.unmodifiableList(CREATIVE_ORDER);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}

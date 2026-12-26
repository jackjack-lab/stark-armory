package com.starksolution.registry;

import net.minecraft.world.item.ItemStack;
import com.starksolution.item.NanoReactorItem;
import com.starksolution.suit.NanoReactors;
import net.minecraftforge.common.ForgeSpawnEggItem;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.item.PortableBatteryItem;
import com.starksolution.item.PulseGrenadeItem;
import com.starksolution.item.HelperDroneItem;
import com.starksolution.item.ScanGlassesItem;
import com.starksolution.item.PulseGloveItem;
import com.starksolution.gadget.Gadget;
import com.starksolution.item.ArmoryTabletItem;
import com.starksolution.item.BlueprintItem;
import com.starksolution.item.NanoHousingItem;
import com.starksolution.item.ChestReactorItem;
import com.starksolution.item.ReactorUpgradeItem;
import com.starksolution.energy.ChestReactor;
import java.util.ArrayList;
import java.util.List;
import com.starksolution.item.RecallBraceletsItem;
import com.starksolution.item.RecallImplantItem;
import com.starksolution.item.StarkManualItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.item.SuitcaseItem;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "starkarmory");
    private static final Map<String, EnumMap<Type, RegistryObject<SuitArmorItem>>> SUIT_PIECES = new LinkedHashMap<>();
    /** The nanotech suits, by suit: their pieces are only for what is on the body. */
    private static final Map<String, RegistryObject<Item>> NANO_REACTORS = new LinkedHashMap<>();
    public static final List<RegistryObject<Item>> SPAWN_EGGS = new ArrayList<>();
    /** Shell and spots, in the order of AcheronKind. */
    private static final int[][] EGGS = {{0x4A4E58, 0x4A8476}, {0x7E482E, 0x4A4E58}, {0x4A8476, 0xC45CFF}, {0x1E1F26, 0xC45CFF}, {0x7E482E, 0xFF8A20}, {0x1E1F26, 0xE2C4FF}, {0xCEC6B6, 0xC45CFF},
        {0x4A4E58, 0x4A8476}, {0x1E1F26, 0x4A8476}, {0x4A8476, 0x1E1F26}, {0x7E482E, 0xFF8A20}, {0x4A4E58, 0xC45CFF}, {0x1E1F26, 0xE2C4FF}, {0xCEC6B6, 0x4A4E58}, {0x4A4E58, 0xCEC6B6}};
    public static final RegistryObject<Item> NEW_ELEMENT_REACTOR;
    /** By level; the third is the reactor with the new element, which keeps its old name. */
    public static final Map<Integer, RegistryObject<Item>> CHEST_REACTORS = new LinkedHashMap<>();
    public static final List<RegistryObject<Item>> REACTOR_UPGRADES = new ArrayList<>();
    public static final Map<Gadget, RegistryObject<Item>> GADGETS = new LinkedHashMap<>();
    public static final RegistryObject<Item> RECALL_IMPLANT;
    public static final RegistryObject<Item> RECALL_BRACELETS;
    public static final RegistryObject<Item> NANO_HOUSING;
    public static final RegistryObject<Item> SUITCASE;
    public static final RegistryObject<Item> RAW_TITANIUM;
    public static final RegistryObject<Item> TITANIUM_INGOT;
    /** Opens the armoured doors of the Consortium. */
    public static final RegistryObject<Item> ACHERON_BADGE;
    public static final RegistryObject<Item> RAW_PALLADIUM;
    public static final RegistryObject<Item> PALLADIUM_INGOT;
    public static final RegistryObject<Item> GOLD_TITANIUM_ALLOY;
    public static final RegistryObject<Item> ALLOY_PLATE;
    public static final RegistryObject<Item> SERVO_MOTOR;
    public static final RegistryObject<Item> THRUSTER;
    public static final RegistryObject<Item> REPULSOR_NODE;
    public static final RegistryObject<Item> HUD_CHIP;
    public static final RegistryObject<Item> AI_CORE;
    public static final RegistryObject<Item> ARC_REACTOR_CORE;
    public static final RegistryObject<Item> NEW_ELEMENT;
    public static final RegistryObject<Item> NANITES;
    public static final RegistryObject<Item> BLUEPRINT;
    public static final RegistryObject<Item> STARK_MANUAL;
    public static final RegistryObject<Item> ARMORY_TABLET;

    private ModItems() {
    }

    private static void gadget(Gadget gadget, java.util.function.Function<Properties, Item> factory) {
        GADGETS.put(gadget, ITEMS.register(gadget.id(), () -> factory.apply(new Properties().rarity(Rarity.UNCOMMON))));
    }

    private static RegistryObject<Item> material(String name) {
        return ITEMS.register(name, () -> new Item(new Properties()));
    }

    public static String pieceName(SuitDefinition def, Type type) {
        return def.id() + "_" + type.getName();
    }

    public static SuitArmorItem piece(SuitDefinition def, Type type) {
        return SUIT_PIECES.get(def.id()).get(type).get();
    }

    public static Item nanoReactor(SuitDefinition def) {
        return NANO_REACTORS.get(def.id()).get();
    }

    /** What a suit is shown as in lists: its helmet, or its reactor. */
    public static ItemStack icon(SuitDefinition def) {
        return new ItemStack(NanoReactors.applies(def) ? nanoReactor(def) : piece(def, Type.HELMET));
    }

    public static Map<String, EnumMap<Type, RegistryObject<SuitArmorItem>>> suitPieces() {
        return Collections.unmodifiableMap(SUIT_PIECES);
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    static {
        for (SuitDefinition def : ModSuits.all()) {
            EnumMap<Type, RegistryObject<SuitArmorItem>> pieces = new EnumMap<>(Type.class);

            for (Type type : Type.values()) {
                pieces.put(type, ITEMS.register(pieceName(def, type), () -> new SuitArmorItem(def, type, new Properties())));
            }

            SUIT_PIECES.put(def.id(), pieces);
            if (NanoReactors.applies(def)) {
                NANO_REACTORS.put(def.id(), ITEMS.register("nano_reactor_" + def.id(), () -> new NanoReactorItem(def, new Properties().rarity(Rarity.EPIC))));
            }
        }

        NEW_ELEMENT_REACTOR = ITEMS.register("new_element_reactor", () -> new ChestReactorItem(ChestReactor.CLEAN_LEVEL, new Properties().rarity(Rarity.EPIC)));
        for (int level : new int[]{1, 2, 4}) {
            CHEST_REACTORS.put(
                level, ITEMS.register("chest_reactor_" + level, () -> new ChestReactorItem(level, new Properties().rarity(level == 4 ? Rarity.EPIC : Rarity.UNCOMMON)))
            );
        }

        for (ChestReactor.Upgrade kind : ChestReactor.Upgrade.values()) {
            for (int tier = 1; tier <= ChestReactor.UPGRADE_TIERS; tier++) {
                int step = tier;
                REACTOR_UPGRADES.add(
                    ITEMS.register(
                        "reactor_" + kind.name().toLowerCase(java.util.Locale.ROOT) + "_" + tier,
                        () -> new ReactorUpgradeItem(kind, step, new Properties().rarity(Rarity.values()[step - 1]))
                    )
                );
            }
        }

        for (AcheronKind kind : AcheronKind.values()) {
            SPAWN_EGGS.add(ITEMS.register("acheron_" + kind.id() + "_spawn_egg", () -> new ForgeSpawnEggItem(() -> ModEntities.acheron(kind), EGGS[kind.ordinal()][0], EGGS[kind.ordinal()][1], new Properties())));
        }

        gadget(Gadget.PULSE_GLOVE, PulseGloveItem::new);
        gadget(Gadget.SCAN_GLASSES, ScanGlassesItem::new);
        gadget(Gadget.HELPER_DRONE, HelperDroneItem::new);
        gadget(Gadget.PULSE_GRENADE, PulseGrenadeItem::new);
        gadget(Gadget.PORTABLE_BATTERY, PortableBatteryItem::new);
        RECALL_IMPLANT = ITEMS.register("recall_implant", () -> new RecallImplantItem(new Properties().rarity(Rarity.RARE)));
        RECALL_BRACELETS = ITEMS.register("recall_bracelets", () -> new RecallBraceletsItem(new Properties().rarity(Rarity.RARE)));
        NANO_HOUSING = ITEMS.register("nano_housing", () -> new NanoHousingItem(new Properties().rarity(Rarity.EPIC)));
        SUITCASE = ITEMS.register("suitcase", () -> new SuitcaseItem(new Properties().rarity(Rarity.RARE)));
        RAW_TITANIUM = material("raw_titanium");
        TITANIUM_INGOT = material("titanium_ingot");
        ACHERON_BADGE = material("acheron_badge");
        RAW_PALLADIUM = material("raw_palladium");
        PALLADIUM_INGOT = material("palladium_ingot");
        GOLD_TITANIUM_ALLOY = material("gold_titanium_alloy");
        ALLOY_PLATE = material("alloy_plate");
        SERVO_MOTOR = material("servo_motor");
        THRUSTER = material("thruster");
        REPULSOR_NODE = material("repulsor_node");
        HUD_CHIP = material("hud_chip");
        AI_CORE = ITEMS.register("ai_core", () -> new Item(new Properties().rarity(Rarity.UNCOMMON)));
        ARC_REACTOR_CORE = ITEMS.register("arc_reactor_core", () -> new Item(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
        NEW_ELEMENT = ITEMS.register("new_element", () -> new Item(new Properties().rarity(Rarity.EPIC)));
        NANITES = ITEMS.register("nanites", () -> new Item(new Properties().rarity(Rarity.RARE)));
        BLUEPRINT = ITEMS.register("blueprint", () -> new BlueprintItem(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
        ARMORY_TABLET = ITEMS.register("armory_tablet", () -> new ArmoryTabletItem(new Properties().rarity(Rarity.UNCOMMON)));
        STARK_MANUAL = ITEMS.register("stark_manual", () -> new StarkManualItem(new Properties().stacksTo(1)));
    }
}

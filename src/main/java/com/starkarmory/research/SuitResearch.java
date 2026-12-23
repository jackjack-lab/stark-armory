package com.starkarmory.research;

import com.starkarmory.suit.NanoReactors;
import com.google.common.base.Suppliers;
import com.starkarmory.registry.ModItems;
import com.starkarmory.registry.ModTags;
import com.starkarmory.suit.ModelFamily;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.suit.SuitTier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraftforge.common.Tags.Items;

public final class SuitResearch {
    private static final Map<String, List<Fabrication>> EXTRAS = new HashMap<>();

    private SuitResearch() {
    }

    public static void addExtra(String suitId, Fabrication fabrication) {
        EXTRAS.computeIfAbsent(suitId, k -> new ArrayList<>()).add(fabrication);
    }

    public static ResearchProject project(SuitDefinition suit) {
        List<Fabrication> fabrications = new ArrayList<>();

        if (NanoReactors.applies(suit)) {
            fabrications.add(new Fabrication(() -> new ItemStack(ModItems.nanoReactor(suit)), Suppliers.memoize(() -> wholeSuit(suit, List.of()))));
        }
        for (Type type : NanoReactors.applies(suit) ? new Type[0] : Type.values()) {
            fabrications.add(new Fabrication(() -> new ItemStack(ModItems.piece(suit, type)), Suppliers.memoize(() -> piece(suit, type))));
        }

        fabrications.addAll(EXTRAS.getOrDefault(suit.id(), List.of()));
        List<ResourceLocation> requires = suit.requires().stream().map(id -> suit.location().withPath(id)).toList();
        Supplier<ItemStack> icon = () -> ModItems.icon(suit);
        return new ResearchProject(
            suit.location(),
            suit,
            icon,
            requires,
            suit.blueprintOnly(),
            suit.family() == ModelFamily.CAVE,
            ticks(suit),
            Suppliers.memoize(() -> research(suit)),
            fabrications
        );
    }

    static int ticks(SuitDefinition suit) {
        if (suit.family() == ModelFamily.CAVE) {
            return 600;
        } else if (suit.family() == ModelFamily.PROTOTYPE) {
            return 1200;
        } else if (suit.nanotech()) {
            return 6000;
        } else if (suit.mech()) {
            return 4800;
        } else {
            return suit.tier() == SuitTier.B ? 2400 : 3600;
        }
    }

    static List<MaterialCost> research(SuitDefinition suit) {
        List<MaterialCost> list = new ArrayList<>();
        if (suit.family() == ModelFamily.CAVE) {
            list.add(MaterialCost.of(Items.INGOTS_IRON, 24));
            list.add(MaterialCost.of(Items.DUSTS_REDSTONE, 8));
            return list;
        }

        if (suit.family() == ModelFamily.PROTOTYPE) {
            list.add(MaterialCost.of(ModTags.Items.INGOTS_TITANIUM, 16));
            list.add(MaterialCost.of(Items.DUSTS_REDSTONE, 16));
            list.add(MaterialCost.of(Items.INGOTS_IRON, 8));
            return list;
        }

        if (alternative(suit)) {
            list.add(MaterialCost.of(ModTags.Items.INGOTS_TITANIUM, 12));
            list.add(MaterialCost.of(net.minecraft.world.item.Items.COPPER_BLOCK, 4));
            list.add(MaterialCost.of(Items.DUSTS_REDSTONE, 16));
            list.add(MaterialCost.of(ModItems.HUD_CHIP.get(), 1));
            return list;
        }

        boolean iconic = suit.tier() != SuitTier.B;
        list.add(MaterialCost.of(ModItems.GOLD_TITANIUM_ALLOY.get(), iconic ? 12 : 8));
        list.add(MaterialCost.of(ModItems.HUD_CHIP.get(), iconic ? 2 : 1));
        list.add(MaterialCost.of(net.minecraft.world.item.Items.REDSTONE_BLOCK, 2));
        if (iconic) {
            list.add(MaterialCost.of(Items.GEMS_DIAMOND, 2));
        }

        if (suit.mech()) {
            list.add(MaterialCost.of(net.minecraft.world.item.Items.IRON_BLOCK, 8));
        }

        if (suit.legion() || suit.modular()) {
            list.add(MaterialCost.of(ModItems.AI_CORE.get(), 1));
        }

        if (suit.nanotech()) {
            list.add(MaterialCost.of(ModItems.NANITES.get(), 8));
        }

        if (suit.endgame()) {
            list.add(MaterialCost.of(net.minecraft.world.item.Items.NETHERITE_INGOT, 2));
            list.add(MaterialCost.of(net.minecraft.world.item.Items.NETHER_STAR, 1));
        }

        return list;
    }

    static List<MaterialCost> wholeSuit(SuitDefinition suit, List<MaterialCost> extra) {
        List<MaterialCost> all = new ArrayList<>();

        for (Type type : Type.values()) {
            all.addAll(piece(suit, type));
        }

        all.addAll(extra);
        Map<String, MaterialCost> merged = new LinkedHashMap<>();

        for (MaterialCost cost : all) {
            merged.merge(cost.ingredient().toJson().toString(), cost, (a, b) -> new MaterialCost(a.ingredient(), a.count() + b.count()));
        }

        return List.copyOf(merged.values());
    }

    static List<MaterialCost> piece(SuitDefinition suit, Type type) {
        List<MaterialCost> list = new ArrayList<>();
        int scale = suit.mech() ? 2 : 1;
        boolean cave = suit.family() == ModelFamily.CAVE;
        switch (type) {
            case HELMET:
                list.add(shell(suit, 4 * scale));
                list.add(cave ? MaterialCost.of(net.minecraft.world.item.Items.GLASS_PANE, 2) : MaterialCost.of(ModItems.HUD_CHIP.get(), 1));
                break;
            case CHESTPLATE:
                list.add(shell(suit, 7 * scale));
                list.add(reactor(suit));
                if (!cave) {
                    list.add(MaterialCost.of(ModItems.REPULSOR_NODE.get(), 2));
                }

                if (suit.endgame()) {
                    list.add(MaterialCost.of(net.minecraft.world.item.Items.NETHERITE_INGOT, 1));
                }
                break;
            case LEGGINGS:
                list.add(shell(suit, 6 * scale));
                list.add(cave ? MaterialCost.of(net.minecraft.world.item.Items.PISTON, 1) : MaterialCost.of(ModItems.SERVO_MOTOR.get(), 2 * scale));
                break;
            case BOOTS:
                list.add(shell(suit, 4 * scale));
                if (cave) {
                    list.add(MaterialCost.of(net.minecraft.world.item.Items.GUNPOWDER, 4));
                } else if (suit.defaultStats().canFly()) {
                    list.add(MaterialCost.of(ModItems.THRUSTER.get(), 2));
                }
        }

        return list;
    }

    private static MaterialCost shell(SuitDefinition suit, int count) {
        if (suit.nanotech()) {
            return MaterialCost.of(ModItems.NANITES.get(), Math.max(1, count / 2));
        } else if (suit.family() == ModelFamily.CAVE) {
            return MaterialCost.of(Items.INGOTS_IRON, count + 2);
        } else {
            return suit.family() != ModelFamily.PROTOTYPE && !alternative(suit)
                ? MaterialCost.of(ModItems.ALLOY_PLATE.get(), count)
                : MaterialCost.of(ModTags.Items.INGOTS_TITANIUM, count);
        }
    }

    private static MaterialCost reactor(SuitDefinition suit) {
        return suit.family() != ModelFamily.CAVE && !suit.palladiumReactor() && !alternative(suit)
            ? MaterialCost.of(ModItems.NEW_ELEMENT.get(), 1)
            : MaterialCost.of(ModItems.ARC_REACTOR_CORE.get(), 1);
    }

    private static boolean alternative(SuitDefinition suit) {
        return suit.id().equals("ironheart");
    }
}

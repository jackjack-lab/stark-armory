package com.starksolution.registry;

import com.starksolution.suit.NanoReactors;
import com.starksolution.item.BlueprintItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.item.SuitcaseItem;
import com.starksolution.research.ResearchProject;
import com.starksolution.research.ResearchProjects;
import com.starksolution.suit.DeployType;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "starkarmory");
    public static final RegistryObject<CreativeModeTab> SUITS = TABS.register(
        "suits",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.starkarmory.suits"))
            .icon(() -> new ItemStack(ModItems.piece(ModSuits.MARK_42, Type.HELMET)))
            .displayItems((params, output) -> {
                for (SuitDefinition suit : ModSuits.all()) {
                    if (!NanoReactors.applies(suit)) {
                        ModItems.suitPieces().get(suit.id()).values().forEach(piece -> output.accept(piece.get()));
                    }
                }
                for (SuitDefinition suit : ModSuits.all()) {
                    if (NanoReactors.applies(suit)) {
                        output.accept(ModItems.nanoReactor(suit));
                    }
                    if (suit.deployType() == DeployType.SUITCASE) {
                        output.accept(SuitcaseItem.fresh(suit));
                    }
                }
            })
            .build()
    );
    public static final RegistryObject<CreativeModeTab> WORKSHOP = TABS.register(
        "workshop",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.starkarmory.workshop"))
            .icon(() -> new ItemStack(ModBlocks.ARC_REACTOR.get()))
            .withTabsBefore(SUITS.getKey())
            .displayItems((params, output) -> {
                output.accept(ModItems.STARK_MANUAL.get());
                output.accept(ModItems.ARMORY_TABLET.get());
                // Mechs wait in orbit now: the case is only there for the worlds that have one.
                ModBlocks.creativeOrder().stream().filter(block -> block.get() != ModBlocks.MECH_CASE.get()).forEach(block -> output.accept(block.get()));

                for (RegistryObject<Item> item : materials()) {
                    output.accept(item.get());
                }

                for (com.starksolution.block.ReactorTier tier : com.starksolution.block.ReactorTier.values()) {
                    if (tier.level() > 1) {
                        output.accept(com.starksolution.block.ArcReactorBlock.stack(tier, 0));
                    }
                }

                for (int level = 1; level <= com.starksolution.energy.ChestReactor.LEVELS; level++) {
                    output.accept(com.starksolution.item.ChestReactorItem.stack(level));
                }

                ModItems.REACTOR_UPGRADES.forEach(item -> output.accept(item.get()));
                ModItems.GADGETS.values().forEach(item -> output.accept(item.get()));
                ModItems.SPAWN_EGGS.forEach(item -> output.accept(item.get()));
                for (ResearchProject project : ResearchProjects.all()) {
                    output.accept(BlueprintItem.of(project));
                }
            })
            .build()
    );

    private ModCreativeTabs() {
    }

    /** Two suits per row of nine: four pieces, an empty column, four pieces. What is not a suit starts on a row of its own. */
    public static List<ItemStack> suitRows(Collection<ItemStack> items) {
        List<ItemStack> rows = new ArrayList<>();
        List<ItemStack> others = new ArrayList<>();

        for (ItemStack stack : items) {
            if (stack.getItem() instanceof SuitArmorItem) {
                if (rows.size() % 9 == 4) {
                    rows.add(ItemStack.EMPTY);
                }

                rows.add(stack);
            } else {
                others.add(stack);
            }
        }

        while (!others.isEmpty() && rows.size() % 9 != 0) {
            rows.add(ItemStack.EMPTY);
        }

        rows.addAll(others);
        return rows;
    }

    private static List<RegistryObject<Item>> materials() {
        return List.of(
            ModItems.RAW_TITANIUM,
            ModItems.TITANIUM_INGOT,
            ModItems.ACHERON_BADGE,
            ModItems.RAW_PALLADIUM,
            ModItems.PALLADIUM_INGOT,
            ModItems.GOLD_TITANIUM_ALLOY,
            ModItems.ALLOY_PLATE,
            ModItems.SERVO_MOTOR,
            ModItems.THRUSTER,
            ModItems.REPULSOR_NODE,
            ModItems.HUD_CHIP,
            ModItems.AI_CORE,
            ModItems.ARC_REACTOR_CORE,
            ModItems.NEW_ELEMENT,
            ModItems.NANITES,
            ModItems.RECALL_IMPLANT,
            ModItems.RECALL_BRACELETS
        );
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}

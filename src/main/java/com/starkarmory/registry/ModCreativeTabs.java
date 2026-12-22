package com.starkarmory.registry;

import com.starkarmory.item.BlueprintItem;
import com.starkarmory.item.SuitcaseItem;
import com.starkarmory.research.ResearchProject;
import com.starkarmory.research.ResearchProjects;
import com.starkarmory.suit.DeployType;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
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
                ModItems.suitPieces().values().forEach(pieces -> pieces.values().forEach(piece -> output.accept(piece.get())));

                for (SuitDefinition suit : ModSuits.all()) {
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
                ModBlocks.creativeOrder().forEach(block -> output.accept(block.get()));

                for (RegistryObject<Item> item : materials()) {
                    output.accept(item.get());
                }

                for (ResearchProject project : ResearchProjects.all()) {
                    output.accept(BlueprintItem.of(project));
                }
            })
            .build()
    );

    private ModCreativeTabs() {
    }

    private static List<RegistryObject<Item>> materials() {
        return List.of(
            ModItems.RAW_TITANIUM,
            ModItems.TITANIUM_INGOT,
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
            ModItems.NEW_ELEMENT_REACTOR,
            ModItems.RECALL_IMPLANT,
            ModItems.RECALL_BRACELETS
        );
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}

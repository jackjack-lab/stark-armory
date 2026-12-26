package com.starksolution.research;

import com.google.common.base.Suppliers;
import com.starksolution.StarkSolution;
import com.starksolution.item.SuitcaseItem;
import com.starksolution.registry.ModItems;
import com.starksolution.registry.ModTags;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public final class ResearchProjects {
    public static final ResourceLocation NEW_ELEMENT = StarkSolution.id("new_element");
    private static List<ResearchProject> projects;
    private static Map<ResourceLocation, ResearchProject> byId;

    private ResearchProjects() {
    }

    public static synchronized List<ResearchProject> all() {
        if (projects == null) {
            build();
        }

        return projects;
    }

    @Nullable
    public static ResearchProject get(ResourceLocation id) {
        all();
        return byId.get(id);
    }

    @Nullable
    public static ResearchProject forSuit(SuitDefinition suit) {
        return get(suit.location());
    }

    public static int index(ResearchProject project) {
        return all().indexOf(project);
    }

    @Nullable
    public static ResearchProject byIndex(int index) {
        List<ResearchProject> list = all();
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    private static void build() {
        addExtras();
        List<ResearchProject> list = new ArrayList<>();

        for (SuitDefinition suit : ModSuits.all()) {
            list.add(SuitResearch.project(suit));
        }

        list.add(newElement());
        Map<ResourceLocation, ResearchProject> map = new LinkedHashMap<>();

        for (ResearchProject project : list) {
            map.put(project.id(), project);
        }

        byId = map;
        projects = List.copyOf(list);
    }

    private static void addExtras() {
        SuitResearch.addExtra(
            ModSuits.MARK_42.id(),
            new Fabrication(
                () -> new ItemStack(ModItems.RECALL_IMPLANT.get()),
                Suppliers.memoize(
                    () -> List.of(
                        MaterialCost.of(ModItems.AI_CORE.get(), 1),
                        MaterialCost.of(ModItems.HUD_CHIP.get(), 2),
                        MaterialCost.of(ModItems.GOLD_TITANIUM_ALLOY.get(), 2),
                        MaterialCost.of(Items.ENDER_PEARL, 2)
                    )
                )
            )
        );
        SuitResearch.addExtra(
            ModSuits.MARK_5.id(),
            new Fabrication(
                () -> SuitcaseItem.fresh(ModSuits.MARK_5),
                Suppliers.memoize(
                    () -> SuitResearch.wholeSuit(ModSuits.MARK_5, List.of(MaterialCost.of(Items.LEATHER, 4), MaterialCost.of(ModItems.ALLOY_PLATE.get(), 2)))
                )
            )
        );
        SuitResearch.addExtra(
            ModSuits.MARK_7.id(),
            new Fabrication(
                () -> new ItemStack(ModItems.RECALL_BRACELETS.get()),
                Suppliers.memoize(
                    () -> List.of(
                        MaterialCost.of(ModItems.GOLD_TITANIUM_ALLOY.get(), 2),
                        MaterialCost.of(ModItems.HUD_CHIP.get(), 1),
                        MaterialCost.of(ModItems.REPULSOR_NODE.get(), 2),
                        MaterialCost.of(Items.ENDER_PEARL, 1)
                    )
                )
            )
        );
    }

    private static ResearchProject newElement() {
        Fabrication element = new Fabrication(
            () -> new ItemStack(ModItems.NEW_ELEMENT.get()),
            Suppliers.memoize(
                () -> List.of(
                    MaterialCost.of(ModTags.Items.INGOTS_PALLADIUM, 2),
                    MaterialCost.of(Items.AMETHYST_SHARD, 4),
                    MaterialCost.of(net.minecraftforge.common.Tags.Items.DUSTS_GLOWSTONE, 4),
                    MaterialCost.of(net.minecraftforge.common.Tags.Items.GEMS_DIAMOND, 1)
                )
            )
        );
        Fabrication reactor = new Fabrication(
            () -> new ItemStack(ModItems.NEW_ELEMENT_REACTOR.get()),
            Suppliers.memoize(
                () -> List.of(
                    MaterialCost.of(ModItems.NEW_ELEMENT.get(), 2),
                    MaterialCost.of(ModItems.GOLD_TITANIUM_ALLOY.get(), 2),
                    MaterialCost.of(net.minecraftforge.common.Tags.Items.GLASS_COLORLESS, 1),
                    MaterialCost.of(net.minecraftforge.common.Tags.Items.DUSTS_REDSTONE, 4)
                )
            )
        );
        return new ResearchProject(
            NEW_ELEMENT,
            null,
            () -> new ItemStack(ModItems.NEW_ELEMENT.get()),
            List.of(ModSuits.MARK_3.location()),
            false,
            false,
            3000,
            Suppliers.memoize(
                () -> List.of(
                    MaterialCost.of(ModTags.Items.INGOTS_PALLADIUM, 8),
                    MaterialCost.of(net.minecraftforge.common.Tags.Items.GEMS_DIAMOND, 2),
                    MaterialCost.of(Items.AMETHYST_SHARD, 8),
                    MaterialCost.of(net.minecraftforge.common.Tags.Items.DUSTS_GLOWSTONE, 8)
                )
            ),
            List.of(element, reactor)
        );
    }
}

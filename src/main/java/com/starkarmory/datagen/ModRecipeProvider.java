package com.starkarmory.datagen;

import com.starkarmory.StarkArmory;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModItems;
import com.starkarmory.registry.ModTags;
import java.util.function.Consumer;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags.Items;

public final class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> out) {
        cook(
            out,
            "titanium_ingot",
            ModItems.TITANIUM_INGOT.get(),
            0.7F,
            ModItems.RAW_TITANIUM.get(),
            ModBlocks.TITANIUM_ORE.get(),
            ModBlocks.DEEPSLATE_TITANIUM_ORE.get()
        );
        cook(out, "palladium_ingot", ModItems.PALLADIUM_INGOT.get(), 1.0F, ModItems.RAW_PALLADIUM.get(), ModBlocks.DEEPSLATE_PALLADIUM_ORE.get());
        storage(out, ModItems.TITANIUM_INGOT.get(), ModBlocks.TITANIUM_BLOCK.get());
        storage(out, ModItems.PALLADIUM_INGOT.get(), ModBlocks.PALLADIUM_BLOCK.get());
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.GOLD_TITANIUM_ALLOY.get(), 2)
            .requires(ModTags.Items.INGOTS_TITANIUM)
            .requires(ModTags.Items.INGOTS_TITANIUM)
            .requires(Items.INGOTS_GOLD)
            .unlockedBy("has_titanium", has(ModTags.Items.INGOTS_TITANIUM))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ALLOY_PLATE.get(), 3)
            .pattern("AA")
            .define('A', ModItems.GOLD_TITANIUM_ALLOY.get())
            .unlockedBy("has_alloy", has(ModItems.GOLD_TITANIUM_ALLOY.get()))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SERVO_MOTOR.get(), 2)
            .pattern(" I ")
            .pattern("RTR")
            .pattern(" I ")
            .define('I', Items.INGOTS_IRON)
            .define('R', Items.DUSTS_REDSTONE)
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .unlockedBy("has_titanium", has(ModTags.Items.INGOTS_TITANIUM))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.THRUSTER.get())
            .pattern("T T")
            .pattern("TBT")
            .pattern("TRT")
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('B', net.minecraft.world.item.Items.BLAZE_POWDER)
            .define('R', Items.DUSTS_REDSTONE)
            .unlockedBy("has_blaze_powder", has(net.minecraft.world.item.Items.BLAZE_POWDER))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.REPULSOR_NODE.get())
            .pattern(" T ")
            .pattern("GRG")
            .pattern(" T ")
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('G', Items.DUSTS_GLOWSTONE)
            .define('R', Items.DUSTS_REDSTONE)
            .unlockedBy("has_titanium", has(ModTags.Items.INGOTS_TITANIUM))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HUD_CHIP.get(), 2)
            .pattern("RCR")
            .pattern("GPG")
            .define('R', Items.DUSTS_REDSTONE)
            .define('C', Items.INGOTS_COPPER)
            .define('G', Items.NUGGETS_GOLD)
            .define('P', Items.GLASS_PANES)
            .unlockedBy("has_redstone", has(Items.DUSTS_REDSTONE))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.AI_CORE.get())
            .pattern(" C ")
            .pattern("EDE")
            .pattern(" C ")
            .define('C', ModItems.HUD_CHIP.get())
            .define('E', Items.ENDER_PEARLS)
            .define('D', Items.GEMS_DIAMOND)
            .unlockedBy("has_hud_chip", has(ModItems.HUD_CHIP.get()))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ARC_REACTOR_CORE.get())
            .pattern("TCT")
            .pattern("CPC")
            .pattern("TCT")
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('C', Items.INGOTS_COPPER)
            .define('P', ModTags.Items.INGOTS_PALLADIUM)
            .unlockedBy("has_palladium", has(ModTags.Items.INGOTS_PALLADIUM))
            .save(out);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.STARK_MANUAL.get())
            .requires(net.minecraft.world.item.Items.BOOK)
            .requires(Items.INGOTS_IRON)
            .unlockedBy("has_book", has(net.minecraft.world.item.Items.BOOK))
            .save(out);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.NANITES.get(), 4)
            .requires(ModItems.ALLOY_PLATE.get())
            .requires(Items.DUSTS_REDSTONE)
            .requires(Items.DUSTS_REDSTONE)
            .requires(Items.DUSTS_GLOWSTONE)
            .requires(net.minecraft.world.item.Items.AMETHYST_SHARD)
            .requires(Items.ENDER_PEARLS)
            .unlockedBy("has_alloy_plate", has(ModItems.ALLOY_PLATE.get()))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.CRUDE_WORKBENCH.get())
            .pattern("III")
            .pattern("PCP")
            .pattern("P P")
            .define('I', Items.INGOTS_IRON)
            .define('P', ItemTags.PLANKS)
            .define('C', net.minecraft.world.item.Items.CRAFTING_TABLE)
            .unlockedBy("has_iron", has(Items.INGOTS_IRON))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.STARK_WORKBENCH.get())
            .pattern("GHG")
            .pattern("TCT")
            .pattern("T T")
            .define('G', Items.GLASS_PANES)
            .define('H', ModItems.HUD_CHIP.get())
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('C', ModBlocks.CRUDE_WORKBENCH.get())
            .unlockedBy("has_crude_workbench", has(ModBlocks.CRUDE_WORKBENCH.get()))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.ARC_REACTOR.get())
            .pattern("TRT")
            .pattern("RCR")
            .pattern("TRT")
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('R', Items.STORAGE_BLOCKS_REDSTONE)
            .define('C', ModItems.ARC_REACTOR_CORE.get())
            .unlockedBy("has_arc_reactor_core", has(ModItems.ARC_REACTOR_CORE.get()))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.HALL_OF_ARMOR.get())
            .pattern("TGT")
            .pattern("GAG")
            .pattern("TGT")
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('G', Items.GLASS)
            .define('A', net.minecraft.world.item.Items.ARMOR_STAND)
            .unlockedBy("has_titanium", has(ModTags.Items.INGOTS_TITANIUM))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.MECH_CASE.get())
            .pattern("HTH")
            .pattern("TPT")
            .pattern("HTH")
            .define('H', ModBlocks.HALL_OF_ARMOR.get())
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('P', ModItems.ALLOY_PLATE.get())
            .unlockedBy("has_hall_of_armor", has(ModBlocks.HALL_OF_ARMOR.get()))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.REPAIR_STATION.get())
            .pattern(" H ")
            .pattern("SAS")
            .pattern("TTT")
            .define('H', ModItems.HUD_CHIP.get())
            .define('S', ModItems.SERVO_MOTOR.get())
            .define('A', net.minecraft.world.item.Items.ANVIL)
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .unlockedBy("has_servo", has(ModItems.SERVO_MOTOR.get()))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.GANTRY.get())
            .pattern("SPS")
            .pattern("T T")
            .pattern("TBT")
            .define('S', ModItems.SERVO_MOTOR.get())
            .define('P', net.minecraft.world.item.Items.PISTON)
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('B', ModTags.Items.STORAGE_TITANIUM)
            .unlockedBy("has_servo", has(ModItems.SERVO_MOTOR.get()))
            .save(out);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.JARVIS_CORE.get())
            .pattern("THT")
            .pattern("HAH")
            .pattern("THT")
            .define('T', ModTags.Items.INGOTS_TITANIUM)
            .define('H', ModItems.HUD_CHIP.get())
            .define('A', ModItems.AI_CORE.get())
            .unlockedBy("has_ai_core", has(ModItems.AI_CORE.get()))
            .save(out);
    }

    private static void cook(Consumer<FinishedRecipe> out, String name, ItemLike result, float xp, ItemLike... inputs) {
        Ingredient ingredient = Ingredient.of(inputs);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.MISC, result, xp, 200)
            .unlockedBy(getHasName(inputs[0]), has(inputs[0]))
            .save(out, StarkArmory.id(name + "_from_smelting"));
        SimpleCookingRecipeBuilder.blasting(ingredient, RecipeCategory.MISC, result, xp, 100)
            .unlockedBy(getHasName(inputs[0]), has(inputs[0]))
            .save(out, StarkArmory.id(name + "_from_blasting"));
    }

    private static void storage(Consumer<FinishedRecipe> out, ItemLike ingot, ItemLike block) {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, block)
            .pattern("###")
            .pattern("###")
            .pattern("###")
            .define('#', ingot)
            .unlockedBy(getHasName(ingot), has(ingot))
            .save(out);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ingot, 9)
            .requires(block)
            .unlockedBy(getHasName(block), has(block))
            .save(out, StarkArmory.id(getItemName(ingot) + "_from_" + getItemName(block)));
    }
}

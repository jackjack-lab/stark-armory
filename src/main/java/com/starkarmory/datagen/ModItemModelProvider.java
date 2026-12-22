package com.starkarmory.datagen;

import com.starkarmory.registry.ModItems;
import java.util.List;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.client.model.generators.ModelFile.UncheckedModelFile;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.RegistryObject;

public final class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper files) {
        super(output, "starkarmory", files);
    }

    @Override
    protected void registerModels() {
        ModItems.suitPieces().forEach((suitId, pieces) -> pieces.forEach((type, piece) -> {
            String name = suitId + "_" + type.getName();
            this.withExistingParent(name, "item/generated").texture("layer0", this.modLoc("item/" + name));
        }));

        for (RegistryObject<Item> item : List.of(
            ModItems.NEW_ELEMENT_REACTOR,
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
            ModItems.BLUEPRINT,
            ModItems.RECALL_IMPLANT,
            ModItems.RECALL_BRACELETS,
            ModItems.SUITCASE,
            ModItems.NANO_HOUSING,
            ModItems.STARK_MANUAL
        )) {
            this.basicItem(item.get());
        }

        for (String block : List.of(
            "titanium_ore",
            "deepslate_titanium_ore",
            "deepslate_palladium_ore",
            "titanium_block",
            "palladium_block",
            "stark_workbench",
            "crude_workbench",
            "arc_reactor",
            "repair_station",
            "jarvis_core"
        )) {
            this.getBuilder(block).parent(new UncheckedModelFile(this.modLoc("block/" + block)));
        }

        for (String tall : List.of("hall_of_armor", "gantry")) {
            this.withExistingParent(tall, "item/generated").texture("layer0", this.modLoc("item/" + tall));
        }
    }
}

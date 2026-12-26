package com.starksolution.gadget;

import com.starksolution.registry.ModItems;
import com.starksolution.research.MaterialCost;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.Tags;

/** What the prototype bench can build. */
public enum Gadget {
    PULSE_GLOVE(20000, 1, () -> List.of(MaterialCost.of(ModItems.REPULSOR_NODE.get(), 1), MaterialCost.of(ModItems.TITANIUM_INGOT.get(), 3), MaterialCost.of(Items.LEATHER, 2))),
    SCAN_GLASSES(20000, 1, () -> List.of(MaterialCost.of(ModItems.HUD_CHIP.get(), 1), MaterialCost.of(ModItems.TITANIUM_INGOT.get(), 2), MaterialCost.of(Blocks.GLASS_PANE, 2))),
    HELPER_DRONE(
        40000,
        1,
        () -> List.of(
            MaterialCost.of(ModItems.THRUSTER.get(), 2),
            MaterialCost.of(ModItems.SERVO_MOTOR.get(), 2),
            MaterialCost.of(ModItems.HUD_CHIP.get(), 1),
            MaterialCost.of(Blocks.REDSTONE_LAMP, 1)
        )
    ),
    PULSE_GRENADE(0, 4, () -> List.of(MaterialCost.of(ModItems.PALLADIUM_INGOT.get(), 1), MaterialCost.of(Tags.Items.DUSTS_REDSTONE, 4), MaterialCost.of(Tags.Items.INGOTS_IRON, 2))),
    PORTABLE_BATTERY(
        400000,
        1,
        () -> List.of(MaterialCost.of(ModItems.GOLD_TITANIUM_ALLOY.get(), 2), MaterialCost.of(ModItems.PALLADIUM_INGOT.get(), 2), MaterialCost.of(Blocks.REDSTONE_BLOCK, 2))
    );

    /** Energy the bench spends on each. */
    public static final int BUILD_ENERGY = 10000;
    private final int capacity;
    private final int count;
    private final Supplier<List<MaterialCost>> cost;

    Gadget(int capacity, int count, Supplier<List<MaterialCost>> cost) {
        this.capacity = capacity;
        this.count = count;
        this.cost = cost;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** Energy the item holds; zero for what works without. */
    public int capacity() {
        return this.capacity;
    }

    public List<MaterialCost> cost() {
        return this.cost.get();
    }

    public Item item() {
        return ModItems.GADGETS.get(this).get();
    }

    public ItemStack result() {
        return new ItemStack(this.item(), this.count);
    }
}

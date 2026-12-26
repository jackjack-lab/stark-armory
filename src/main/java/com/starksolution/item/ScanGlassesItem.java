package com.starksolution.item;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.GadgetTrials;
import com.starksolution.gadget.Glasses;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/** Worn on the nose, in a slot of their own: the suits at hand, and a word on whatever one looks at. */
public class ScanGlassesItem extends GadgetItem implements ICurioItem {
    private static final int COST_PER_SECOND = 40;
    private static final int TRIAL_AFTER = 60;

    public ScanGlassesItem(Properties properties) {
        super(Gadget.SCAN_GLASSES, properties.stacksTo(1));
    }

    @Override
    public Component getDescription() {
        return Glasses.title();
    }

    @Override
    public Component getName(ItemStack stack) {
        return Glasses.title();
    }

    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        return slot.identifier().equals(Glasses.SLOT);
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    @Override
    public void curioTick(SlotContext slot, ItemStack stack) {
        if (!(slot.entity() instanceof ServerPlayer player)) {
            return;
        }

        this.topUp(stack, player);
        if (Glasses.lit(stack) && Glasses.covered(player)) {
            Glasses.light(player, stack, false);
        }

        boolean on = Glasses.lit(stack);
        if (on && player.tickCount % 20 == 0 && !player.getAbilities().instabuild) {
            setEnergy(stack, energy(stack) - COST_PER_SECOND);
            if (energy(stack) <= 0) {
                Glasses.light(player, stack, false);
            }
        }

        StarkPlayerData.get(player).ifPresent(data -> {
            data.setGlassesTicks(on ? data.glassesTicks() + 1 : 0);
            // One trial each time they are lit; after a failure they try again once they make sense.
            if (data.glassesTicks() == TRIAL_AFTER && !GadgetTrials.attempt(player, this.gadget)) {
                data.setGlassesTicks(-GadgetTrials.SCRAMBLE_TICKS);
            }
        });
    }
}

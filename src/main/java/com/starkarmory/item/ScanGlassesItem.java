package com.starkarmory.item;

import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.gadget.Gadget;
import com.starkarmory.gadget.GadgetTrials;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Worn on the nose, they describe what one looks at. */
public class ScanGlassesItem extends GadgetItem implements Equipable {
    private static final int COST_PER_SECOND = 40;
    private static final int TRIAL_AFTER = 60;

    public ScanGlassesItem(Properties properties) {
        super(Gadget.SCAN_GLASSES, properties.stacksTo(1));
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return this.swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (player instanceof ServerPlayer server && energy(stack) > 0) {
            if (player.tickCount % 20 == 0 && !player.getAbilities().instabuild) {
                setEnergy(stack, energy(stack) - COST_PER_SECOND);
            }

            StarkPlayerData.get(player).ifPresent(data -> {
                data.setGlassesTicks(data.glassesTicks() + 1);
                // One trial each time they are put on; after a failure they try again once they make sense.
                if (data.glassesTicks() == TRIAL_AFTER && !GadgetTrials.attempt(server, this.gadget)) {
                    data.setGlassesTicks(-GadgetTrials.SCRAMBLE_TICKS);
                }
            });
        }
    }
}

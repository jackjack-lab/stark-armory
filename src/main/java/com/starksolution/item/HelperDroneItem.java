package com.starksolution.item;

import com.starksolution.entity.HelperDroneEntity;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.GadgetTrials;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HelperDroneItem extends GadgetItem {
    public HelperDroneItem(Properties properties) {
        super(Gadget.HELPER_DRONE, properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            if (HelperDroneEntity.of(server) != null) {
                player.displayClientMessage(Component.translatable("message.starkarmory.drone_already"), true);
                return InteractionResultHolder.fail(stack);
            } else if (energy(stack) < 1000) {
                player.displayClientMessage(Component.translatable("message.starkarmory.gadget_flat"), true);
                return InteractionResultHolder.fail(stack);
            }

            // Even a drone that goes wrong takes off: it just makes a fool of itself.
            HelperDroneEntity.launch(server, energy(stack), !GadgetTrials.attempt(server, this.gadget));
            stack.shrink(1);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}

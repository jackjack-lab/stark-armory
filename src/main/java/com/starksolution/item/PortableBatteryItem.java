package com.starksolution.item;

import com.starksolution.energy.SuitEnergy;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.GadgetTrials;
import com.starksolution.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Keeps the other gadgets charged from the pocket; held to the chest it fills the reactor or the suit. */
public class PortableBatteryItem extends GadgetItem {
    public PortableBatteryItem(Properties properties) {
        super(Gadget.PORTABLE_BATTERY, properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 25;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            int moved = SuitEnergy.receive(player, energy(stack), true);
            if (moved <= 0) {
                player.displayClientMessage(Component.translatable("message.starkarmory.battery_nothing"), true);
            } else if (GadgetTrials.attempt(player, this.gadget)) {
                setEnergy(stack, energy(stack) - SuitEnergy.receive(player, moved, false));
                level.playSound(null, player.blockPosition(), ModSounds.REPULSOR_CHARGE.get(), SoundSource.PLAYERS, 0.6F, 1.3F);
            }
        }

        return stack;
    }
}

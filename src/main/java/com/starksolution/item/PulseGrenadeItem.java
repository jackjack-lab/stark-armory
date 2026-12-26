package com.starksolution.item;

import com.starksolution.entity.PulseGrenadeEntity;
import com.starksolution.gadget.Gadget;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class PulseGrenadeItem extends GadgetItem {
    public PulseGrenadeItem(Properties properties) {
        super(Gadget.PULSE_GRENADE, properties.stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F, 0.6F);
        player.getCooldowns().addCooldown(this, 20);
        if (!level.isClientSide) {
            PulseGrenadeEntity grenade = new PulseGrenadeEntity(level, player);
            grenade.setItem(stack);
            grenade.shootFromRotation(player, player.getXRot(), player.getYRot(), -10.0F, 0.9F, 0.5F);
            level.addFreshEntity(grenade);
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}

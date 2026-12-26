package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitIntegrity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;

public final class ExtremisRepairAbility extends Ability {
    private static final int FOOD_COST = 4;

    public ExtremisRepairAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(500).cooldown(200));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        FoodData food = player.getFoodData();
        if (food.getFoodLevel() < 4 && !player.getAbilities().instabuild) {
            hudMessage(player, Component.translatable("hud.starkarmory.extremis_hungry"), true);
            return false;
        }

        if (!player.getAbilities().instabuild) {
            food.setFoodLevel(food.getFoodLevel() - 4);
        }

        player.heal(8.0F);

        for (ItemStack piece : player.getInventory().armor) {
            if (piece.getItem() instanceof SuitArmorItem && !SuitIntegrity.isDamaged(piece)) {
                SuitIntegrity.set(piece, Math.min(SuitIntegrity.max(piece), SuitIntegrity.get(piece) + SuitIntegrity.max(piece) / 4));
            }
        }

        ctx.level().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.3, 0.6, 0.3, 0.01);
        playSound(player, SoundEvents.BLAZE_AMBIENT, 0.8F, 1.6F);
        return true;
    }
}

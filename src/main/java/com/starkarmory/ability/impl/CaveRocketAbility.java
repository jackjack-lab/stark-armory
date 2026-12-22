package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.entity.MicroMissileEntity;
import com.starkarmory.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class CaveRocketAbility extends Ability {
    public CaveRocketAbility() {
        super(Ability.Properties.of(AbilitySlot.MISSILES, InputType.TAP).energy(1500).cooldown(60).pose(ActionPose.REPULSOR_LEFT));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (!player.getAbilities().instabuild && !takeGunpowder(player.getInventory())) {
            hudMessage(player, Component.translatable("hud.starkarmory.no_gunpowder"), true);
            return false;
        } else {
            Vec3 look = player.getLookAngle();
            Vec3 from = AbilityTargets.handPos(player, true);
            Vec3 aim = player.getEyePosition().add(look.scale(64.0));
            ctx.level()
                .addFreshEntity(
                    MicroMissileEntity.create(ctx.level(), player, from, look.scale(1.1), null, aim, 14.0F * ctx.damageScale(), 3.2F)
                        .flight(0, 0.0F, 1.5F, 0.06F)
                );
            player.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y, from.z, 8, 0.1, 0.1, 0.1, 0.02);
            playSound(player, ModSounds.MISSILE_LAUNCH.get(), 1.2F, 0.7F);
            showPose(player, ActionPose.REPULSOR_LEFT, 10, false);
            return true;
        }
    }

    private static boolean takeGunpowder(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(Items.GUNPOWDER)) {
                inventory.getItem(i).shrink(1);
                return true;
            }
        }

        return false;
    }
}

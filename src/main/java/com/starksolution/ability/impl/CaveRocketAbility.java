package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.entity.MicroMissileEntity;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class CaveRocketAbility extends Ability {
    public CaveRocketAbility() {
        super(Ability.Properties.of(AbilitySlot.MISSILES, InputType.TAP).energy(1500).cooldown(60).pose(ActionPose.REPULSOR_LEFT));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        Vec3 look = player.getLookAngle();
        Vec3 from = AbilityTargets.handPos(player, true);
        Vec3 aim = player.getEyePosition().add(look.scale(64.0));
        ctx.level()
            .addFreshEntity(
                MicroMissileEntity.create(ctx.level(), player, from, look.scale(1.1), null, aim, ctx.damage(this, 14.0F), 3.2F)
                    .flight(0, 0.0F, 1.5F, 0.06F)
            );
        player.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y, from.z, 8, 0.1, 0.1, 0.1, 0.02);
        playSound(player, ModSounds.MISSILE_LAUNCH.get(), 1.2F, 0.7F);
        showPose(player, ActionPose.REPULSOR_LEFT, 10, false);
        return true;
    }
}

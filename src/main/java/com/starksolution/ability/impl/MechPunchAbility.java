package com.starksolution.ability.impl;

import net.minecraft.network.chat.Component;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.entity.MechEntity;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class MechPunchAbility extends Ability {
    private static final float DAMAGE = 14.0F;

    public MechPunchAbility() {
        super(Ability.Properties.of(AbilitySlot.REPULSOR, InputType.TAP).energy(600).cooldown(12));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        LivingEntity body = MechAttacks.body(player);
        boolean mech = body instanceof MechEntity;
        boolean right = true;
        if (body instanceof MechEntity machine) {
            int arm = machine.freeArm(machine.nextFist());
            if (arm < 0) {
                hudMessage(player, Component.translatable("hud.starkarmory.no_arms"), true);
                return false;
            }

            right = arm == 0;
        }

        if (body instanceof MechEntity heavy) {
            heavy.triggerAnim("arms", right ? "punch_right" : "punch_left");
        } else {
            showPose(player, right ? ActionPose.REPULSOR_RIGHT : ActionPose.REPULSOR_LEFT, 6, false);
        }

        playSound(player, ModSounds.PIECE_WHOOSH.get(), 0.8F, 0.6F);
        LivingEntity target = MechAttacks.inFront(player, body, mech ? 4.5 : 3.0);
        if (target == null) {
            return true;
        }

        AbilityTargets.hurt(target, player.damageSources().playerAttack(player), 14.0F * ctx.damageScale() * (mech ? 1.0F : 0.6F));
        Vec3 away = target.position().subtract(body.position()).multiply(1.0, 0.0, 1.0);
        Vec3 push = (away.lengthSqr() < 1.0E-4 ? player.getLookAngle() : away.normalize()).scale(mech ? 1.8 : 1.0);
        target.push(push.x, mech ? 0.5 : 0.3, push.z);
        target.hurtMarked = true;
        ctx.level().sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + target.getBbHeight() / 2.0F, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        ctx.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.LANDING_IMPACT.get(), player.getSoundSource(), 1.0F, 1.4F);
        return true;
    }
}

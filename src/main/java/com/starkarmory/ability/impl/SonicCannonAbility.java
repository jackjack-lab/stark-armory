package com.starkarmory.ability.impl;

import net.minecraftforge.common.Tags.EntityTypes;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.registry.ModEffects;
import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class SonicCannonAbility extends Ability {
    private static final double RANGE = 14.0;
    private static final double CONE = 0.85;

    public SonicCannonAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(4000).cooldown(140).pose(ActionPose.CANNON));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        Vec3 eye = player.getEyePosition();
        Vec3 dir = player.getLookAngle();

        for (double d = 1.5; d <= RANGE; d += 1.5) {
            Vec3 p = eye.add(dir.scale(d));
            ctx.level().sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }

        int stun = ctx.ticks(this, "stun", 0);
        int slow = ctx.ticks(this, "slow", 100);
        for (LivingEntity target : AbilityTargets.inCone(player, eye, dir, RANGE, CONE)) {
            AbilityTargets.hurt(target, ctx.level().damageSources().sonicBoom(player), 3.0F * ctx.damageScale());
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, 3));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, slow, 1));
            if (stun > 0 && !target.getType().is(EntityTypes.BOSSES)) {
                target.addEffect(new MobEffectInstance(ModEffects.STUNNED.get(), stun, 0), player);
            }

            if (target instanceof Player) {
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
            }
        }

        showPose(player, ActionPose.CANNON, 10, false);
        playSound(player, ModSounds.SONIC_WAVE.get(), 1.4F, 1.0F);
        return true;
    }
}

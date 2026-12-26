package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.ability.Shockwave;
import com.starksolution.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class PunchAbility extends Ability {
    private static final double REACH = 4.5;
    private final float damage;
    private final float knockback;
    private final double shockwave;
    private final boolean left;

    public PunchAbility(InputType input, int energy, int cooldown, float damage, float knockback, double shockwave, boolean left) {
        super(
            Ability.Properties.of(AbilitySlot.SECONDARY, input)
                .energy(energy)
                .cooldown(cooldown)
                .charge(30, 0.2F)
                .pose(left ? ActionPose.REPULSOR_LEFT : ActionPose.REPULSOR_RIGHT)
        );
        this.damage = damage;
        this.knockback = knockback;
        this.shockwave = shockwave;
        this.left = left;
    }

    @Override
    public void startCharging(ServerPlayer player) {
        playSound(player, ModSounds.REPULSOR_CHARGE.get(), 0.8F, 0.6F);
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        Vec3 eye = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        Vec3 end = AbilityTargets.beamEnd(ctx.level(), player, eye, dir, 4.5);
        LivingEntity target = AbilityTargets.alongBeam(ctx.level(), player, eye, end, 0.7)
            .stream()
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
            .orElse(null);
        showPose(player, this.left ? ActionPose.REPULSOR_LEFT : ActionPose.REPULSOR_RIGHT, 6, false);
        com.starksolution.block.AcheronDoorBlock.blast(ctx.level(), end, 0.4);
        if (target == null && this.shockwave <= 0.0) {
            return false;
        }

        float power = this.input() == InputType.CHARGE ? 0.35F + 0.65F * ctx.charge() : 1.0F;
        Vec3 impact = target != null ? target.getBoundingBox().getCenter() : end;
        if (target != null) {
            AbilityTargets.hurt(target, ctx.level().damageSources().playerAttack(player), ctx.damage(this, this.damage) * power);
            Vec3 throwDir = new Vec3(dir.x, 0.0, dir.z).normalize();
            double push = this.knockback * power;
            double lift = 0.3 + 0.2 * push;
            float blocks = ctx.value(this, "knockback", 0.0F);
            if (blocks > 0.0F) {
                lift = 0.5;
                push = AbilityTargets.leapSpeed(blocks, lift);
                target.setDeltaMovement(Vec3.ZERO);
            }

            target.push(throwDir.x * push, lift, throwDir.z * push);
            target.hurtMarked = true;
        }

        if (this.shockwave > 0.0) {
            Shockwave.blast(ctx.level(), player, player, impact, this.shockwave * power, this.damage * 0.5F * power * ctx.damageScale(), 1.5F * power);
            Shockwave.effects(ctx.level(), player, impact, this.shockwave * power, 1.2F, 0.6F * power);
        }

        ctx.level().sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
        playSound(player, ModSounds.HEAVY_PUNCH.get(), 1.2F, 0.9F);
        return true;
    }
}

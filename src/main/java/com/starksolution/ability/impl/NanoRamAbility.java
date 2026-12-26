package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Both fists swell into rams and strike together: everybody ahead flies away. */
public final class NanoRamAbility extends Ability {
    private static final int IMPACT = 9;

    public NanoRamAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(2500).cooldown(80));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ctx.state().startChannel(this, IMPACT + 1, 1.0F);
        showPose(ctx.player(), ActionPose.RAM, 20, false);
        playSound(ctx.player(), ModSounds.NANO_WEAPON.get(), 1.0F, 0.7F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick != IMPACT) {
            return;
        }

        ServerPlayer player = ctx.player();
        Vec3 look = player.getLookAngle();
        Vec3 flat = AbilityTargets.forward(player.getYRot());
        double push = AbilityTargets.leapSpeed(ctx.value(this, "knockback", 7.0F), 0.45);
        for (LivingEntity target : AbilityTargets.inCone(player, player.getEyePosition(), look, ctx.value(this, "reach", 4.0F), 0.6)) {
            AbilityTargets.hurtRapid(target, ctx.level().damageSources().playerAttack(player), ctx.damage(this, 14.0F));
            target.setDeltaMovement(flat.x * push, 0.45, flat.z * push);
            target.hurtMarked = true;
        }

        player.push(look.x * 0.5, look.y * 0.3, look.z * 0.5);
        player.hurtMarked = true;
        Vec3 at = player.getEyePosition().add(look.scale(2.0));
        ctx.level().sendParticles(ParticleTypes.EXPLOSION, at.x, at.y - 0.3, at.z, 2, 0.4, 0.2, 0.4, 0.0);
        playSound(player, ModSounds.HEAVY_PUNCH.get(), 1.4F, 0.75F);
    }
}

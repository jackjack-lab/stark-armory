package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class LaserSweepAbility extends Ability {
    private static final int DURATION = 16;
    private static final double RANGE = 16.0;
    private static final float ARC = 90.0F;
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 1.0F);

    public LaserSweepAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(5000).cooldown(200).pose(ActionPose.LASER));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ctx.state().startChannel(this, 16, 1.0F);
        showPose(player, ActionPose.LASER, 16, false);
        playSound(player, ModSounds.LASER.get(), 1.0F, 0.9F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float offset = -45.0F + 90.0F * tick / 15.0F;
        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.LASER, player, player);
        float damage = 3.0F * ctx.damageScale();

        for (int side = 0; side < 2; side++) {
            boolean left = side == 0;
            Vec3 dir = Vec3.directionFromRotation(player.getXRot(), player.getYRot() + (left ? -offset : offset));
            Vec3 start = AbilityTargets.handPos(player, left);
            Vec3 end = AbilityTargets.beamEnd(level, player, start, dir, 16.0);
            if (tick % 2 == 0) {
                for (LivingEntity target : AbilityTargets.alongBeam(level, player, start, end, 0.3)) {
                    AbilityTargets.hurtRapid(target, source, damage);
                    target.setSecondsOnFire(3);
                }
            }

            double length = start.distanceTo(end);

            for (double d = 0.4; d < length; d += 0.5) {
                Vec3 p = start.add(dir.scale(d));
                level.sendParticles(BEAM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }

            level.sendParticles(ParticleTypes.SMALL_FLAME, end.x, end.y, end.z, 2, 0.05, 0.05, 0.05, 0.01);
        }

        if (tick % 4 == 0) {
            playSound(player, ModSounds.LASER.get(), 0.5F, 1.3F);
        }
    }
}

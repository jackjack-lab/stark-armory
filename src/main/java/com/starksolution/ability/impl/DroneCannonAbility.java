package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.registry.ModParticles;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The four drones on the back rise, circle in front of the pilot and fire as one. */
public final class DroneCannonAbility extends Ability {
    private static final int JOIN = 20;
    private static final int FIRE = 30;

    public DroneCannonAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(9000).cooldown(400));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ctx.state().startChannel(this, FIRE + 1, 1.0F);
        playSound(ctx.player(), ModSounds.DRONE_LINK.get(), 1.2F, 1.0F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        Vec3 look = player.getLookAngle();
        Vec3 right = AbilityTargets.right(player.getYRot());
        Vec3 up = right.cross(look);
        Vec3 muzzle = player.getEyePosition().add(look.scale(1.3)).add(0.0, 0.45, 0.0);
        if (tick < FIRE) {
            Vec3 back = player.position().add(0.0, 1.2, 0.0).subtract(AbilityTargets.forward(player.getYRot()).scale(0.45));
            float share = Mth.clamp((float)tick / JOIN, 0.0F, 1.0F);
            for (int i = 0; i < 4; i++) {
                double angle = Math.PI / 4.0 + Math.PI / 2.0 * i + tick * 0.25;
                double radius = 0.75 - 0.4 * tick / FIRE;
                Vec3 rest = back.add(right.scale(i % 2 == 0 ? 0.3 : -0.3)).add(0.0, i < 2 ? 0.25 : -0.25, 0.0);
                Vec3 place = muzzle.add(right.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
                Vec3 at = rest.lerp(place, share).add(0.0, Math.sin(share * Math.PI) * 0.8, 0.0);
                ctx.level().sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
                ctx.level().sendParticles(ModParticles.REPULSOR_SPARK.get(), at.x, at.y, at.z, 3, 0.06, 0.06, 0.06, 0.0);
            }

            return;
        }

        ctx.level().addFreshEntity(
            RepulsorBlastEntity.create(ctx.level(), player, muzzle, look.scale(3.0), 0.8F, ctx.damage(this, 24.0F), 0.0F, ctx.suit().palette().glow())
        );
        playSound(player, ModSounds.UNIBEAM.get(), 1.3F, 1.2F);
    }
}

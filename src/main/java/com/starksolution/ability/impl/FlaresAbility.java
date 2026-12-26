package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityFx;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.ability.ModAbilities;
import com.starksolution.entity.StarkProjectile;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class FlaresAbility extends Ability {
    private static final double RADIUS = 7.0;
    private final int duration;
    private final double radius;

    public FlaresAbility() {
        this(60, 7.0, 2500, 300);
    }

    public FlaresAbility(int duration, double radius, int energy, int cooldown) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(energy).cooldown(cooldown));
        this.duration = duration;
        this.radius = radius;
    }

    public static double radiusFor(SuitDefinition suit) {
        double best = 7.0;

        for (Ability ability : ModAbilities.of(suit)) {
            if (ability instanceof FlaresAbility flares) {
                best = Math.max(best, flares.radius);
            }
        }

        return best;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ctx.state().setFlareTicks(this.duration);
        deflect(player, this.radius);
        showFx(player, AbilityFx.FLARES, 20, 1.0F);
        playSound(player, ModSounds.FLARE.get(), 1.2F, 1.0F);
        return true;
    }

    public static void deflect(ServerPlayer player, double radius) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.getBoundingBox().getCenter();

        for (Projectile projectile : level.getEntitiesOfClass(
            Projectile.class, player.getBoundingBox().inflate(radius), p -> !(p instanceof StarkProjectile) && p.getOwner() != player
        )) {
            Vec3 velocity = projectile.getDeltaMovement();
            Vec3 toPilot = center.subtract(projectile.position());
            if (!(velocity.lengthSqr() < 1.0E-4) && !(velocity.dot(toPilot) <= 0.0)) {
                Vec3 away = projectile.position().subtract(center);
                if (away.lengthSqr() < 1.0E-4) {
                    away = velocity.scale(-1.0);
                }

                Vec3 bounce = away.normalize().add(0.0, 0.4, 0.0).normalize().scale(Math.max(0.5, velocity.length() * 0.8));
                projectile.setDeltaMovement(bounce);
                if (projectile instanceof AbstractHurtingProjectile powered) {
                    powered.xPower = bounce.x * 0.1;
                    powered.yPower = bounce.y * 0.1;
                    powered.zPower = bounce.z * 0.1;
                }

                projectile.setOwner(player);
                projectile.hurtMarked = true;
                level.sendParticles(ParticleTypes.FIREWORK, projectile.getX(), projectile.getY(), projectile.getZ(), 8, 0.1, 0.1, 0.1, 0.08);
            }
        }
    }
}

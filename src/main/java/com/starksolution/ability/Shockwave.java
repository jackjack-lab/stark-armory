package com.starksolution.ability;

import com.starksolution.config.CommonConfig;
import com.starksolution.network.AbilityFxPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Shockwave {
    private Shockwave() {
    }

    public static void blast(ServerLevel level, Entity source, @Nullable Player attacker, Vec3 center, double radius, float damage, float strength) {
        blast(level, source, attacker, center, radius, damage, strength, false);
    }

    /** With even damage everybody within the radius takes the same. */
    public static void blast(
        ServerLevel level, Entity source, @Nullable Player attacker, Vec3 center, double radius, float damage, float strength, boolean even
    ) {
        AABB area = new AABB(center, center).inflate(radius, 2.0, radius);
        DamageSource cause = attacker != null
            ? level.damageSources().playerAttack(attacker)
            : level.damageSources().mobAttack(source instanceof LivingEntity living ? living : null);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, e -> affects(source, attacker, e))) {
            double distance = target.position().distanceTo(center);
            if (!(distance > radius)) {
                float falloff = (float)(1.0 - distance / radius);
                if (damage > 0.0F && (target instanceof Enemy || target instanceof Player)) {
                    float amount = even ? damage : damage * falloff;
                    if (target instanceof Player) {
                        amount *= CommonConfig.PVP_MULTIPLIER.get().floatValue();
                    }

                    AbilityTargets.strike(target, cause, amount);
                }

                Vec3 away = target.position().subtract(center).multiply(1.0, 0.0, 1.0);
                Vec3 push = (away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize()).scale(0.6 + strength * 0.5 * falloff);
                target.push(push.x, 0.35 + 0.15 * strength, push.z);
                target.hurtMarked = true;
            }
        }
    }

    public static void effects(ServerLevel level, Entity source, Vec3 center, double radius, float volume, float shake) {
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.2, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        int count = (int)Math.max(16.0, radius * 8.0);

        for (int i = 0; i < count; i++) {
            double angle = i * ((Math.PI * 2) / count);
            level.sendParticles(
                ParticleTypes.CLOUD,
                center.x + Math.cos(angle) * radius * 0.6,
                center.y + 0.1,
                center.z + Math.sin(angle) * radius * 0.6,
                1,
                Math.cos(angle) * 0.1,
                0.02,
                Math.sin(angle) * 0.1,
                0.15
            );
        }

        BlockState ground = level.getBlockState(BlockPos.containing(center).below());
        if (!ground.isAir()) {
            level.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, ground),
                center.x,
                center.y + 0.1,
                center.z,
                (int)(20.0 + radius * 6.0),
                radius * 0.4,
                0.1,
                radius * 0.4,
                0.15
            );
        }

        level.playSound(null, center.x, center.y, center.z, ModSounds.LANDING_IMPACT.get(), SoundSource.NEUTRAL, volume, 0.9F + level.random.nextFloat() * 0.2F);
        if (shake > 0.0F) {
            ModNetwork.sendToTrackingAndSelf(source, new AbilityFxPacket(source.getId(), AbilityFx.SHOCKWAVE, (int)Math.round(radius * 4.0), shake));
        }
    }

    private static boolean affects(Entity source, @Nullable Player attacker, LivingEntity target) {
        if (target != source && target != attacker && target.isAlive() && !target.isSpectator()) {
            if (target.getVehicle() != source && source.getVehicle() != target) {
                if (attacker != null && target instanceof TamableAnimal pet && pet.isOwnedBy(attacker)) {
                    return false;
                } else if (Allegiance.allies(source, target)) {
                    return false;
                } else if (target instanceof Player other) {
                    Player responsible = attacker != null ? attacker : Allegiance.controller(source);
                    return responsible != null ? responsible.canHarmPlayer(other) : Allegiance.side(source) == null;
                } else {
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}

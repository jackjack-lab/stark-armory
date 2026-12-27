package com.starksolution.ability;

import com.starksolution.config.CommonConfig;
import com.starksolution.entity.StarkProjectile;
import com.starksolution.entity.SuitPieceEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import org.jetbrains.annotations.Nullable;

public final class AbilityExplosions {
    private AbilityExplosions() {
    }

    public static void detonate(Entity projectile, @Nullable Entity owner, Vec3 pos, float radius, float damage) {
        detonate(projectile, owner, pos, radius, damage, null);
    }

    public static void detonate(Entity projectile, @Nullable Entity owner, Vec3 pos, float radius, float damage, @Nullable DamageSource source) {
        if (projectile.level() instanceof ServerLevel level) {
            ExplosionInteraction blocks = CommonConfig.EXPLOSIONS_BREAK_BLOCKS.get() ? ExplosionInteraction.TNT : ExplosionInteraction.NONE;
            level.explode(projectile, pos.x, pos.y, pos.z, radius, blocks);
            level.sendParticles(com.starksolution.registry.ModParticles.BLAST.get(), pos.x, pos.y, pos.z, 0, radius, 0.0, 0.0, 1.0);
            if (CommonConfig.LIGHTS_EXPLOSIONS.get()) {
                com.starksolution.suit.SuitLights.flash(level, pos, com.starksolution.suit.SuitLights.EXPLOSION, 6);
            }
            MechRubble.shot(owner, pos, radius);
            if (!(owner instanceof com.starksolution.acheron.AcheronMob)) {
                com.starksolution.block.AcheronDoorBlock.blast(level, pos, 0.8);
            }
            if (source == null) {
                source = level.damageSources().explosion(projectile, owner);
            }

            AABB area = new AABB(pos, pos).inflate(radius + 1.0F);

            for (Entity entity : level.getEntities(projectile, area, e -> AbilityTargets.canHarm(owner, e))) {
                LivingEntity target = (LivingEntity)entity;
                double distance = target.getBoundingBox().getCenter().distanceTo(pos) - target.getBbWidth() / 2.0F;
                if (!(distance > radius)) {
                    float falloff = (float)Mth.clamp(1.0 - distance / radius, 0.25, 1.0);
                    if (target.getBoundingBox().inflate(0.6).contains(pos)) {
                        falloff = 1.0F;
                    }

                    AbilityTargets.hurtRapid(target, source, damage * falloff);
                    Vec3 away = target.position().subtract(pos).multiply(1.0, 0.0, 1.0);
                    Vec3 push = (away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize()).scale(0.6 * falloff);
                    target.push(push.x, 0.25 + 0.2 * falloff, push.z);
                }
            }
        }
    }

    public static void onDetonate(Detonate event) {
        Entity direct = event.getExplosion().getDirectSourceEntity();
        if (direct instanceof StarkProjectile || direct instanceof SuitPieceEntity) {
            event.getAffectedEntities().clear();
        }
    }
}

package com.starksolution.entity;

import com.starksolution.config.CommonConfig;
import com.starksolution.gadget.Disruptable;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.GadgetTrials;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** Bursts on contact into a pulse that switches off small machines and does nothing to living beings. */
public class PulseGrenadeEntity extends ThrowableItemProjectile {
    public PulseGrenadeEntity(EntityType<? extends PulseGrenadeEntity> type, Level level) {
        super(type, level);
    }

    public PulseGrenadeEntity(Level level, LivingEntity thrower) {
        super(ModEntities.PULSE_GRENADE.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Gadget.PULSE_GRENADE.item();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level() instanceof ServerLevel level) {
            if (this.getOwner() instanceof ServerPlayer player && !GadgetTrials.attempt(player, Gadget.PULSE_GRENADE)) {
                // A dud: confetti, and the grenade can be picked up again.
                level.sendParticles(ParticleTypes.NOTE, this.getX(), this.getY() + 0.5, this.getZ(), 12, 0.6, 0.4, 0.6, 1.0);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.4, this.getZ(), 16, 0.6, 0.4, 0.6, 0.0);
                level.playSound(null, this.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, 1.7F);
                this.spawnAtLocation(this.getItem().copyWithCount(1));
            } else {
                this.pulse(level);
            }

            this.discard();
        }
    }

    private void pulse(ServerLevel level) {
        double radius = CommonConfig.PULSE_GRENADE_RADIUS.get();
        for (Entity entity : level.getEntities(this, this.getBoundingBox().inflate(radius))) {
            if (entity instanceof Disruptable machine && entity.distanceToSqr(this) <= radius * radius) {
                machine.disrupt(CommonConfig.PULSE_GRENADE_TICKS.get());
            }
        }

        for (int i = 0; i < 72; i++) {
            float angle = i * Mth.TWO_PI / 72.0F;
            double r = radius * (1 + i % 3) / 3.0;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX() + Mth.cos(angle) * r, this.getY() + 0.3, this.getZ() + Mth.sin(angle) * r, 1, 0.0, 0.15, 0.0, 0.05);
        }

        level.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 0.3, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, this.blockPosition(), ModSounds.SONIC_WAVE.get(), SoundSource.PLAYERS, 0.8F, 1.6F);
    }
}

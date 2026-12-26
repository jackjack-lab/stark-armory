package com.starksolution.client.flight;

import com.starksolution.config.ClientConfig;
import com.starksolution.flight.BoostPhase;
import com.starksolution.registry.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Rises for the three seconds before a boost and dies away at once if the pilot lets go. */
final class BoostChargeSound extends AbstractTickableSoundInstance {
    private final LivingEntity entity;

    BoostChargeSound(LivingEntity entity) {
        super(ModSounds.BOOST_CHARGE.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.entity = entity;
        this.volume = 0.7F * ClientConfig.FLIGHT_VOLUME.get().floatValue();
        this.follow();
    }

    private void follow() {
        this.x = this.entity.getX();
        this.y = this.entity.getY() + 0.6;
        this.z = this.entity.getZ();
    }

    @Override
    public void tick() {
        this.follow();
        FlightVisuals.Entry entry = FlightVisuals.get(this.entity);
        if (this.entity.isRemoved() || entry == null || entry.boost() != BoostPhase.CHARGING) {
            this.volume *= 0.6F;
            if (this.volume < 0.02F) {
                this.stop();
            }
        }
    }
}

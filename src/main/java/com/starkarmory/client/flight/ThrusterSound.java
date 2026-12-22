package com.starkarmory.client.flight;

import com.starkarmory.registry.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import com.starkarmory.entity.SuitShellEntity;

public final class ThrusterSound extends AbstractTickableSoundInstance {
    private final LivingEntity player;
    private float level;

    public ThrusterSound(LivingEntity player) {
        super(ModSounds.THRUSTER_LOOP.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }

    @Override
    public void tick() {
        if (this.player.isRemoved()) {
            this.stop();
        } else {
            float target = switch (FlightVisuals.state(this.player)) {
                case HOVER -> 0.45F;
                case FLY, SLAM -> 0.7F;
                case BOOST -> 1.0F;
                case ICED -> 0.3F;
                case NONE, LANDING, TOUCHDOWN -> 0.0F;
            };
            this.level = this.level + (target - this.level) * 0.2F;
            if (target == 0.0F && this.level < 0.02F) {
                this.stop();
            } else {
                double dx = this.player.getX() - this.player.xo;
                double dy = this.player.getY() - this.player.yo;
                double dz = this.player.getZ() - this.player.zo;
                double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
                this.volume = Math.max(0.01F, this.player instanceof SuitShellEntity ? this.level * 0.45F : this.level);
                this.pitch = 0.8F + (float)Math.min(speed, 2.5) * 0.24F;
                this.x = this.player.getX();
                this.y = this.player.getY() + 0.6;
                this.z = this.player.getZ();
            }
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    public boolean ofSuit() {
        return this.player instanceof SuitShellEntity;
    }

    public boolean follows(LivingEntity other) {
        return this.player == other;
    }
}

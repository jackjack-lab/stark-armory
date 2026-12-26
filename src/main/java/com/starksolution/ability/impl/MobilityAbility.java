package com.starksolution.ability.impl;

import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class MobilityAbility extends Ability {
    public static final String SAFE_LANDING = "starkarmory.safe_landing";
    private final MobilityAbility.Kind kind;

    public MobilityAbility(MobilityAbility.Kind kind, int energy, int cooldown) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(energy).cooldown(cooldown));
        this.kind = kind;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();

        Vec3 push = switch (this.kind) {
            case STARBOOST -> flat.scale(0.5).add(0.0, 3.4, 0.0);
            case ROCKET_JUMP -> flat.scale(AbilityTargets.leapSpeed(ctx.value(this, "distance", 12.0F), 1.0)).add(0.0, 1.0, 0.0);
        };
        player.setDeltaMovement(push);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        player.getPersistentData().putLong("starkarmory.safe_landing", player.level().getGameTime() + 100L);
        Vec3 behind = player.position().add(0.0, 0.8, 0.0).subtract(push.normalize().scale(0.8));
        player.serverLevel()
            .sendParticles(
                ParticleTypes.EXPLOSION,
                behind.x,
                behind.y,
                behind.z,
                3,
                0.3,
                0.3,
                0.3,
                0.05
            );
        player.serverLevel().sendParticles(ParticleTypes.FLAME, behind.x, behind.y, behind.z, 20, 0.2, 0.2, 0.2, 0.08);
        playSound(
            player,
            ModSounds.MISSILE_LAUNCH.get(),
            1.0F,
            this.kind == MobilityAbility.Kind.STARBOOST ? 0.7F : 1.1F
        );
        return true;
    }

    public enum Kind {
        STARBOOST,
        ROCKET_JUMP;
    }
}

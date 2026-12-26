package com.starksolution.acheron;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Whoever fights near it hits harder and lasts longer. */
public class AcheronCaptain extends AcheronSoldier {
    public static final double VOICE = 12.0;

    public AcheronCaptain(EntityType<? extends AcheronCaptain> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.CAPTAIN;
    }

    @Override
    protected int burst() {
        return 3;
    }

    @Override
    protected boolean flanks() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.tickCount % 20 != 0) {
            return;
        }

        for (AcheronMob mob : this.level().getEntitiesOfClass(AcheronMob.class, this.getBoundingBox().inflate(VOICE), other -> other != this && other.isAlive() && other.distanceTo(this) <= VOICE)) {
            mob.follow();
            if (this.getTarget() != null && this.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.WITCH, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(), 2, 0.15, 0.05, 0.15, 0.0);
            }
        }
    }
}

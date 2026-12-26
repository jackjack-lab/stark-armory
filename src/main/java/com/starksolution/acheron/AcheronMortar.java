package com.starksolution.acheron;

import com.starksolution.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shoots over walls. A ring of smoke shows where it lands, and a roof stops it. */
public class AcheronMortar extends AcheronSoldier {
    public static final double BLAST = 2.8;
    private static final int FLIGHT = 34;
    private static final double ARC = 9.0;
    private final List<Shell> shells = new ArrayList<>();

    private static final class Shell {
        private final Vec3 from;
        private final Vec3 at;
        private int age;

        private Shell(Vec3 from, Vec3 at) {
            this.from = from;
            this.at = at;
        }
    }

    public AcheronMortar(EntityType<? extends AcheronMortar> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.MORTAR;
    }

    @Override
    public int glow() {
        return AcheronSmelter.MOLTEN;
    }

    @Override
    protected int burst() {
        return 1;
    }

    @Override
    protected double range(LivingEntity target) {
        return 28.0;
    }

    @Override
    protected boolean needsSight(LivingEntity target) {
        return this.airborne(target);
    }

    @Override
    protected boolean hides() {
        return false;
    }

    @Override
    protected boolean flanks() {
        return false;
    }

    @Override
    protected void fire(LivingEntity target) {
        if (this.airborne(target)) {
            super.fire(target);
            return;
        }

        this.playSound(ModSounds.MISSILE_LAUNCH.get(), 1.2F, 0.6F);
        Vec3 at = this.lead(target, target.position(), 1.0).multiply(1.0, 0.0, 1.0).add(0.0, target.getY(), 0.0);
        BlockHitResult roof = this.level().clip(new ClipContext(at.add(0.0, ARC, 0.0), at.add(0.0, -3.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        this.shells.add(new Shell(this.position().add(0.0, this.getBbHeight() + 0.4, 0.0), roof.getType() == HitResult.Type.MISS ? at : roof.getLocation()));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel)this.level();
        this.shells.removeIf(shell -> {
            double t = ++shell.age / (double)FLIGHT;
            Vec3 now = shell.from.lerp(shell.at, t).add(0.0, ARC * 4.0 * t * (1.0 - t), 0.0);
            level.sendParticles(ParticleTypes.FLAME, now.x, now.y, now.z, 3, 0.05, 0.05, 0.05, 0.0);
            level.sendParticles(ParticleTypes.SMOKE, now.x, now.y, now.z, 2, 0.05, 0.05, 0.05, 0.0);
            if (shell.age % 5 == 1) {
                AcheronBoss.ring(level, ParticleTypes.SMOKE, shell.at, BLAST);
            }

            if (shell.age < FLIGHT) {
                return false;
            }

            level.sendParticles(ParticleTypes.EXPLOSION, shell.at.x, shell.at.y + 0.3, shell.at.z, 3, 0.6, 0.1, 0.6, 0.0);
            level.playSound(null, shell.at.x, shell.at.y, shell.at.z, ModSounds.MOLTEN_SPLASH.get(), this.getSoundSource(), 1.4F, 0.8F);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(shell.at, shell.at).inflate(BLAST, 2.0, BLAST))) {
                if (this.foe(victim) && victim.position().subtract(shell.at).horizontalDistance() < BLAST + victim.getBbWidth() / 2.0F) {
                    this.strike(victim, this.damageSources().mobAttack(this), 6.0F);
                    victim.setSecondsOnFire(2);
                }
            }

            return true;
        });
    }
}

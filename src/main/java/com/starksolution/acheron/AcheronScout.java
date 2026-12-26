package com.starksolution.acheron;

import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
import com.starksolution.assistant.Assistant;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A flying eye with a weak gun and a light: it sees what it lights. It can also belong to the swarm of Flock. */
public class AcheronScout extends AcheronMob implements AcheronMachine {
    private static final int RAM_TICKS = 60;
    /** The light: how far it goes, and the cosine of half its angle. */
    public static final double LIGHT = 18.0;
    public static final double SPREAD = 0.82;
    private int off;
    private int reload = 30;
    /** Swarm: who leads, which place in the ring, and how long it still rams. */
    private int leader = -1;
    private int place;
    private int ram;

    public AcheronScout(EntityType<? extends AcheronScout> type, Level level) {
        super(type, level);
        this.xpReward = 4;
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.SCOUT;
    }

    @Override
    protected boolean guards() {
        return this.leader < 0;
    }

    @Override
    protected double reach(LivingEntity who) {
        return LIGHT;
    }

    @Override
    protected boolean inView(LivingEntity who) {
        return middle(who).subtract(this.getEyePosition()).normalize().dot(this.getLookAngle()) > SPREAD;
    }

    /** Whether its light is on: not in the swarm, nor after a pulse. */
    public boolean lit() {
        return this.stance() != OPEN;
    }

    @Override
    protected boolean flies() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.seekPlayers();
    }

    /** One of the swarm: gone with its leader, never saved, worth nothing. */
    public static AcheronScout swarm(ServerLevel level, AcheronFlock leader, int place) {
        AcheronScout scout = new AcheronScout(ModEntities.ACHERON_SCOUT.get(), level);
        scout.leader = leader.getId();
        scout.place = place;
        scout.xpReward = 0;
        scout.setPos(leader.position().add(0.0, 1.0, 0.0));
        scout.toughen();
        level.addFreshEntity(scout);
        return scout;
    }

    public boolean follows(AcheronFlock flock) {
        return this.leader == flock.getId();
    }

    public void ram() {
        this.ram = RAM_TICKS;
        this.playSound(ModSounds.ACHERON_ALARM.get(), 0.7F, 1.5F);
    }

    @Override
    public void disrupt(int ticks) {
        this.off = ticks;
    }

    @Override
    public boolean disrupted() {
        return this.off > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.stance(this.off > 0 || this.leader >= 0 ? OPEN : REST);
        if (this.off > 0) {
            this.off--;
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.8, 1.0, 0.8).add(0.0, -0.04, 0.0));
            return;
        }

        LivingEntity target = this.getTarget();
        if (this.leader >= 0) {
            this.swarm(target);
        } else if (target != null) {
            this.circle(target);
        } else {
            double turn = this.tickCount * 0.02 + this.getId();
            Vec3 seen = this.lastSeen();
            Vec3 home = seen == null || seen.distanceTo(this.post().getCenter()) > 30.0 ? this.post().getCenter() : new Vec3(seen.x, Math.max(seen.y + 5.0, this.post().getY()), seen.z);
            this.steer(home.add(Math.cos(turn) * 6.0, Math.sin(turn * 2.0), Math.sin(turn) * 6.0), 0.16, 0.1);
            Vec3 ahead = this.getDeltaMovement().multiply(1.0, 0.0, 1.0);
            this.face(this.getEyePosition().add((ahead.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, this.getYRot()) : ahead.normalize()).scale(6.0)).add(0.0, -4.2, 0.0));
        }
    }

    private void circle(LivingEntity target) {
        double turn = this.tickCount * 0.035 + this.getId() * 1.7;
        this.steer(middle(target).add(Math.cos(turn) * 7.0, 3.5 + Math.sin(turn * 1.7), Math.sin(turn) * 7.0), 0.34, 0.12);
        this.face(middle(target));
        this.shoot(target, 45);
    }

    private void shoot(LivingEntity target, int pause) {
        if (--this.reload <= 0 && this.hasLineOfSight(target)) {
            this.reload = pause + this.random.nextInt(20);
            Vec3 from = this.position().add(0.0, 0.1, 0.0);
            this.bolt(from, this.lead(target, from, BOLT_SPEED), 2.0F, 0.16F, 0.06);
        }
    }

    private void swarm(@Nullable LivingEntity target) {
        if (!(this.level().getEntity(this.leader) instanceof AcheronFlock flock) || !flock.isAlive()) {
            this.kill();
            return;
        }

        target = flock.getTarget();
        if (this.ram > 0 && target != null) {
            this.ram--;
            this.steer(middle(target), 0.62, 0.09);
            this.face(middle(target));
            if (this.getBoundingBox().inflate(0.5).intersects(target.getBoundingBox())) {
                this.strike(target, this.damageSources().mobAttack(this), 5.0F);
                this.kill();
            }

            return;
        }

        double turn = this.tickCount * 0.09 + this.place * 2.1;
        this.steer(flock.position().add(Math.cos(turn) * 3.2, 1.0 + Math.sin(turn * 0.7) * 1.2, Math.sin(turn) * 3.2), 0.9, 0.3);
        if (target != null) {
            this.face(middle(target));
            this.shoot(target, 70);
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return this.leader < 0 && super.shouldDropLoot();
    }

    @Override
    public boolean shouldBeSaved() {
        return this.leader < 0 && super.shouldBeSaved();
    }
}

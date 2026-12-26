package com.starksolution.acheron;

import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModSounds;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Fights in the air and commands a swarm: with enough drones around, they take the blows. */
public class AcheronFlock extends AcheronBoss {
    public static final int GUARDS = 3;
    public static final float GUARDED = 0.3F;
    private static final int AIMING = 18;
    private static final int DASH = 22;
    private static final int TIRED = 45;
    private int volley = 60;
    private int shots;
    private int muster = 20;
    private int nextDive = 160;
    private int nextRam = 120;
    private int called;
    /** Counts down through aim, dash and rest. */
    private int diving;
    private boolean hit;
    private Vec3 dash = Vec3.ZERO;

    public AcheronFlock(EntityType<? extends AcheronFlock> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.FLOCK;
    }

    @Override
    protected Feat feat() {
        return Feat.FLOCK;
    }

    @Override
    protected boolean flies() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.seekPlayers();
    }

    public List<AcheronScout> swarm() {
        return this.level().getEntities(ModEntities.ACHERON_SCOUT.get(), this.getBoundingBox().inflate(40.0), scout -> scout.isAlive() && scout.follows(this));
    }

    public List<AcheronMob> pylons() {
        return this.level().getEntities(ModEntities.ACHERON_JAMMER.get(), this.getBoundingBox().inflate(40.0), pylon -> pylon.isAlive() && pylon.serves(this)).stream().map(pylon -> (AcheronMob)pylon).toList();
    }

    /** Two masts that call the drones back twice as fast and mend them. */
    private void raise(ServerLevel level) {
        this.pylons().forEach(AcheronMob::discard);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = Vec3.atBottomCenterOf(this.post()).add(side * 10.0, 0.0, 0.0);
            double ground = this.floor(at);
            if (at.y - ground < 6.0) {
                AcheronMob pylon = ModEntities.acheron(AcheronKind.JAMMER).create(level);
                pylon.moveTo(at.x, ground, at.z);
                pylon.serve(this);
                level.addFreshEntity(pylon);
                ring(level, ParticleTypes.ELECTRIC_SPARK, pylon.position(), 1.5);
            }
        }
    }

    private void feed(ServerLevel level, List<AcheronMob> pylons, List<AcheronScout> swarm) {
        this.muster -= pylons.size();
        if (this.tickCount % 20 == 0 && !pylons.isEmpty()) {
            for (AcheronScout scout : swarm) {
                scout.heal(2.0F);
                line(level, ParticleTypes.ELECTRIC_SPARK, pylons.get(scout.getId() % pylons.size()).position().add(0.0, 2.4, 0.0), scout.position(), 1.2);
            }
        }
    }

    /** Falls out of the clouds and opens its wings just above the ground. */
    @Override
    protected void arrive(ServerLevel level, int left) {
        if (left == ENTRANCE - 1) {
            this.teleportTo(this.getX(), this.getY() + 18.0, this.getZ());
        }

        this.steer(Vec3.atBottomCenterOf(this.post()).add(0.0, 4.0, 0.0), 0.7, 0.3);
        this.stance(left > 12 ? RAISE : OPEN);
        level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.5, this.getZ(), 3, 0.3, 0.3, 0.3, 0.01);
    }

    /** Without power there is only the fall. */
    @Override
    protected void fall(ServerLevel level, int age) {
        super.fall(level, age);
        this.setDeltaMovement(0.0, Math.max(-0.8, -0.03 * age), 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.5), this.getZ(), 6, 0.6, 0.6, 0.6, 0.2);
    }

    private int most() {
        return 1 + 2 * this.phase();
    }

    @Override
    protected void entered(ServerLevel level, int phase) {
        this.diving = 0;
        this.muster = 10;
        this.raise(level);
    }

    @Override
    protected void fight(ServerLevel level, LivingEntity target) {
        List<AcheronScout> swarm = this.swarm();
        this.feed(level, this.pylons(), swarm);
        if (--this.muster <= 0) {
            this.muster = 25;
            if (swarm.size() < this.most()) {
                AcheronScout.swarm(level, this, this.called++);
                this.muster = swarm.size() + 1 < this.most() ? 25 : 260;
            }
        }

        if (this.phase() == 3 && --this.nextRam <= 0 && !swarm.isEmpty()) {
            this.nextRam = 110;
            swarm.get(this.random.nextInt(swarm.size())).ram();
        }

        if (this.diving > 0) {
            this.dive(level, target);
            return;
        }

        if (this.phase() > 1 && --this.nextDive <= 0 && this.hasLineOfSight(target)) {
            this.diving = AIMING + DASH + TIRED;
            this.hit = false;
            this.stance(RAISE);
            this.playSound(ModSounds.ACHERON_ALARM.get(), 1.8F, 1.2F);
            return;
        }

        double turn = this.tickCount * (0.02 + 0.006 * this.phase());
        double height = Math.max(target.getY() + 5.0, this.post().getY() + 5.0);
        this.steer(new Vec3(target.getX() + Math.cos(turn) * 10.0, height + Math.sin(turn * 2.3) * 2.0, target.getZ() + Math.sin(turn) * 10.0), 0.42 + 0.06 * this.phase(), 0.1);
        this.face(middle(target));
        this.stance(AIM);
        if (--this.volley <= 0 && this.hasLineOfSight(target)) {
            this.bolt(this.muzzle(), middle(target).add(target.getDeltaMovement().scale(this.distanceTo(target) * 0.5)), 4.0F, 0.26F, 0.04);
            this.volley = ++this.shots % (2 + this.phase()) == 0 ? 60 : 6;
        }
    }

    /** A row of bombs from under its wings, through whoever it wants and beyond. */
    @Override
    public void heavy(ServerLevel level, LivingEntity target) {
        Vec3 way = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
        way = way.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : way.normalize();
        for (int i = -2; i <= 2 + this.phase(); i++) {
            this.drop(target.position().add(way.scale(i * 3.5)), 26 + 4 * (i + 2), 14.0, 2.5, 7.0F, ParticleTypes.LARGE_SMOKE);
        }
    }

    @Override
    protected boolean busy() {
        return this.diving > 0;
    }

    /** Stops, shows the line it will take, goes through it; afterwards it needs its breath. */
    private void dive(ServerLevel level, LivingEntity target) {
        this.diving--;
        if (this.diving > DASH + TIRED) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.7));
            this.face(middle(target));
            this.dash = middle(target).subtract(this.position()).normalize();
            line(level, ParticleTypes.WITCH, this.position().add(0.0, 1.0, 0.0), this.position().add(0.0, 1.0, 0.0).add(this.dash.scale(18.0)), 0.9);
        } else if (this.diving > TIRED) {
            this.stance(OPEN);
            this.setDeltaMovement(this.dash.scale(1.25));
            level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY(0.5), this.getZ(), 3, 0.3, 0.3, 0.3, 0.02);
            if (!this.hit) {
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.9))) {
                    if (this.foe(victim)) {
                        this.hit = true;
                        this.strike(victim, this.damageSources().mobAttack(this), 9.0F);
                        fling(victim, this.dash.x, 0.4, this.dash.z);
                    }
                }
            }

            if (this.horizontalCollision || this.verticalCollision) {
                this.diving = TIRED;
            }
        } else {
            this.stance(REST);
            this.steer(new Vec3(this.getX(), Math.max(this.floor(this.position()) + 1.5, this.post().getY() + 1.5), this.getZ()), 0.2, 0.2);
            if (this.diving == 0) {
                this.nextDive = 170 - 30 * this.phase();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && this.diving <= 0 && this.swarm().size() >= GUARDS) {
            amount *= GUARDED;
            if (this.level() instanceof ServerLevel level) {
                this.swarm().forEach(scout -> line(level, ParticleTypes.ELECTRIC_SPARK, scout.position(), this.position().add(0.0, 1.0, 0.0), 0.5));
            }
        }

        return super.hurt(source, amount);
    }

    @Override
    protected net.minecraft.network.chat.Component title() {
        return this.swarm().size() >= GUARDS && this.diving <= 0
            ? net.minecraft.network.chat.Component.translatable("boss.starkarmory.guarded", this.getDisplayName())
            : this.getDisplayName();
    }
}

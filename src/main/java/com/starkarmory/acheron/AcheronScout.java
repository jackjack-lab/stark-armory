package com.starkarmory.acheron;

import com.starkarmory.registry.ModEntities;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.story.Chapter;
import com.starkarmory.story.Story;
import com.starkarmory.vesper.Vesper;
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

/** A flying eye with a weak gun. It can also belong to the swarm of Flock, or run away with stolen papers. */
public class AcheronScout extends AcheronMob implements AcheronMachine {
    private static final EntityDataAccessor<Boolean> CARGO = SynchedEntityData.defineId(AcheronScout.class, EntityDataSerializers.BOOLEAN);
    private static final int THIEF_TICKS = 3600;
    private static final int RAM_TICKS = 60;
    private int off;
    private int reload = 30;
    /** Swarm: who leads, which place in the ring, and how long it still rams. */
    private int leader = -1;
    private int place;
    private int ram;
    @Nullable
    private UUID robbed;

    public AcheronScout(EntityType<? extends AcheronScout> type, Level level) {
        super(type, level);
        this.xpReward = 4;
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.SCOUT;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CARGO, false);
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

    /** The drone with the sketches of this player's first reactor. */
    public static AcheronScout thief(ServerPlayer robbed, Vec3 at) {
        AcheronScout scout = new AcheronScout(ModEntities.ACHERON_SCOUT.get(), robbed.level());
        scout.robbed = robbed.getUUID();
        scout.entityData.set(CARGO, true);
        scout.setPos(at);
        scout.toughen();
        scout.setGlowingTag(true);
        robbed.level().addFreshEntity(scout);
        return scout;
    }

    public boolean cargo() {
        return this.entityData.get(CARGO);
    }

    public boolean robbed(ServerPlayer player) {
        return player.getUUID().equals(this.robbed);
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
        if (this.off > 0) {
            this.off--;
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.8, 1.0, 0.8).add(0.0, -0.04, 0.0));
            return;
        }

        LivingEntity target = this.getTarget();
        if (this.robbed != null) {
            this.flee();
        } else if (this.leader >= 0) {
            this.swarm(target);
        } else if (target != null) {
            this.circle(target);
        } else {
            double turn = this.tickCount * 0.02 + this.getId();
            Vec3 home = this.post().getCenter();
            this.steer(home.add(Math.cos(turn) * 6.0, Math.sin(turn * 2.0), Math.sin(turn) * 6.0), 0.16, 0.1);
            this.face(this.position().add(this.getDeltaMovement().multiply(20.0, 0.0, 20.0)));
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
            this.bolt(this.position().add(0.0, 0.1, 0.0), middle(target), 2.0F, 0.16F, 0.06);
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

    /** Runs from the player it robbed and keeps out of reach of a sword; it gives up its load only when it falls. */
    private void flee() {
        ServerPlayer owner = Vesper.online(this.getServer(), this.robbed);
        if (owner == null || owner.level() != this.level() || this.tickCount > THIEF_TICKS || this.distanceToSqr(owner) > 110.0 * 110.0) {
            if (owner != null) {
                Vesper.say(owner, net.minecraft.network.chat.Component.translatable("story.starkarmory.thief.gone"), true);
            }

            this.discard();
            return;
        }

        Vec3 away = this.position().subtract(owner.position()).multiply(1.0, 0.0, 1.0);
        away = away.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
        double veer = Math.sin(this.tickCount * 0.05) * 0.9;
        Vec3 way = away.yRot((float)veer);
        Vec3 next = this.position().add(way.scale(8.0));
        double height = Math.max(this.floor(next.add(0.0, 6.0, 0.0)), this.floor(this.position())) + 5.0;
        // Fast when chased closely, slower when it has a lead: it can be caught on foot with a bow.
        double speed = this.distanceTo(owner) < 14.0 ? 0.4 : 0.2;
        this.steer(new Vec3(next.x, height, next.z), speed, 0.12);
        this.face(next);
        if (this.tickCount % 4 == 0 && this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY(), this.getZ(), 2, 0.15, 0.1, 0.15, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.robbed != null && this.level() instanceof ServerLevel level && !this.level().isClientSide) {
            Story.record(level, this.position(), Chapter.THEFT, this.robbed);
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return this.leader < 0 && super.shouldDropLoot();
    }

    @Override
    public boolean shouldBeSaved() {
        return this.leader < 0 && this.robbed == null && super.shouldBeSaved();
    }
}

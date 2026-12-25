package com.starkarmory.acheron;

import com.starkarmory.block.entity.AcheronConsoleBlockEntity;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A captain of the Consortium: three phases, an arena it never leaves, and a console that can wake it again. */
public abstract class AcheronBoss extends AcheronMob {
    public static final int PHASES = 3;
    public static final double ARENA = 30.0;
    private static final int LONELY_TICKS = 300;
    private static final int TURN_TICKS = 40;
    public static final int ENTRANCE = 60;
    public static final int DYING = 60;
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(AcheronBoss.class, EntityDataSerializers.BYTE);
    protected final ServerBossEvent bar = new ServerBossEvent(this.getDisplayName(), BossBarColor.PURPLE, BossBarOverlay.PROGRESS);
    @Nullable
    private BlockPos console;
    private int lonely;
    /** Above zero while it passes to the next phase: it neither acts nor suffers. */
    private int turning;
    private int arriving;

    protected AcheronBoss(EntityType<? extends AcheronBoss> type, Level level) {
        super(type, level);
        this.xpReward = 120;
    }

    protected abstract Feat feat();

    @Override
    protected boolean guards() {
        return false;
    }

    /** One tick of the fight, with somebody to fight. */
    protected abstract void fight(ServerLevel level, LivingEntity target);

    protected void entered(ServerLevel level, int phase) {
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, (byte)1);
    }

    /** Before the fight: it comes in, and nobody can touch the other. */
    public boolean arriving() {
        return this.arriving > 0;
    }

    /** One tick of its entrance; left goes down to zero. */
    protected void arrive(ServerLevel level, int left) {
    }

    /** One tick of its end. */
    protected void fall(ServerLevel level, int age) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(0.5), this.getZ(), 3, 0.4, 0.6, 0.4, 0.02);
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            this.fall(level, this.deathTime);
            if (this.deathTime >= DYING) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(0.4), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, this.getSoundSource(), 2.0F, 0.7F);
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    public int phase() {
        return this.entityData.get(PHASE);
    }

    /** Called by its console. */
    public void wake(BlockPos arena, @Nullable BlockPos console, int challengers) {
        this.guard(arena);
        this.console = console;
        this.scaleHealth(CommonConfig.ACHERON_BOSS_HEALTH.get() * (1.0 + 0.6 * (Math.max(1, challengers) - 1)));
        this.arriving = ENTRANCE;
    }

    protected List<ServerPlayer> challengers() {
        Vec3 center = this.post().getCenter();
        return this.level() instanceof ServerLevel level
            ? level.getPlayers(player -> player.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.position().distanceTo(center) < ARENA)
            : List.of();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel)this.level();
        this.bar.setProgress(this.getHealth() / this.getMaxHealth());
        this.bar.setName(this.title());
        if (this.challengers().isEmpty() && this.getTarget() == null) {
            // Nobody left: it goes back to sleep and its console is ready again.
            if (++this.lonely > LONELY_TICKS) {
                this.release(false);
                this.discard();
            }
        } else {
            this.lonely = 0;
        }

        if (this.arriving > 0) {
            this.getNavigation().stop();
            this.stance(--this.arriving > 0 ? RAISE : REST);
            this.arrive(level, this.arriving);
            return;
        }

        if (this.position().distanceToSqr(this.post().getCenter()) > ARENA * ARENA) {
            this.setTarget(null);
            this.teleportTo(this.post().getX() + 0.5, this.post().getY(), this.post().getZ() + 0.5);
        }

        int phase = Math.min(PHASES, 1 + (int)((1.0F - this.getHealth() / this.getMaxHealth()) * PHASES));
        if (phase > this.phase()) {
            this.entityData.set(PHASE, (byte)(this.phase() + 1));
            this.turning = TURN_TICKS;
            this.stance(RAISE);
            this.playSound(ModSounds.BOSS_PHASE.get(), 2.0F, 1.0F);
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(0.5), this.getZ(), 6, 1.0, 1.0, 1.0, 0.0);
            this.entered(level, this.phase());
        }

        if (this.turning > 0) {
            this.turning--;
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.5, 0.9, 0.5));
            this.getNavigation().stop();
            if (this.turning == 0) {
                this.stance(REST);
            }

            return;
        }

        if (this.getTarget() != null && this.getTarget().isAlive()) {
            this.fight(level, this.getTarget());
        }
    }

    protected Component title() {
        return this.getDisplayName();
    }

    public boolean turning() {
        return this.turning > 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !((this.turning > 0 || this.arriving > 0) && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            this.release(true);
            this.bar.setVisible(false);
            Feat.record(level, this.position(), this.feat(), source.getEntity() instanceof ServerPlayer killer ? killer.getUUID() : null);
        }
    }

    private void release(boolean beaten) {
        if (this.console != null && this.level().isLoaded(this.console) && this.level().getBlockEntity(this.console) instanceof AcheronConsoleBlockEntity block) {
            block.asleep(beaten);
        }
    }

    protected static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step) {
        Vec3 way = to.subtract(from);
        int count = (int)Math.min(80, way.length() / step);
        for (int i = 0; i <= count; i++) {
            Vec3 at = from.add(way.scale((double)i / Math.max(1, count)));
            level.sendParticles(particle, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    protected static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius) {
        int count = (int)(radius * 7.0);
        for (int i = 0; i < count; i++) {
            double turn = Math.PI * 2.0 * i / count;
            level.sendParticles(particle, center.x + Math.cos(turn) * radius, center.y + 0.15, center.z + Math.sin(turn) * radius, 1, 0.0, 0.02, 0.0, 0.0);
        }
    }

    /** Hits everybody near the ground around a point. */
    protected void quake(Vec3 center, double radius, double height, float damage) {
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(center, center).inflate(radius, height, radius))) {
            if (this.foe(victim) && victim.position().subtract(center).horizontalDistance() < radius + victim.getBbWidth() / 2.0F) {
                this.strike(victim, this.damageSources().mobAttack(this), damage);
                Vec3 away = victim.position().subtract(center).multiply(1.0, 0.0, 1.0).normalize().scale(0.6);
                fling(victim, away.x, 0.35, away.z);
            }
        }
    }

    /** A shove that does not add up when several blows land together. */
    protected static void fling(LivingEntity victim, double x, double up, double z) {
        victim.setDeltaMovement(x, Math.max(victim.getDeltaMovement().y, up), z);
        victim.hurtMarked = true;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().isBeneficial();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bar.removePlayer(player);
    }

    @Override
    public float getVoicePitch() {
        return 0.6F + 0.1F * this.random.nextFloat();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Phase", this.entityData.get(PHASE));
        if (this.console != null) {
            tag.put("Console", NbtUtils.writeBlockPos(this.console));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(PHASE, (byte)Math.max(1, tag.getByte("Phase")));
        this.console = tag.contains("Console") ? NbtUtils.readBlockPos(tag.getCompound("Console")) : null;
        // The bar was named before the entity knew its own name.
        this.bar.setName(this.getDisplayName());
    }
}

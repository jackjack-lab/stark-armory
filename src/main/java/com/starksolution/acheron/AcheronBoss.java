package com.starksolution.acheron;

import com.starksolution.block.entity.AcheronConsoleBlockEntity;
import com.starksolution.config.CommonConfig;
import com.starksolution.registry.ModSounds;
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
    /** Hardest block that breaks: stone is 1.5, deepslate 3. */
    private static final float WEAK = 3.0F;
    private final List<Blow> blows = new java.util.ArrayList<>();
    private final List<Later> later = new java.util.ArrayList<>();
    private boolean breaks = true;
    private int nextHeavy = 100;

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

    /** Something heavy on its way down. */
    private static final class Blow {
        private final Vec3 at;
        private final int delay;
        private final double from;
        private final double radius;
        private final float damage;
        private final ParticleOptions trail;
        private final java.util.Set<Integer> hit = new java.util.HashSet<>();
        private int age;

        private Blow(Vec3 at, int delay, double from, double radius, float damage, ParticleOptions trail) {
            this.at = at;
            this.delay = delay;
            this.from = from;
            this.radius = radius;
            this.damage = damage;
            this.trail = trail;
        }
    }

    /** The biggest blow it has, from the second phase on: announced on the ground, it breaks what is weak. */
    public abstract void heavy(ServerLevel level, LivingEntity target);

    /** Something else is going on that must not be interrupted. */
    protected boolean busy() {
        return false;
    }

    public void breaksBlocks(boolean breaks) {
        this.breaks = breaks;
    }

    /** Falls on a place after a while; a ring on the ground says where. Without a height it comes from the boss itself. */
    protected void drop(Vec3 at, int delay, double height, double radius, float damage, ParticleOptions trail) {
        this.blows.add(new Blow(new Vec3(at.x, this.floor(at), at.z), delay, height == 0.0 ? 0.0 : Math.max(height, at.y - this.floor(at) + 8.0), radius, damage, trail));
    }

    /** One after the other on whoever it wants, wherever they are by then. */
    protected void barrage(LivingEntity target, int count, int every, Runnable each) {
        for (int i = 0; i < count; i++) {
            this.later.add(new Later(this.tickCount + i * every, target, each));
        }
    }

    private record Later(int at, LivingEntity target, Runnable action) {
    }

    protected void landed(ServerLevel level, Vec3 at) {
    }

    private void blows(ServerLevel level) {
        for (java.util.Iterator<Later> each = this.later.iterator(); each.hasNext();) {
            Later next = each.next();
            if (this.tickCount >= next.at) {
                each.remove();
                if (next.target.isAlive()) {
                    next.action.run();
                }
            }
        }

        for (Blow blow : List.copyOf(this.blows)) {
            blow.age++;
            if (blow.age % 3 == 0) {
                ring(level, ParticleTypes.WITCH, blow.at, blow.radius);
                ring(level, ParticleTypes.WITCH, blow.at, blow.radius * blow.age / blow.delay);
            }

            if (blow.from > 0.0) {
                // Whoever flies through its way is hit as well.
                Vec3 now = blow.at.add(0.0, blow.from * (1.0 - (double)blow.age / blow.delay), 0.0);
                level.sendParticles(blow.trail, now.x, now.y + 0.8, now.z, 12, 0.5, 0.5, 0.5, 0.01);
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(now, now).inflate(1.3))) {
                    if (this.foe(victim) && blow.age < blow.delay && blow.hit.add(victim.getId())) {
                        this.strike(victim, this.damageSources().mobAttack(this), blow.damage);
                    }
                }
            }

            if (blow.age >= blow.delay) {
                this.blows.remove(blow);
                this.playSound(ModSounds.HEAVY_PUNCH.get(), 2.0F, 0.5F);
                level.sendParticles(ParticleTypes.EXPLOSION, blow.at.x, blow.at.y + 0.3, blow.at.z, 6, blow.radius * 0.4, 0.2, blow.radius * 0.4, 0.0);
                ring(level, blow.trail, blow.at, blow.radius);
                this.quake(blow.at, blow.radius, 2.0, blow.damage);
                this.crumble(level, blow.at, blow.radius);
                this.landed(level, blow.at);
            }
        }
    }

    /** Weak blocks around a blow and the first layer of the floor; never machines, chests or what holds the floor up. */
    protected void crumble(ServerLevel level, Vec3 at, double radius) {
        if (!this.breaks || !CommonConfig.ACHERON_BOSSES_BREAK.get() || !net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level, this)) {
            return;
        }

        int ground = BlockPos.containing(at.x, at.y - 0.5, at.z).getY();
        BlockPos center = BlockPos.containing(at.x, ground, at.z);
        int far = (int)Math.ceil(radius);
        int broken = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-far, 0, -far), center.offset(far, 3, far))) {
            double away = Math.hypot(pos.getX() + 0.5 - at.x, pos.getZ() + 0.5 - at.z);
            boolean floor = pos.getY() == ground;
            if (away > (floor ? radius * 0.6 : radius) || floor && (ground < this.post().getY() - 1 || !level.getBlockState(pos.below()).blocksMotion())) {
                continue;
            }

            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (state.isAir()
                || state.liquid()
                || state.hasBlockEntity()
                || hardness < 0.0F
                || hardness > WEAK
                || state.is(net.minecraft.tags.BlockTags.NEEDS_DIAMOND_TOOL)
                || !net.minecraftforge.event.ForgeEventFactory.onEntityDestroyBlock(this, pos, state)) {
                continue;
            }

            if (broken++ % 4 == 0) {
                level.destroyBlock(pos, false, this);
            } else {
                level.setBlockAndUpdate(pos, state.getFluidState().createLegacyBlock());
            }
        }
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

        this.blows(level);
        if (this.getTarget() != null && this.getTarget().isAlive()) {
            if (this.phase() > 1 && !this.servant() && --this.nextHeavy <= 0 && !this.busy()) {
                this.nextHeavy = 280 - 40 * this.phase();
                this.playSound(ModSounds.ACHERON_ALARM.get(), 2.0F, 0.4F);
                this.heavy(level, this.getTarget());
            }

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

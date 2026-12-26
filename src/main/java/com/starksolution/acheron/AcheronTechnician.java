package com.starksolution.acheron;

import com.starksolution.block.entity.AcheronConsoleBlockEntity;
import com.starksolution.config.CommonConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Has no weapon and wants none: gives the alarm, mends whoever is damaged, starts what a pulse has stopped and puts fallen turrets up again. */
public class AcheronTechnician extends AcheronMob {
    private static final double SEARCH = 14.0;
    private static final double REACH = 3.2;
    private static final float MEND = 1.5F;
    /** It can not make a turret out of nothing for ever. */
    private static final int SPARES = 2;
    private static final int WORK = 160;
    private final List<BlockPos> fallen = new ArrayList<>();
    private int spares = SPARES;

    public AcheronTechnician(EntityType<? extends AcheronTechnician> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.TECHNICIAN;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Warn());
        this.goalSelector.addGoal(2, new Mend());
        this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 7.0F, 1.0, 1.25));
        this.goalSelector.addGoal(4, new Rebuild());
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.9));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
    }

    @Override
    protected boolean fights() {
        return false;
    }

    /** A turret is down: the nearest technician who still has spare parts will see to it. */
    static void fallen(ServerLevel level, AcheronTurret turret) {
        if (CommonConfig.ACHERON_REBUILD.get()) {
            level.getEntitiesOfClass(AcheronTechnician.class, turret.getBoundingBox().inflate(24.0), mob -> mob.isAlive() && mob.spares > mob.fallen.size())
                .stream()
                .min(Comparator.comparingDouble(turret::distanceToSqr))
                .ifPresent(mob -> mob.fallen.add(turret.post()));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Spares", this.spares);
        tag.putLongArray("Fallen", this.fallen.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.spares = tag.contains("Spares") ? tag.getInt("Spares") : SPARES;
        this.fallen.clear();
        Arrays.stream(tag.getLongArray("Fallen")).mapToObj(BlockPos::of).forEach(this.fallen::add);
    }

    /** The console it can call from, when there is one nearby. */
    @Nullable
    private BlockPos console() {
        ChunkPos here = this.chunkPosition();
        BlockPos best = null;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                LevelChunk chunk = this.level().getChunkSource().getChunkNow(here.x + x, here.z + z);
                if (chunk != null) {
                    for (BlockEntity block : chunk.getBlockEntities().values()) {
                        if (block instanceof AcheronConsoleBlockEntity && (best == null || block.getBlockPos().distSqr(this.blockPosition()) < best.distSqr(this.blockPosition()))) {
                            best = block.getBlockPos();
                        }
                    }
                }
            }
        }

        return best != null && best.distSqr(this.blockPosition()) < SEARCH * SEARCH * 4.0 ? best : null;
    }

    /** Has seen a player and nobody knows yet: to the console, or shouting from where it stands. */
    private final class Warn extends Goal {
        private static final int CALL = 40;
        private static final int PATIENCE = 200;
        @Nullable
        private Player seen;
        @Nullable
        private BlockPos console;
        private int calling;
        private int left;

        private Warn() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            AcheronTechnician me = AcheronTechnician.this;
            if (me.alerted() || me.random.nextInt(reducedTickDelay(10)) != 0) {
                return false;
            }

            this.seen = me.level().getNearestPlayer(TargetingConditions.forCombat().range(48.0).selector(me::notices), me);
            return this.seen != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !AcheronTechnician.this.alerted() && this.seen != null && this.seen.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.console = AcheronTechnician.this.console();
            this.calling = 0;
            this.left = PATIENCE;
        }

        @Override
        public void tick() {
            AcheronTechnician me = AcheronTechnician.this;
            if (this.console != null && this.left-- > 0 && me.position().distanceToSqr(this.console.getCenter()) > 9.0) {
                if (this.left % 10 == 0) {
                    me.getNavigation().moveTo(this.console.getX() + 0.5, this.console.getY(), this.console.getZ() + 1.5, 1.3);
                }

                return;
            }

            me.getNavigation().stop();
            me.stance(RAISE);
            if (++this.calling >= CALL) {
                me.alarm(this.seen);
            }
        }

        @Override
        public void stop() {
            this.seen = null;
            AcheronTechnician.this.stance(REST);
        }
    }

    /** Eight seconds of work next to what is left of a turret; whoever stops it wins them back. */
    private final class Rebuild extends Goal {
        private int work;
        private int left;

        private Rebuild() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !AcheronTechnician.this.fallen.isEmpty();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.work = 0;
            this.left = 600;
        }

        @Override
        public void tick() {
            AcheronTechnician me = AcheronTechnician.this;
            if (me.fallen.isEmpty()) {
                return;
            }

            BlockPos at = me.fallen.get(0);
            Vec3 way = at.getCenter().subtract(me.position());
            if (way.horizontalDistance() > REACH + 1.0 || Math.abs(way.y) > 10.0) {
                me.stance(REST);
                if (this.left % 10 == 0) {
                    me.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 1.1);
                }

                if (--this.left <= 0) {
                    me.fallen.remove(0);
                }

                return;
            }

            me.getNavigation().stop();
            me.getLookControl().setLookAt(at.getCenter());
            me.stance(AIM);
            if (++this.work % 10 == 0 && me.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.1);
                me.playSound(SoundEvents.CHAIN_PLACE, 0.6F, 1.2F);
                if (this.work >= WORK) {
                    this.work = 0;
                    me.spares--;
                    me.fallen.remove(0);
                    AcheronTurret.rebuild(level, at);
                }
            }
        }

        @Override
        public void stop() {
            AcheronTechnician.this.stance(REST);
        }
    }

    private boolean needsMe(AcheronMob mob) {
        return mob != this && mob.isAlive() && (mob.getHealth() < mob.getMaxHealth() || mob instanceof AcheronMachine machine && machine.disrupted());
    }

    @Nullable
    private AcheronMob patient() {
        return this.level()
            .getEntitiesOfClass(AcheronMob.class, this.getBoundingBox().inflate(SEARCH), this::needsMe)
            .stream()
            .min(Comparator.comparingDouble(mob -> mob.getHealth() / mob.getMaxHealth()))
            .orElse(null);
    }

    private final class Mend extends Goal {
        @Nullable
        private AcheronMob patient;

        private Mend() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            this.patient = AcheronTechnician.this.random.nextInt(reducedTickDelay(10)) == 0 ? AcheronTechnician.this.patient() : null;
            return this.patient != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.patient != null && AcheronTechnician.this.needsMe(this.patient) && AcheronTechnician.this.distanceToSqr(this.patient) < SEARCH * SEARCH * 2.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            AcheronTechnician me = AcheronTechnician.this;
            me.getLookControl().setLookAt(this.patient);
            double reach = REACH + this.patient.getBbWidth() / 2.0F;
            if (me.position().distanceTo(this.patient.position().with(net.minecraft.core.Direction.Axis.Y, me.getY())) > reach || Math.abs(this.patient.getY() - me.getY()) > 5.0) {
                me.stance(REST);
                if (me.tickCount % 10 == 0) {
                    me.getNavigation().moveTo(this.patient, 1.15);
                }

                return;
            }

            me.getNavigation().stop();
            me.stance(AIM);
            if (me.tickCount % 10 == 0) {
                this.patient.heal(MEND);
                if (this.patient instanceof AcheronMachine machine) {
                    machine.disrupt(0);
                }

                if (me.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.patient.getX(), this.patient.getY(0.6), this.patient.getZ(), 6, 0.25, 0.3, 0.25, 0.1);
                }

                me.playSound(SoundEvents.CHAIN_PLACE, 0.5F, 1.6F);
            }
        }

        @Override
        public void stop() {
            this.patient = null;
            AcheronTechnician.this.stance(REST);
        }
    }
}

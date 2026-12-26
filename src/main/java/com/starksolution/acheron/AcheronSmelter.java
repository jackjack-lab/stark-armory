package com.starksolution.acheron;

import com.starksolution.registry.ModSounds;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Throws molten metal and heats the hall until it burns; the valves on the pillars cool it down. */
public class AcheronSmelter extends AcheronBoss {
    public static final int MOLTEN = 0xFF8A20;
    /** From here on the air itself burns; at the end it burns more. */
    public static final float HOT = 60.0F;
    public static final float VALVE = 35.0F;
    private static final int FLIGHT = 22;
    private static final int WINDUP = 18;
    private static final int JET_TICKS = 90;
    private static final double JET = 11.0;
    private static final int TIPPING = 50;
    private static final int FLOOD = 120;
    private static final double AISLE = 1.8;
    private static final double HALL = 16.0;
    private final List<Pool> pools = new ArrayList<>();
    private final ServerBossEvent heatBar = new ServerBossEvent(Component.translatable("boss.starkarmory.heat"), BossBarColor.RED, BossBarOverlay.NOTCHED_10);
    private float heat;
    private int ladle = 50;
    private int slam = 90;
    private int windup;
    private int jets;
    private int nextJets = 100;
    private float jetAngle;
    /** Counts down: the warning, then the metal. */
    private int flood;
    private int quarter;
    private int nextFlood = 40;

    /** Metal on its way, then on the floor. */
    private static final class Pool {
        private final Vec3 from;
        private final Vec3 at;
        private int age;

        private Pool(Vec3 from, Vec3 at) {
            this.from = from;
            this.at = at;
        }
    }

    public AcheronSmelter(EntityType<? extends AcheronSmelter> type, Level level) {
        super(type, level);
        this.heatBar.setVisible(false);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.SMELTER;
    }

    @Override
    protected Feat feat() {
        return Feat.SMELTER;
    }

    @Override
    public int glow() {
        return MOLTEN;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new Approach());
        this.seekPlayers();
    }

    /** Whether a spilled vat burns there. The two aisles between the quarters stay dry. */
    public boolean flooded(Vec3 at) {
        return this.flood > 0 && this.flood <= FLOOD && this.spilled(at);
    }

    private boolean spilled(Vec3 at) {
        Vec3 way = at.subtract(Vec3.atBottomCenterOf(this.post()));
        return way.x * this.side(1) > AISLE && way.z * this.side(2) > AISLE && Math.max(Math.abs(way.x), Math.abs(way.z)) < HALL && way.y > -1.5 && way.y < 1.2;
    }

    private int side(int axis) {
        return (this.quarter & axis) == 0 ? 1 : -1;
    }

    /** One of the four vats tips over: first smoke where it will run, then metal. */
    private void spill(ServerLevel level) {
        if (this.flood == 0) {
            if (this.phase() > 1 && !this.turning() && this.getTarget() != null && --this.nextFlood <= 0) {
                Vec3 way = this.getTarget().position().subtract(Vec3.atBottomCenterOf(this.post()));
                this.quarter = (way.x < 0.0 ? 1 : 0) | (way.z < 0.0 ? 2 : 0);
                this.flood = FLOOD + TIPPING;
                this.playSound(ModSounds.ACHERON_ALARM.get(), 2.0F, 0.5F);
            }

            return;
        }

        this.flood--;
        Vec3 center = Vec3.atBottomCenterOf(this.post());
        boolean hot = this.flood <= FLOOD;
        for (int i = 0; i < 16; i++) {
            double x = center.x + this.side(1) * (AISLE + this.random.nextDouble() * (HALL - AISLE));
            double z = center.z + this.side(2) * (AISLE + this.random.nextDouble() * (HALL - AISLE));
            level.sendParticles(hot ? i % 4 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, x, center.y + 0.1, z, 1, 0.3, 0.02, 0.3, 0.002);
        }

        if (this.flood >= FLOOD) {
            Vec3 vat = center.add(this.side(1) * 11.0, 0.0, this.side(2) * 11.0);
            line(level, ParticleTypes.DRIPPING_LAVA, vat.add(0.0, 5.0, 0.0), vat, 0.4);
        }

        if (this.flood == FLOOD) {
            level.playSound(null, center.x + this.side(1) * 8.0, center.y, center.z + this.side(2) * 8.0, ModSounds.MOLTEN_SPLASH.get(), this.getSoundSource(), 2.0F, 0.6F);
        }

        if (hot && this.flood % 10 == 0) {
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(this.post()).inflate(HALL, 2.0, HALL))) {
                if (this.foe(victim) && this.flooded(victim.position())) {
                    this.strike(victim, this.damageSources().hotFloor(), 3.0F);
                    victim.setSecondsOnFire(2);
                }
            }
        }

        if (this.flood == 0) {
            this.nextFlood = 260 - 50 * this.phase();
        }
    }

    /** Up out of a pool of its own metal. */
    @Override
    protected void arrive(ServerLevel level, int left) {
        ring(level, ParticleTypes.FLAME, this.position(), 1.0 + 3.0 * left / ENTRANCE);
        level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 0.2, this.getZ(), 3, 0.8, 0.1, 0.8, 0.0);
        if (left == 0) {
            this.playSound(ModSounds.MOLTEN_SPLASH.get(), 2.0F, 0.5F);
            ring(level, ParticleTypes.LAVA, this.position(), 4.0);
        }
    }

    @Override
    protected void fall(ServerLevel level, int age) {
        super.fall(level, age);
        this.heatBar.setVisible(false);
        ring(level, ParticleTypes.FLAME, this.position(), 0.5 + 2.5 * age / DYING);
        level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 0.3, this.getZ(), 3, 0.7, 0.2, 0.7, 0.0);
    }

    public float heat() {
        return this.heat;
    }

    /** Lumps of slag as big as a cart, and they stay hot. */
    @Override
    public void heavy(ServerLevel level, LivingEntity target) {
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        this.barrage(target, this.phase(), 14, () -> this.drop(target.position(), 28, 16.0, 3.2, 10.0F, ParticleTypes.FLAME));
    }

    @Override
    protected void landed(ServerLevel level, Vec3 at) {
        Pool pool = new Pool(at, at);
        pool.age = FLIGHT;
        this.pools.add(pool);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.3, at.z, 20, 1.2, 0.2, 1.2, 0.0);
    }

    @Override
    protected boolean busy() {
        return this.jets > 0 || this.windup > 0;
    }

    /** Somebody opened a valve. */
    public void cool() {
        this.heat = Math.max(0.0F, this.heat - VALVE);
    }

    @Override
    protected void entered(ServerLevel level, int phase) {
        this.heatBar.setVisible(true);
        this.windup = 0;
    }

    @Override
    protected void fight(ServerLevel level, LivingEntity target) {
        this.getLookControl().setLookAt(target, 10.0F, 30.0F);
        if (this.jets > 0) {
            this.jets(level);
        } else if (this.windup > 0) {
            this.slam(level);
        } else if (--this.slam <= 0 && this.distanceTo(target) < 6.5) {
            this.windup = WINDUP;
            this.stance(RAISE);
            this.playSound(ModSounds.ACHERON_ALARM.get(), 1.2F, 0.7F);
        } else if (--this.ladle <= 0 && this.hasLineOfSight(target)) {
            this.pour(level, target);
        } else if (this.phase() == 3 && --this.nextJets <= 0) {
            this.jets = JET_TICKS;
            this.jetAngle = this.yBodyRot;
            this.stance(OPEN);
            this.playSound(SoundEvents.FIRECHARGE_USE, 2.0F, 0.6F);
        }
    }

    private void pour(ServerLevel level, LivingEntity target) {
        this.ladle = 85 - 15 * this.phase();
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        if (target.getY() > this.post().getY() + 3.5) {
            // Up there the floor is no danger: it throws straight at whoever flies.
            for (int i = 0; i < 1 + this.phase(); i++) {
                this.bolt(this.position().add(0.0, this.getBbHeight() * 0.8, 0.0), middle(target), 5.0F, 0.5F, 0.04 + 0.05 * i);
            }

            return;
        }

        this.playSound(ModSounds.MOLTEN_SPLASH.get(), 1.2F, 0.8F);
        Vec3 from = this.position().add(0.0, this.getBbHeight() * 0.8, 0.0);
        Vec3 aim = target.position().add(target.getDeltaMovement().multiply(FLIGHT * 0.5, 0.0, FLIGHT * 0.5));
        int count = 2 + this.phase();
        for (int i = 0; i < count; i++) {
            Vec3 at = i == 0 ? aim : aim.add(this.random.triangle(0.0, 5.0), 0.0, this.random.triangle(0.0, 5.0));
            this.pools.add(new Pool(from, new Vec3(at.x, this.post().getY(), at.z)));
        }
    }

    private void slam(ServerLevel level) {
        double reach = 5.5 + 0.8 * this.phase();
        this.getNavigation().stop();
        ring(level, ParticleTypes.FLAME, this.position(), reach * (1.0 - this.windup / (double)WINDUP));
        if (--this.windup == 0) {
            this.slam = 110;
            this.stance(REST);
            this.playSound(ModSounds.HEAVY_PUNCH.get(), 1.8F, 0.6F);
            ring(level, ParticleTypes.LAVA, this.position(), reach);
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 4, 1.5, 0.1, 1.5, 0.0);
            this.quake(this.position(), reach, 1.6, 9.0F);
        }
    }

    /** Two streams of fire turning around it, low enough to jump over or fly above. */
    private void jets(ServerLevel level) {
        this.getNavigation().stop();
        this.jetAngle += 4.0F;
        boolean warning = this.jets > JET_TICKS - 15;
        for (int arm = 0; arm < 2; arm++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, this.jetAngle + arm * 180.0F);
            Vec3 from = this.position().add(0.0, 0.7, 0.0);
            line(level, warning ? ParticleTypes.SMOKE : ParticleTypes.FLAME, from.add(way), from.add(way.scale(JET)), 0.45);
            if (!warning && this.jets % 2 == 0) {
                for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(JET, 0.0, JET))) {
                    Vec3 to = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
                    if (this.foe(victim) && victim.getY() < this.getY() + 1.1 && to.length() < JET && to.normalize().dot(way) > 0.0 && to.cross(way).length() < 0.8) {
                        this.strike(victim, this.damageSources().inFire(), 4.0F);
                        victim.setSecondsOnFire(3);
                    }
                }
            }
        }

        if (--this.jets == 0) {
            this.nextJets = 180;
            this.stance(REST);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel)this.level();
        for (Iterator<Pool> each = this.pools.iterator(); each.hasNext();) {
            Pool pool = each.next();
            if (++pool.age <= FLIGHT) {
                double t = pool.age / (double)FLIGHT;
                Vec3 at = pool.from.lerp(pool.at, t).add(0.0, 4.5 * t * (1.0 - t) * 2.0, 0.0);
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.0);
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 5, 0.15, 0.15, 0.15, 0.01);
                if (pool.age % 5 == 0) {
                    ring(level, ParticleTypes.SMOKE, pool.at, 1.5);
                }

                if (pool.age == FLIGHT) {
                    level.playSound(null, pool.at.x, pool.at.y, pool.at.z, ModSounds.MOLTEN_SPLASH.get(), this.getSoundSource(), 1.0F, 1.1F);
                    this.quake(pool.at, 1.8, 1.5, 6.0F);
                }

                continue;
            }

            if (pool.age % 4 == 0) {
                level.sendParticles(ParticleTypes.FLAME, pool.at.x, pool.at.y + 0.1, pool.at.z, 6, 0.7, 0.02, 0.7, 0.005);
                level.sendParticles(ParticleTypes.DRIPPING_LAVA, pool.at.x, pool.at.y + 0.15, pool.at.z, 5, 0.7, 0.02, 0.7, 0.0);
            }

            if (pool.age % 10 == 0) {
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pool.at, pool.at).inflate(1.5, 0.8, 1.5))) {
                    if (this.foe(victim)) {
                        this.strike(victim, this.damageSources().hotFloor(), 3.0F);
                        victim.setSecondsOnFire(2);
                    }
                }
            }

            if (pool.age > 60 + 60 * this.phase()) {
                each.remove();
            }
        }

        this.warm(level);
        this.spill(level);
    }

    private void warm(ServerLevel level) {
        if (this.phase() < 2) {
            return;
        }

        List<ServerPlayer> inside = this.challengers();
        if (!this.turning() && !inside.isEmpty()) {
            this.heat = Mth.clamp(this.heat + (this.phase() == 2 ? 0.1F : 0.16F), 0.0F, 100.0F);
        }

        this.heatBar.setProgress(this.heat / 100.0F);
        if (this.heat >= HOT && this.tickCount % 20 == 0) {
            for (ServerPlayer player : inside) {
                // Burning air: whoever is protected from fire does not feel it.
                this.strike(player, this.damageSources().onFire(), this.heat >= 100.0F ? 4.0F : 1.5F);
                level.sendParticles(ParticleTypes.SMALL_FLAME, player.getX(), player.getY(0.5), player.getZ(), 6, 0.4, 0.6, 0.4, 0.01);
            }
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.heatBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.heatBar.removePlayer(player);
    }

    /** Heavy steps toward whoever it wants, unless it is busy. */
    private final class Approach extends Goal {
        private Approach() {
            this.setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            AcheronSmelter me = AcheronSmelter.this;
            return me.getTarget() != null && me.windup == 0 && me.jets == 0 && !me.turning();
        }

        @Override
        public void tick() {
            AcheronSmelter me = AcheronSmelter.this;
            if (me.getTarget() != null && me.distanceTo(me.getTarget()) > 3.5) {
                me.getNavigation().moveTo(me.getTarget(), 0.9 + 0.1 * me.phase());
            } else {
                me.getNavigation().stop();
            }
        }

        @Override
        public void stop() {
            AcheronSmelter.this.getNavigation().stop();
        }
    }
}

package com.starksolution.acheron;

import com.starksolution.data.StarkPlayerData;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Armoured infantry: a cannon at a distance, the plate on the left arm up close. They work in pairs. */
public class AcheronSoldier extends AcheronMob {
    private static final double REACH = 2.6;
    private static final double RANGE = 16.0;
    private static final double SKY_RANGE = 32.0;
    private static final int BURST = 2;
    private static final int GAP = 9;
    private static final int RELOAD = 65;
    /** Ticks nobody else shoots after a comrade has: the enemy is never left in peace, nor buried. */
    private static final int TURN = 14;
    private static final double TEAM = 24.0;
    private static final float WOUNDED = 0.35F;
    private static final int COVER = 7;
    private static final int DODGE_REST = 70;
    private int swing;
    private int reload = 15;
    private int left = -1;
    private long shotAt;
    private int dodge;
    private int dodges;

    public AcheronSoldier(EntityType<? extends AcheronSoldier> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.SOLDIER;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new Fight());
        this.goalSelector.addGoal(3, new Rounds.Search(this));
        this.goalSelector.addGoal(4, new Rounds.Walk(this));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.9));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.seekPlayers();
    }

    protected int burst() {
        return BURST;
    }

    protected int rest() {
        return RELOAD;
    }

    protected double range(LivingEntity target) {
        return this.airborne(target) ? SKY_RANGE : RANGE;
    }

    protected boolean needsSight(LivingEntity target) {
        return true;
    }

    protected boolean hides() {
        return true;
    }

    protected boolean flanks() {
        return true;
    }

    /** Whether it is in the middle of something and must stand still. */
    protected boolean busy() {
        return false;
    }

    protected void fire(LivingEntity target) {
        Vec3 from = this.muzzle();
        this.bolt(from, this.lead(target, from, BOLT_SPEED), 4.0F, 0.28F, 0.05);
    }

    public boolean reloading() {
        return this.reload > 0;
    }

    /** How many times it has jumped out of somebody's sights. */
    public int dodges() {
        return this.dodges;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = this.getTarget();
        this.stance(target == null ? REST : AIM);
        if (this.reload > 0) {
            this.reload--;
        }

        if (--this.dodge <= 0 && target instanceof ServerPlayer player && this.inSights(player)) {
            this.jumpAside(player);
        }

        if (this.swing > 0) {
            this.swing--;
        } else if (target != null && this.distanceToSqr(target) < REACH * REACH && this.hasLineOfSight(target)) {
            this.swing = 25;
            this.swing(InteractionHand.OFF_HAND);
            this.strike(target, this.damageSources().mobAttack(this), 5.0F);
            target.knockback(0.7, this.getX() - target.getX(), this.getZ() - target.getZ());
        }
    }

    /** A weapon that has been charging for a while, pointed here. */
    private boolean inSights(ServerPlayer player) {
        long now = this.level().getGameTime();
        return this.onGround()
            && StarkPlayerData.get(player).map(data -> data.abilities().charging() != null && now - data.abilities().chargeStart() >= 7L).orElse(false)
            && middle(this).subtract(player.getEyePosition()).normalize().dot(player.getLookAngle()) > 0.985
            && this.hasLineOfSight(player);
    }

    private void jumpAside(ServerPlayer player) {
        // It does not always notice in time.
        if (this.random.nextInt(3) == 0) {
            this.dodge = 20;
            return;
        }

        Vec3 way = this.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
        double first = this.random.nextBoolean() ? 1.0 : -1.0;
        for (double side = first; Math.abs(side) <= 1.0; side -= 2.0 * first) {
            Vec3 step = new Vec3(-way.z * side, 0.0, way.x * side);
            BlockPos landing = BlockPos.containing(this.position().add(step.scale(2.0)));
            if (this.level().noCollision(this, this.getBoundingBox().move(step.scale(1.6))) && this.level().getBlockState(landing.below()).blocksMotion()) {
                this.setDeltaMovement(step.x * 0.55, 0.22, step.z * 0.55);
                this.dodge = DODGE_REST;
                this.dodges++;
                return;
            }
        }

        this.dodge = 20;
    }

    /** The soldiers on the same enemy, always in the same order. */
    private List<AcheronSoldier> team(LivingEntity target) {
        List<AcheronSoldier> team = this.level().getEntitiesOfClass(AcheronSoldier.class, this.getBoundingBox().inflate(TEAM), mate -> mate.isAlive() && mate.getTarget() == target);
        team.sort(Comparator.comparingInt(AcheronSoldier::getId));
        return team;
    }

    @Nullable
    private AcheronTechnician help() {
        return this.getHealth() > this.getMaxHealth() * WOUNDED ? null
            : this.level().getEntitiesOfClass(AcheronTechnician.class, this.getBoundingBox().inflate(TEAM), AcheronTechnician::isAlive)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** The nearest place to stand that the enemy can not see. */
    @Nullable
    private Vec3 cover(LivingEntity target) {
        Vec3 best = null;
        for (int i = 0; i < 24; i++) {
            BlockPos feet = this.blockPosition().offset(this.random.nextInt(2 * COVER + 1) - COVER, this.random.nextInt(3) - 1, this.random.nextInt(2 * COVER + 1) - COVER);
            Vec3 at = Vec3.atBottomCenterOf(feet);
            if (!this.level().getBlockState(feet.below()).blocksMotion() || !this.level().noCollision(this, this.getDimensions(this.getPose()).makeBoundingBox(at))) {
                continue;
            }

            if ((best == null || this.distanceToSqr(at) < this.distanceToSqr(best)) && target.position().distanceTo(at) > 4.0 && this.hidden(at.add(0.0, this.getEyeHeight(), 0.0), target)) {
                best = at;
            }
        }

        return best;
    }

    private boolean hidden(Vec3 eye, LivingEntity target) {
        return this.level().clip(new ClipContext(eye, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
    }

    /** Shoots in turn with the others, reloads out of sight, goes around whoever a comrade is holding. */
    private final class Fight extends Goal {
        @Nullable
        private Vec3 cover;

        private Fight() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return AcheronSoldier.this.getTarget() != null && AcheronSoldier.this.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            this.cover = null;
            AcheronSoldier.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            AcheronSoldier me = AcheronSoldier.this;
            LivingEntity target = me.getTarget();
            if (target == null) {
                return;
            }

            me.getLookControl().setLookAt(target, 30.0F, 60.0F);
            boolean sees = me.hasLineOfSight(target);
            double distance = me.distanceTo(target);
            double range = me.range(target);
            if (me.busy()) {
                return;
            }

            List<AcheronSoldier> team = me.team(target);
            if (me.reload == 0 && (sees || !me.needsSight(target)) && distance <= range && this.myTurn(team)) {
                this.shoot(target);
            }

            if (me.tickCount % 5 == 0) {
                this.walk(target, team, sees, distance, range);
            }
        }

        private boolean myTurn(List<AcheronSoldier> team) {
            AcheronSoldier me = AcheronSoldier.this;
            long now = me.level().getGameTime();
            return me.left > 0 && me.left < me.burst() || team.stream().noneMatch(mate -> mate != me && now - mate.shotAt < TURN);
        }

        private void shoot(LivingEntity target) {
            AcheronSoldier me = AcheronSoldier.this;
            me.fire(target);
            me.shotAt = me.level().getGameTime();
            me.left = me.left <= 0 ? me.burst() : me.left;
            if (--me.left > 0) {
                me.reload = GAP;
            } else {
                me.reload = me.rest() + me.random.nextInt(20);
                this.cover = me.hides() ? me.cover(target) : null;
            }
        }

        private void walk(LivingEntity target, List<AcheronSoldier> team, boolean sees, double distance, double range) {
            AcheronSoldier me = AcheronSoldier.this;
            AcheronTechnician help = me.help();
            if (help != null) {
                this.go(help.position(), 1.2, 3.0);
            } else if (this.cover != null && me.reload > 12) {
                this.go(this.cover, 1.2, 0.8);
            } else {
                this.cover = null;
                Vec3 flank = this.flank(target, team);
                if (flank != null) {
                    this.go(flank, 1.1, 2.0);
                } else if (!sees && me.needsSight(target) || distance > range - 2.0) {
                    this.go(target.position(), 1.0, 1.0);
                } else {
                    me.getNavigation().stop();
                }
            }
        }

        private void go(Vec3 at, double speed, double near) {
            AcheronSoldier me = AcheronSoldier.this;
            if (me.position().distanceTo(at) <= near) {
                me.getNavigation().stop();
            } else if (me.getNavigation().isDone() || me.tickCount % 20 == 0) {
                me.getNavigation().moveTo(at.x, at.y, at.z, speed);
            }
        }

        /** Every second soldier takes the enemy from the side of the one before. */
        @Nullable
        private Vec3 flank(LivingEntity target, List<AcheronSoldier> team) {
            AcheronSoldier me = AcheronSoldier.this;
            int place = team.indexOf(me);
            if (!me.flanks() || place % 2 != 1 || me.airborne(target)) {
                return null;
            }

            Vec3 line = team.get(place - 1).position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
            if (line.lengthSqr() < 1.0) {
                return null;
            }

            Vec3 mine = me.position().subtract(target.position());
            double side = line.x * mine.z - line.z * mine.x >= 0.0 ? -1.0 : 1.0;
            return target.position().add(line.normalize().yRot((float)(side * Math.toRadians(80.0))).scale(8.0));
        }
    }
}

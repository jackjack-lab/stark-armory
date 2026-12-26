package com.starksolution.entity.ai;

import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.flight.DiveSlam;
import com.starksolution.flight.SuitMotion;
import com.starksolution.flight.SuitMotionState;
import com.starksolution.network.ActionPosePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.RepulsorShotPacket;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** One Legion suit copying its owner: same movement, same shots, each with its own small delay. */
final class LegionMimic {
    private static final int SLAM_POSE = 24;
    private static final int LAND_POSE = 5;
    private static final int DROP_LIMIT = 40;
    private static final double DROP_SPEED = 1.4;
    private static final double DROP_RANGE = 24.0;
    private static final double TAKE_OFF_DISTANCE = 14.0;
    private static final double MIN_GAP = 2.0;
    private static final int WING_SUITS = 8;
    private static final double FAR_AWAY = 90.0;

    private record Order(int due, float charge, boolean beam) {
    }

    private final SuitShellEntity shell;
    private final RandomSource random;
    private final float phase;
    private final Deque<Order> orders = new ArrayDeque<>();
    private SuitMotionState seen = SuitMotionState.IDLE;
    private SuitMotionState acted = SuitMotionState.IDLE;
    private int wait;
    private SuitMotionState seenAction = SuitMotionState.IDLE;
    private SuitMotionState action = SuitMotionState.IDLE;
    private int actionWait;
    private int seenShots = -1;
    private int seenBeams = -1;
    private int dropping;
    private int hold;
    private int landing;
    private int blocked;
    private int shutOut;
    private final AirPath path = new AirPath();
    private int cooldown;
    private int signatureCooldown;
    private float groundYaw = Float.NaN;
    private Vec3 walking = Vec3.ZERO;
    private Vec3 push = Vec3.ZERO;
    @Nullable
    private Vec3 floor;
    @Nullable
    private Vec3 lastGoal;
    private Vec3 goalVelocity = Vec3.ZERO;

    LegionMimic(SuitShellEntity shell) {
        this.shell = shell;
        this.random = shell.getRandom();
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        this.signatureCooldown = 20 + this.random.nextInt(40);
    }

    void tick(ServerLevel level, SuitDefinition suit, ServerPlayer owner, @Nullable LivingEntity foe) {
        StarkPlayerData data = StarkPlayerData.get(owner).orElse(null);
        if (data != null) {
            SuitMotion leader = data.suitMotion();
            this.watch(leader);
            if (this.shell.tickCount % 2 == this.shell.getId() % 2) {
                this.push = this.separation(level, owner);
            }

            boolean independent = leader.action() == SuitMotionState.IDLE
                && level.getGameTime() - leader.lastAttack() > CommonConfig.LEGION_INDEPENDENCE.get()
                && foe != null;
            if (!(independent && this.brawl(level, suit, owner, foe))) {
                this.move(level, owner, leader);
            }

            this.fight(level, suit, owner, leader, independent, foe);
        }
    }

    private int delay() {
        int least = CommonConfig.LEGION_DELAY_MIN.get();
        return least + this.random.nextInt(Math.max(1, CommonConfig.LEGION_DELAY_MAX.get() - least + 1));
    }

    /** Notices what the owner does and acts on it a few ticks later. */
    private void watch(SuitMotion leader) {
        if (leader.movement() != this.seen) {
            this.seen = leader.movement();
            this.wait = this.delay();
        }

        if (this.wait > 0 && --this.wait == 0 && this.acted != this.seen) {
            this.acted = this.seen;
            this.changed();
        }

        if (leader.action() != this.seenAction) {
            this.seenAction = leader.action();
            this.actionWait = this.delay();
        }

        if (this.actionWait > 0 && --this.actionWait == 0 && this.action != this.seenAction) {
            this.action = this.seenAction;
            switch (this.action) {
                case AIM -> this.pose(ActionPose.REPULSORS, ActionPose.HELD, true);
                case UNIBEAM -> this.pose(ActionPose.UNIBEAM, 0, true);
                default -> this.pose(ActionPose.NONE, 0, false);
            }
        }

        if (this.seenShots >= 0 && this.seenShots != leader.shots()) {
            this.order(leader.charge(), false);
        }

        if (this.seenBeams >= 0 && this.seenBeams != leader.beams()) {
            this.order(leader.charge(), true);
        }

        this.seenShots = leader.shots();
        this.seenBeams = leader.beams();
    }

    private void order(float charge, boolean beam) {
        if (this.orders.size() < 4) {
            this.orders.add(new Order(this.shell.tickCount + this.delay(), charge, beam));
        }
    }

    private void changed() {
        if (this.acted == SuitMotionState.SLAM && this.shell.isNoGravity()) {
            this.dropping = DROP_LIMIT;
        } else if (this.acted == SuitMotionState.JUMP && !this.shell.isNoGravity() && this.shell.onGround()) {
            Vec3 motion = this.shell.getDeltaMovement();
            this.shell.setDeltaMovement(motion.x, 0.42, motion.z);
            this.shell.hasImpulse = true;
        }

        if (this.acted.airborne()) {
            this.hold = 0;
        }
    }

    private void move(ServerLevel level, ServerPlayer owner, SuitMotion leader) {
        if (this.dropping > 0 && this.shell.distanceToSqr(owner) < DROP_RANGE * DROP_RANGE) {
            this.drop(level);
        } else if (this.hold > 0) {
            this.hold--;
            this.shell.setDeltaMovement(0.0, this.shell.getDeltaMovement().y, 0.0);
            this.shell.setMotion(SuitMotionState.SLAM);
        } else {
            this.dropping = 0;
            if (this.acted.airborne()) {
                this.floor = null;
                this.fly(owner, leader, this.airSlot(owner), this.acted);
            } else {
                this.onFoot(level, owner, leader);
            }
        }
    }

    private void drop(ServerLevel level) {
        this.dropping--;
        if (this.shell.onGround()) {
            this.dropping = 0;
            this.hold = SLAM_POSE;
            this.shell.setNoGravity(false);
            this.shell.setDeltaMovement(Vec3.ZERO);
            this.shell.setMotion(SuitMotionState.SLAM);
            DiveSlam.imitate(level, this.shell, DROP_SPEED);
        } else {
            this.shell.noPhysics = false;
            this.shell.setDeltaMovement(this.push.x, -DROP_SPEED, this.push.z);
            this.shell.setMotion(SuitMotionState.DIVE);
        }
    }

    /** V formation behind the owner; past eight suits a second V follows, higher up, so the turns stay tight. */
    private Vec3 airSlot(ServerPlayer owner) {
        int slot = this.shell.formationSlot();
        double gap = CommonConfig.LEGION_SPACING.get();
        int wing = slot / WING_SUITS;
        int row = slot % WING_SUITS / 2 + 1;
        double side = (slot % 2 == 0 ? 1 : -1) * row * gap;
        Vec3 forward = AbilityTargets.forward(owner.getYRot());
        Vec3 right = AbilityTargets.right(owner.getYRot());
        double bob = Math.sin(this.shell.tickCount * 0.1 + this.phase) * 0.12;
        return owner.position()
            .add(right.scale(side))
            .subtract(forward.scale((row * 0.8 + wing * 1.7) * gap))
            .add(0.0, 0.4 + slot % 3 * 0.4 + wing * 1.4 + bob + this.shell.getBbHeight() / 2.0F, 0.0);
    }

    /** How fast the place itself moves: in a turn the outer suits have more way to go than the owner. */
    private Vec3 drift(SuitMotion leader, Vec3 goal) {
        Vec3 moved = this.lastGoal == null ? leader.velocity() : goal.subtract(this.lastGoal);
        this.lastGoal = goal;
        // A flick of the mouse or a new place in the formation is a jump, not a speed.
        this.goalVelocity = moved.lengthSqr() > 9.0 ? leader.velocity() : this.goalVelocity.lerp(moved, 0.35);
        return this.goalVelocity;
    }

    /** Flies in the frame of reference of its place: matches the speed, then closes the gap. */
    private void fly(ServerPlayer owner, SuitMotion leader, Vec3 goal, SuitMotionState wanted) {
        this.shell.setNoGravity(true);
        Vec3 center = this.shell.position().add(0.0, this.shell.getBbHeight() / 2.0F, 0.0);
        Vec3 leaderAt = owner.position().add(0.0, Math.max(owner.getBbHeight(), this.shell.getBbHeight() + 0.1) / 2.0, 0.0);
        goal = AirPath.near(this.shell, leaderAt, goal);
        boolean cut = this.shell.tickCount % 5 == this.shell.getId() % 5 && !AirPath.clear(this.shell, center, goal);
        Vec3 heading = this.path.toward(this.shell, center, goal, this.blocked > 4 || cut);
        boolean around = this.path.active();
        goal = around ? heading : goal;
        Vec3 offset = goal.subtract(center);
        double distance = offset.length();
        double closing = Math.min(distance * 0.2, 0.35 + distance * 0.08);
        Vec3 want = this.drift(leader, goal).add(distance < 1.0E-4 ? Vec3.ZERO : offset.scale(Math.min(closing, 2.2) / distance)).add(this.push);
        Vec3 velocity = this.shell.getDeltaMovement();
        want = around ? offset.scale(Math.min(0.4, distance) / Math.max(distance, 1.0E-4)).add(this.push) : this.avoid(center, velocity, want, distance);
        Vec3 next = velocity.lerp(want, 0.3);
        this.shell.setDeltaMovement(next);
        boolean stuck = distance > 1.0 && (this.shell.horizontalCollision || this.shell.verticalCollision);
        this.blocked = stuck ? this.blocked + 1 : Math.max(0, this.blocked - 1);
        // Shut out by walls on every side it turns up behind its owner, as pets do.
        this.shutOut = this.path.lost() && center.distanceTo(leaderAt) > 6.0 ? this.shutOut + 1 : 0;
        if (this.shutOut > 60 || center.distanceTo(leaderAt) > FAR_AWAY) {
            Vec3 behind = AirPath.near(this.shell, leaderAt, leaderAt.subtract(AbilityTargets.forward(owner.getYRot()).scale(4.0)));
            this.shell.moveTo(behind.x, behind.y - this.shell.getBbHeight() / 2.0F, behind.z);
            this.shell.setDeltaMovement(Vec3.ZERO);
            this.shutOut = 0;
            this.blocked = 0;
            return;
        }

        this.shell.passThroughWalls();
        double speed = next.length();
        if (distance > 8.0 || !wanted.airborne() || wanted == SuitMotionState.HOVER && speed > 0.3) {
            this.shell.setMotion(speed > 1.3 ? SuitMotionState.BOOST : (speed > 0.15 ? SuitMotionState.FLY : SuitMotionState.HOVER));
        } else {
            this.shell.setMotion(wanted);
        }

        if (distance > 8.0 && next.horizontalDistanceSqr() > 0.01) {
            this.turn((float)(Mth.atan2(-next.x, next.z) * Mth.RAD_TO_DEG), 0.0F);
        } else {
            this.turn(owner.getYRot(), wanted.airborne() ? owner.getXRot() : 0.0F);
        }
    }

    private Vec3 avoid(Vec3 center, Vec3 velocity, Vec3 want, double distance) {
        double speed = velocity.length();
        if (speed < 0.1 || distance < 1.5) {
            return want;
        }

        Vec3 ahead = center.add(velocity.scale(Math.max(6.0, 2.0 / speed)));
        BlockHitResult hit = this.shell.level().clip(new ClipContext(center, ahead, Block.COLLIDER, Fluid.NONE, this.shell));
        if (hit.getType() == Type.MISS) {
            return want;
        }

        double urgency = 1.0 - hit.getLocation().distanceTo(center) / Math.max(0.01, ahead.distanceTo(center));
        Vec3 away = Vec3.atLowerCornerOf(hit.getDirection().getNormal()).add(0.0, 0.8, 0.0).normalize();
        return want.add(away.scale((0.3 + speed) * urgency));
    }

    private void onFoot(ServerLevel level, ServerPlayer owner, SuitMotion leader) {
        double lead = leader.velocity().horizontalDistance();
        if (Float.isNaN(this.groundYaw) || lead > 0.08 || Mth.degreesDifferenceAbs(this.groundYaw, owner.getYRot()) > 100.0F) {
            // Looking around while standing still does not make the whole Legion shuffle.
            this.groundYaw = owner.getYRot();
        }

        if (this.floor == null || this.shell.tickCount % 5 == this.shell.getId() % 5) {
            this.floor = this.groundSlot(level, owner);
        }

        Vec3 spot = this.floor;
        if (spot == null) {
            this.fly(owner, leader, this.airSlot(owner), SuitMotionState.HOVER);
            return;
        }

        Vec3 offset = spot.subtract(this.shell.position());
        double flat = offset.horizontalDistance();
        if (this.shell.isNoGravity()) {
            if (flat < 1.0 && Math.abs(offset.y) < 0.6 || this.shell.onGround() && flat < 3.0) {
                this.shell.setNoGravity(false);
                this.shell.noPhysics = false;
                this.walking = this.shell.getDeltaMovement().multiply(0.5, 0.0, 0.5);
                this.landing = LAND_POSE;
            } else {
                this.fly(owner, leader, spot.add(0.0, this.shell.getBbHeight() / 2.0F, 0.0), SuitMotionState.LAND);
                return;
            }
        } else if (flat > TAKE_OFF_DISTANCE || Math.abs(offset.y) > 4.0 || this.blocked > 25) {
            this.blocked = 0;
            this.shell.setNoGravity(true);
            return;
        }

        double cap = Math.max(0.26, lead * 1.2 + 0.12);
        Vec3 want = new Vec3(offset.x, 0.0, offset.z).scale(0.22).add(leader.velocity().multiply(1.0, 0.0, 1.0));
        // In a cramped room two places may touch: whoever is being pushed is close enough.
        if ((flat < 0.5 || flat < 3.0 && this.push.lengthSqr() > 0.01 && Spacing.taken(this.shell, spot)) && lead < 0.04) {
            want = Vec3.ZERO;
        }

        want = want.add(this.push.x, 0.0, this.push.z);
        double length = want.length();
        this.walking = this.walking.lerp(length > cap ? want.scale(cap / length) : want, 0.35);
        this.shell.setDeltaMovement(this.walking.x, this.shell.getDeltaMovement().y, this.walking.z);
        this.blocked = this.shell.horizontalCollision && flat > 1.5 ? this.blocked + 1 : 0;
        double speed = this.walking.length();
        if (this.landing > 0) {
            this.landing--;
            this.shell.setMotion(SuitMotionState.LAND);
        } else {
            this.shell.setMotion(this.shell.onGround() ? SuitMotion.onFoot(speed) : SuitMotionState.JUMP);
        }

        this.turn(speed > 0.06 ? (float)(Mth.atan2(-this.walking.x, this.walking.z) * Mth.RAD_TO_DEG) : owner.getYRot(), 0.0F);
    }

    /** Half circles behind the owner; null when there is no floor to stand on. */
    @Nullable
    private Vec3 groundSlot(ServerLevel level, ServerPlayer owner) {
        int slot = this.shell.formationSlot();
        int ring = 0;
        int inRing = 5;

        while (slot >= inRing) {
            slot -= inRing;
            ring++;
            inRing += 2;
        }

        double angle = this.groundYaw + 90.0 + 180.0 * (slot + 0.5) / inRing;
        double radius = CommonConfig.LEGION_SPACING.get() * (1.4 + ring);
        Vec3 out = AbilityTargets.forward((float)angle);

        Vec3 crowded = null;
        for (double share : new double[]{1.0, 0.7, 0.45, 1.3}) {
            Vec3 at = owner.position().add(out.scale(radius * share));
            BlockHitResult hit = level.clip(new ClipContext(at.add(0.0, 2.5, 0.0), at.subtract(0.0, 6.0, 0.0), Block.COLLIDER, Fluid.NONE, this.shell));
            if (hit.getType() != Type.MISS && !hit.isInside()) {
                if (!Spacing.taken(this.shell, hit.getLocation())) {
                    return hit.getLocation();
                }

                crowded = crowded == null ? hit.getLocation() : crowded;
            }
        }

        return crowded;
    }

    private Vec3 separation(ServerLevel level, ServerPlayer owner) {
        Vec3 sum = Vec3.ZERO;

        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, this.shell.getBoundingBox().inflate(MIN_GAP),
            e -> e != this.shell && (e == owner || e instanceof SuitShellEntity))) {
            Vec3 away = this.shell.position().subtract(other.position());
            double distance = away.length();
            if (distance < MIN_GAP) {
                // Two suits on the very same spot still have to part.
                Vec3 direction = distance < 0.01 ? new Vec3(Math.cos(this.phase), 0.0, Math.sin(this.phase)) : away.scale(1.0 / distance);
                sum = sum.add(direction.scale((MIN_GAP - distance) * 0.7));
            }
        }

        return sum;
    }

    private void turn(float yaw, float pitch) {
        float next = Mth.approachDegrees(this.shell.getYRot(), yaw, 14.0F);
        this.shell.setYRot(next);
        this.shell.yBodyRot = next;
        this.shell.yHeadRot = next;
        this.shell.setXRot(Mth.approach(this.shell.getXRot(), pitch, 12.0F));
    }

    /** Claws and hammers leave the formation, but only for enemies close to the owner. */
    private boolean brawl(ServerLevel level, SuitDefinition suit, ServerPlayer owner, LivingEntity foe) {
        if (ShellWeapon.of(suit) != ShellWeapon.MELEE || foe.distanceToSqr(owner) > 100.0 || this.dropping > 0 || this.hold > 0) {
            return false;
        }

        this.shell.setNoGravity(true);
        this.shell.steerTo(ShellAttacks.aimPoint(foe), 1.0);
        this.shell.face(ShellAttacks.aimPoint(foe));
        this.shell.setMotion(SuitMotionState.FLY);
        if (this.cooldown <= 0 && ShellAttacks.signature(level, this.shell, foe, ShellWeapon.MELEE)) {
            this.shell.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            this.cooldown = ShellWeapon.MELEE.cooldown;
        }

        return true;
    }

    private void fight(
        ServerLevel level, SuitDefinition suit, ServerPlayer owner, SuitMotion leader, boolean independent, @Nullable LivingEntity foe
    ) {
        this.cooldown--;
        this.signatureCooldown--;
        if (this.action != SuitMotionState.IDLE || !this.orders.isEmpty()) {
            SuitMotion.Focus focus = leader.focus(owner);
            LivingEntity target = focus.target() != null && focus.target().isAlive() ? focus.target() : foe;
            Vec3 point = target == null ? focus.point() : ShellAttacks.aimPoint(target);
            this.shell.face(point);
            Order next = this.orders.peek();
            if (next != null && this.shell.tickCount >= next.due()) {
                this.orders.poll();
                boolean fired = next.beam()
                    ? ShellAttacks.beamAt(level, this.shell, point, next.charge())
                    : ShellAttacks.repulsorAt(level, this.shell, point, next.charge());
                if (fired) {
                    if (next.beam()) {
                        this.pose(ActionPose.UNIBEAM, 14, false);
                    } else if (this.action == SuitMotionState.AIM) {
                        ModNetwork.sendToTrackingAndSelf(this.shell, new RepulsorShotPacket(this.shell.getId(), this.shell.leftHandFired()));
                    } else {
                        this.shotPose();
                    }
                }
            }
        } else if (independent && foe != null && ShellWeapon.of(suit) != ShellWeapon.MELEE) {
            this.shell.face(ShellAttacks.aimPoint(foe));
            if (this.shell.hasLineOfSight(foe)) {
                if (this.cooldown <= 0 && ShellAttacks.repulsor(level, this.shell, foe)) {
                    this.cooldown = 18 + this.random.nextInt(8);
                    this.shotPose();
                }

                ShellWeapon weapon = ShellWeapon.of(suit);
                if (this.signatureCooldown <= 0 && ShellAttacks.signature(level, this.shell, foe, weapon)) {
                    this.signatureCooldown = weapon.cooldown + this.random.nextInt(20);
                }
            }
        }
    }

    /** A shot without aiming first: the arm that fired goes up for a moment. */
    private void shotPose() {
        this.pose(this.shell.leftHandFired() ? ActionPose.REPULSOR_LEFT : ActionPose.REPULSOR_RIGHT, 8, false);
    }

    private void pose(ActionPose pose, int ticks, boolean charging) {
        ModNetwork.sendToTrackingAndSelf(this.shell, new ActionPosePacket(this.shell.getId(), pose, ticks, charging));
    }

    /** Called when the suit stops following: no arm may stay raised. */
    void stop() {
        this.orders.clear();
        if (this.action != SuitMotionState.IDLE && this.shell.mode() != ShellMode.LEGION) {
            this.pose(ActionPose.NONE, 0, false);
        }

        this.action = SuitMotionState.IDLE;
    }
}

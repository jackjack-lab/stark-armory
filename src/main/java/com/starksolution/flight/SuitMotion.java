package com.starksolution.flight;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityState;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.MotionTracker;
import com.starksolution.data.StarkPlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What the pilot is doing right now, in the terms the Legion understands. */
public final class SuitMotion {
    private static final double FOCUS_RANGE = 48.0;
    private SuitMotionState movement = SuitMotionState.IDLE;
    private SuitMotionState action = SuitMotionState.IDLE;
    private Vec3 velocity = Vec3.ZERO;
    private int shots;
    private int beams;
    private float charge;
    private long lastAttack = -1000L;
    private long focusTick = -1000L;
    private Focus focus = new Focus(null, Vec3.ZERO);

    /** What the crosshair is on: a target, or just a point. */
    public record Focus(@Nullable LivingEntity target, Vec3 point) {
    }

    public void tick(ServerPlayer player, StarkPlayerData data) {
        MotionTracker motion = data.motion();
        this.velocity = motion.velocity();
        this.movement = movement(player, data, motion);
        this.action = action(data.abilities());
        if (this.action != SuitMotionState.IDLE) {
            this.lastAttack = player.level().getGameTime();
        }
    }

    private static SuitMotionState movement(ServerPlayer player, StarkPlayerData data, MotionTracker motion) {
        boolean diving = player.getXRot() > CommonConfig.SLAM_PITCH.get() && motion.verticalSpeed() < -0.3;
        switch (data.lastFlightState()) {
            case HOVER:
                return SuitMotionState.HOVER;
            case FLY:
            case ICED:
                return diving ? SuitMotionState.DIVE : SuitMotionState.FLY;
            case BOOST:
                return diving ? SuitMotionState.DIVE : SuitMotionState.BOOST;
            case SLAM:
                return SuitMotionState.DIVE;
            case LANDING:
                return SuitMotionState.SLAM;
            case TOUCHDOWN:
                return SuitMotionState.LAND;
            default:
        }

        if (player.getAbilities().flying || player.isFallFlying()) {
            return motion.velocity().length() > 0.15 ? SuitMotionState.FLY : SuitMotionState.HOVER;
        } else if (!player.onGround() && !player.isPassenger()) {
            return SuitMotionState.JUMP;
        } else {
            return onFoot(motion.speed());
        }
    }

    public static SuitMotionState onFoot(double speed) {
        return speed > 0.24 ? SuitMotionState.RUN : (speed > 0.03 ? SuitMotionState.WALK : SuitMotionState.IDLE);
    }

    private static SuitMotionState action(AbilityState state) {
        Ability charging = state.charging();
        Ability channel = state.channel();
        if (charging != null && charging.aimed()) {
            return SuitMotionState.AIM;
        } else {
            boolean beam = charging != null && charging.slot() == AbilitySlot.UNIBEAM || channel != null && channel.slot() == AbilitySlot.UNIBEAM;
            return beam ? SuitMotionState.UNIBEAM : SuitMotionState.IDLE;
        }
    }

    /** The pilot has just used a weapon. */
    public void fired(AbilitySlot slot, float charge, long now) {
        if (slot == AbilitySlot.REPULSOR) {
            this.shots++;
            this.charge = charge;
        } else if (slot == AbilitySlot.UNIBEAM) {
            this.beams++;
            this.charge = charge;
        }

        if (slot != AbilitySlot.SECONDARY) {
            this.lastAttack = now;
        }
    }

    /** One look along the crosshair serves the whole Legion. */
    public Focus focus(ServerPlayer player) {
        long now = player.level().getGameTime();
        if (now - this.focusTick >= 2L) {
            this.focusTick = now;
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 end = AbilityTargets.beamEnd(player.level(), player, eye, look, FOCUS_RANGE);
            AABB path = new AABB(eye, end).inflate(1.0);
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, path, e -> AbilityTargets.canHarm(player, e), 0.4F
            );
            this.focus = hit != null && hit.getEntity() instanceof LivingEntity living ? new Focus(living, hit.getLocation()) : new Focus(null, end);
        }

        return this.focus;
    }

    public SuitMotionState movement() {
        return this.movement;
    }

    public SuitMotionState action() {
        return this.action;
    }

    public Vec3 velocity() {
        return this.velocity;
    }

    public int shots() {
        return this.shots;
    }

    public int beams() {
        return this.beams;
    }

    public float charge() {
        return this.charge;
    }

    public long lastAttack() {
        return this.lastAttack;
    }
}

package com.starksolution.flight;

import com.starksolution.entity.SuitShellEntity;
import com.starksolution.ability.Shockwave;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.MotionTracker;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitPowers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

/** Flying head down into the ground: the pose gets ready just before the impact, pulling up calls it off. */
public final class DiveSlam {
    public static final int POSE_TICKS = 24;
    /** The client may cut its thrusters, or skip a position packet, right before touching the ground. */
    private static final int MEMORY = 3;

    private DiveSlam() {
    }

    /** Runs after the motion of this tick is known. */
    public static void tick(ServerPlayer player, StarkPlayerData data, SuitCapabilities caps, boolean suitFlying) {
        MotionTracker motion = data.motion();
        if (player.onGround()) {
            if (data.diveTicks() > 0) {
                impact(player, data, caps);
            }

            data.setDive(0, false);
            return;
        }

        Vec3 velocity = motion.airVelocity();
        boolean diving = suitFlying
            && caps.full()
            && !player.isInWater()
            && player.getXRot() > CommonConfig.SLAM_PITCH.get()
            && -velocity.y > CommonConfig.SLAM_MIN_SPEED.get()
            && !player.getPersistentData().contains(SuitPowers.DIVE_UNTIL);
        if (diving) {
            data.setDive(MEMORY, groundAhead(player, velocity));
        } else {
            boolean calledOff = suitFlying || !caps.full() || player.isInWater();
            data.setDive(calledOff ? 0 : data.diveTicks() - 1, !calledOff && data.slamPose());
        }
    }

    private static boolean groundAhead(ServerPlayer player, Vec3 velocity) {
        Vec3 from = player.position();
        Vec3 to = from.add(velocity.scale(CommonConfig.SLAM_POSE_TICKS.get()));
        return player.level().clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, player)).getType() != Type.MISS;
    }

    private static void impact(ServerPlayer player, StarkPlayerData data, SuitCapabilities caps) {
        if (data.landingTicks() > 0) {
            return;
        }

        double speed = data.motion().airVelocity().length();
        ServerLevel level = player.serverLevel();
        double radius = radius(speed);
        float scale = caps.suit() == null ? 1.0F : SuitPowers.damageScale(caps.suit());
        Shockwave.blast(level, player, player, player.position(), radius, damage(speed) * scale, knockback(speed));
        Shockwave.effects(level, player, player.position(), radius, 1.4F, 0.4F + 0.8F * share(speed));
        if (CommonConfig.SLAM_BREAKS_BLOCKS.get()) {
            crater(level, player);
        }

        data.setLandingTicks(POSE_TICKS);
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    /** A Legion suit hitting the ground next to its owner. */
    public static void imitate(ServerLevel level, SuitShellEntity shell, double speed) {
        double radius = radius(speed) * 0.7;
        float damage = damage(speed) * CommonConfig.SLAM_LEGION_SHARE.get().floatValue();
        Shockwave.blast(level, shell, null, shell.position(), radius, damage, knockback(speed) * 0.6F);
        Shockwave.effects(level, shell, shell.position(), radius, 0.7F, 0.15F);
    }

    private static void crater(ServerLevel level, ServerPlayer player) {
        BlockPos center = player.blockPosition().below();

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (!state.isAir() && hardness >= 0.0F && hardness <= 2.0F && !state.hasBlockEntity() && player.mayInteract(level, pos)) {
                level.destroyBlock(pos.immutable(), true, player);
            }
        }
    }

    /** 0 at the slowest dive that counts, 1 from full speed on. */
    private static float share(double speed) {
        double least = CommonConfig.SLAM_MIN_SPEED.get();
        double most = Math.max(least + 0.01, CommonConfig.SLAM_FULL_SPEED.get());
        return (float)Mth.clamp((speed - least) / (most - least), 0.0, 1.0);
    }

    public static float damage(double speed) {
        float amount = Mth.lerp(share(speed), CommonConfig.SLAM_MIN_DAMAGE.get().floatValue(), CommonConfig.SLAM_MAX_DAMAGE.get().floatValue());
        return amount * CommonConfig.LANDING_DAMAGE_MULTIPLIER.get().floatValue();
    }

    public static double radius(double speed) {
        return Mth.lerp(share(speed), CommonConfig.SLAM_MIN_RADIUS.get(), CommonConfig.SLAM_MAX_RADIUS.get());
    }

    public static float knockback(double speed) {
        return Mth.lerp(share(speed), 0.8F, CommonConfig.SLAM_MAX_KNOCKBACK.get().floatValue());
    }
}

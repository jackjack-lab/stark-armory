package com.starkarmory.ability;

import com.starkarmory.suit.SuitPoints;
import com.starkarmory.config.CommonConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class AbilityTargets {
    private static boolean striking;

    private AbilityTargets() {
    }

    public static boolean canHarm(@Nullable Entity owner, Entity target) {
        if (!(target instanceof LivingEntity living && living.isAlive() && !target.isSpectator())) {
            return false;
        } else if (owner == null) {
            return true;
        } else if (target == owner || target == owner.getVehicle() || target.getVehicle() == owner) {
            return false;
        } else if (Allegiance.allies(owner, target)) {
            return false;
        } else if (target instanceof TamableAnimal pet && owner instanceof LivingEntity master && pet.isOwnedBy(master)) {
            return false;
        } else if (target instanceof Player victim) {
            Player shooter = Allegiance.controller(owner);
            return shooter != null ? shooter.canHarmPlayer(victim) : Allegiance.side(owner) == null;
        } else {
            return true;
        }
    }

    public static List<LivingEntity> lockedTargets(ServerPlayer player, int[] ids, int max, double range) {
        List<LivingEntity> targets = new ArrayList<>();

        for (int id : ids) {
            if (targets.size() >= max) {
                break;
            }

            if (player.level().getEntity(id) instanceof LivingEntity living
                && !targets.contains(living)
                && canHarm(player, living)
                && living.distanceToSqr(player) <= range * range
                && player.hasLineOfSight(living)) {
                targets.add(living);
            }
        }

        return targets;
    }

    public static void hurt(LivingEntity target, DamageSource source, float amount) {
        if (target instanceof Player) {
            amount *= CommonConfig.PVP_MULTIPLIER.get().floatValue();
        }

        strike(target, source, amount);
    }

    /** A blow of an ability: punch and blade bonuses stay out of it. */
    public static void strike(LivingEntity target, DamageSource source, float amount) {
        boolean before = striking;
        striking = true;
        try {
            target.hurt(source, amount);
        } finally {
            striking = before;
        }
    }

    public static boolean striking() {
        return striking;
    }

    public static void hurtRapid(LivingEntity target, DamageSource source, float amount) {
        target.invulnerableTime = 0;
        hurt(target, source, amount);
    }

    public static Vec3 right(float yawDegrees) {
        float yaw = yawDegrees * (float) (Math.PI / 180.0);
        return new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
    }

    public static Vec3 forward(float yawDegrees) {
        float yaw = yawDegrees * (float) (Math.PI / 180.0);
        return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
    }

    /** Palm of the raised arm: the further down the model's hand is, the further ahead it reaches. */
    public static Vec3 handPos(SuitPoints points, Vec3 eye, Vec3 look, float yaw, boolean left) {
        double reach = (22.0 - points.hand().y) * SuitPoints.UNIT;
        double side = points.hand().x * SuitPoints.UNIT;
        return eye.add(look.scale(reach)).add(right(yaw).scale(left ? -side : side)).add(0.0, -0.3 - points.hand().z * SuitPoints.UNIT, 0.0);
    }

    public static Vec3 handPos(LivingEntity entity, boolean left) {
        return handPos(SuitPoints.of(entity), entity.getEyePosition(), entity.getLookAngle(), entity.getYRot(), left);
    }

    public static Vec3 chestPos(SuitPoints points, Vec3 feet, float height, float bodyYaw) {
        Vec3 core = points.core();
        return feet.add(0.0, core.y * SuitPoints.UNIT * height / 1.8, 0.0)
            .add(forward(bodyYaw).scale(0.02 - core.z * SuitPoints.UNIT))
            .add(right(bodyYaw).scale(-core.x * SuitPoints.UNIT));
    }

    public static Vec3 chestPos(LivingEntity entity) {
        return chestPos(SuitPoints.of(entity), entity.position(), entity.getBbHeight(), entity.yBodyRot);
    }

    public static Vec3 beamEnd(Level level, Entity shooter, Vec3 start, Vec3 dir, double range) {
        Vec3 end = start.add(dir.scale(range));
        BlockHitResult hit = level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, shooter));
        return hit.getType() == Type.MISS ? end : hit.getLocation();
    }

    /** Everything that can be hurt in a cone, in sight. spread is the cosine of its half angle. */
    public static List<LivingEntity> inCone(LivingEntity shooter, Vec3 from, Vec3 dir, double range, double spread) {
        List<LivingEntity> hits = new ArrayList<>();
        for (Entity entity : shooter.level().getEntities(shooter, new AABB(from, from).inflate(range), e -> canHarm(shooter, e))) {
            Vec3 to = entity.getBoundingBox().getCenter().subtract(from);
            double reach = to.length() - entity.getBbWidth() / 2.0F;
            if (reach <= range && (reach < 0.5 || to.normalize().dot(dir) >= spread) && shooter.hasLineOfSight(entity)) {
                hits.add((LivingEntity)entity);
            }
        }

        return hits;
    }

    /** Horizontal speed that makes a jump with this upward speed land the given blocks away on level ground. */
    public static double leapSpeed(double distance, double up) {
        double height = 0.0;
        double reach = 0.0;
        double share = 1.0;
        for (int tick = 0; tick < 200; tick++) {
            height += up;
            reach += share;
            up = (up - 0.08) * 0.98;
            share *= 0.91;
            if (height <= 0.0) {
                break;
            }
        }

        return distance / reach;
    }

    public static List<LivingEntity> alongBeam(Level level, Entity shooter, Vec3 start, Vec3 end, double radius) {
        AABB box = new AABB(start, end).inflate(radius + 1.0);
        List<LivingEntity> hits = new ArrayList<>();

        for (Entity entity : level.getEntities(shooter, box, e -> canHarm(shooter, e))) {
            AABB hitbox = entity.getBoundingBox().inflate(radius);
            if (hitbox.contains(start) || hitbox.clip(start, end).isPresent()) {
                hits.add((LivingEntity)entity);
            }
        }

        return hits;
    }
}

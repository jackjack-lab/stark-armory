package com.starksolution.ability;

import com.starksolution.flight.Attitude;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.flight.BodyLean;
import com.starksolution.suit.SuitPoints;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The arm stretched along the line of sight, whatever the body does: leaning, rolling, crouching.
 * One formula for the drawn arm, the light in its palm and the place shots leave from.
 */
public final class ArmAim {
    private static final double SHOULDER_X = 5.0;
    private static final double SHOULDER_Y = 2.0;
    private static final double CROUCHED_SHOULDER_Y = 5.2;
    private static final double CROUCH_DROP = 0.125;
    /** Closer than this the crosshair is nearer than the hand itself. */
    private static final double POINT_BLANK = 1.6;

    private ArmAim() {
    }

    /** Axes of a stretched arm: y along the sight, z towards the ground side of the view. No spot of the sky makes it spin. */
    public static Matrix3f stretched(Vector3f sight, Vector3f up) {
        Vector3f back = new Vector3f(up).negate();
        return new Matrix3f(new Vector3f(sight).cross(back), sight, back);
    }

    /** Rotation of the arm in model space, for a body turned and leaning like this. */
    public static Quaternionf pose(LivingEntity entity, float partialTick) {
        Quaternionf body = BodyLean.of(entity, partialTick).turned(bodyYaw(entity, partialTick))
            .rotateY((180.0F - bodyYaw(entity, partialTick)) * Mth.DEG_TO_RAD)
            .rotateZ(Mth.PI);
        return body.conjugate().mul(new Quaternionf().setFromNormalized(axes(entity, partialTick)));
    }

    private static Matrix3f axes(LivingEntity entity, float partialTick) {
        Attitude attitude = BodyLean.of(entity, partialTick).attitude();
        if (attitude != null) {
            Quaternionf view = attitude.view();
            return stretched(view.transform(new Vector3f(0.0F, 0.0F, 1.0F)), view.transform(new Vector3f(0.0F, 1.0F, 0.0F)));
        }

        float pitch = entity.getViewXRot(partialTick);
        float yaw = entity.getViewYRot(partialTick);
        return stretched(Vec3.directionFromRotation(pitch, yaw).toVector3f(), Vec3.directionFromRotation(pitch - 90.0F, yaw).toVector3f());
    }

    /** The server never sees the body turn as smoothly as the client: there it faces where the player looks. */
    private static float bodyYaw(LivingEntity entity, float partialTick) {
        return entity instanceof Player && !entity.level().isClientSide
            ? entity.getYRot()
            : Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
    }

    public static Vec3 palm(LivingEntity entity, float partialTick, boolean left) {
        SuitPoints points = SuitPoints.of(entity);
        boolean shell = entity instanceof SuitShellEntity;
        double unit = shell ? 1.0 / 16.0 : SuitPoints.UNIT;
        boolean crouching = entity.isCrouching();
        double side = left ? 1.0 : -1.0;
        float bodyYaw = bodyYaw(entity, partialTick);
        Vector3f shoulder = new Vector3f(
            (float)(-side * SHOULDER_X * unit), (float)(((shell ? 24.0 : 24.016) - (crouching ? CROUCHED_SHOULDER_Y : SHOULDER_Y)) * unit), 0.0F
        );
        new Quaternionf().rotateY((180.0F - bodyYaw) * Mth.DEG_TO_RAD).transform(shoulder);
        shoulder.sub(0.0F, BodyLean.PIVOT, 0.0F);
        BodyLean.of(entity, partialTick).turned(bodyYaw).transform(shoulder);
        shoulder.add(0.0F, BodyLean.PIVOT, 0.0F);
        Vec3 hand = points.hand();
        Vector3f reach = new Vector3f(
            (float)(side * (hand.x - SHOULDER_X) * unit), (float)((24.0 - SHOULDER_Y - hand.y) * unit), (float)(hand.z * unit)
        );
        axes(entity, partialTick).transform(reach);
        return entity.getPosition(partialTick)
            .add(shoulder.x + reach.x, shoulder.y + reach.y - (crouching && !shell ? CROUCH_DROP : 0.0), shoulder.z + reach.z);
    }

    /** What the crosshair is on, or a point far along the sight. */
    public static Vec3 crosshair(LivingEntity shooter, double range) {
        Vec3 eye = shooter.getEyePosition();
        Vec3 end = AbilityTargets.beamEnd(shooter.level(), shooter, eye, shooter.getLookAngle(), range);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
            shooter.level(), shooter, eye, end, new AABB(eye, end).inflate(1.0), e -> AbilityTargets.canHarm(shooter, e)
        );
        return hit == null ? end : hit.getLocation();
    }

    /** From the palm to the crosshair; from the eyes when a wall stands between them and the hand or the target is at arm's length. */
    public static Shot shot(LivingEntity shooter, boolean left, double range) {
        Vec3 eye = shooter.getEyePosition();
        Vec3 look = shooter.getLookAngle();
        Vec3 palm = palm(shooter, 1.0F, left);
        Vec3 target = crosshair(shooter, range);
        boolean walled = shooter.level().clip(new ClipContext(eye, palm, Block.COLLIDER, Fluid.NONE, shooter)).getType() != Type.MISS;
        return walled || target.distanceTo(eye) < POINT_BLANK
            ? new Shot(eye.add(look.scale(0.1)), look)
            : new Shot(palm, target.subtract(palm).normalize());
    }

    public record Shot(Vec3 from, Vec3 direction) {
    }
}

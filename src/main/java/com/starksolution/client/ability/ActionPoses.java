package com.starksolution.client.ability;

import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.ArmAim;
import com.starksolution.ability.ModAbilities;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.flight.Thrusters;
import com.starksolution.ability.impl.NanoShieldAbility;
import com.starksolution.registry.ModParticles;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ActionPoses {
    private static final boolean[] HANDS = {false, true};
    private static final int MAX_HOLD = 600;
    /** Suits coming from further to the left than this are called with the left arm. */
    private static final float RECALL_LEFT = -20.0F;
    private static final float RECALL_MAX_YAW = 100.0F;
    private static final Map<Integer, ActionPoses.Entry> POSES = new HashMap<>();

    private static final Map<Integer, ActionPoses.Lowering> LOWERING = new HashMap<>();
    private static final float RAISE_TICKS = 4.0F;
    private static final float RECOIL_TICKS = 6.0F;

    private ActionPoses() {
    }

    public static boolean aiming(LivingEntity entity) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        return entry != null && entry.aiming();
    }

    public static boolean anyAiming() {
        return POSES.values().stream().anyMatch(ActionPoses.Entry::aiming);
    }

    /** Every palm that is aiming: the wearer, and whether it is the left one. */
    public static void forEachAiming(ClientLevel level, BiConsumer<LivingEntity, Boolean> action) {
        POSES.forEach((id, entry) -> {
            if (entry.aiming() && level.getEntity(id) instanceof LivingEntity living) {
                for (boolean left : HANDS) {
                    if (aims(living, entry.pose, left)) {
                        action.accept(living, left);
                    }
                }
            }
        });
    }

    private static boolean aims(LivingEntity entity, ActionPose pose, boolean left) {
        return pose.aims(left) && !(left && NanoShieldAbility.up(entity));
    }

    /** The nozzles that burn right now: a hand that is up for something else has no fire where it used to be. */
    public static Thrusters burning(LivingEntity entity) {
        return Thrusters.of(entity).freeing(busy(entity, true), busy(entity, false));
    }

    private static boolean busy(LivingEntity entity, boolean left) {
        float[] recall = recallAim(entity, entity.yBodyRot);
        return pose(entity).takes(left)
            || raised(entity, left, 1.0F) > 0.0F
            || left && NanoShieldAbility.up(entity)
            || recall != null && left == recall[0] < RECALL_LEFT;
    }

    public static boolean aiming(LivingEntity entity, boolean left) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        return entry != null && entry.aiming() && aims(entity, entry.pose, left);
    }

    public static ActionPose pose(LivingEntity entity) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        return entry == null ? ActionPose.NONE : entry.pose;
    }

    /** The hand that fires at the next click, by the rule of the server: the one that has charged longer, the right one first. */
    public static boolean nextLeft(LivingEntity entity) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        return entry != null && aiming(entity, true) && (!aiming(entity, false) || entry.hands[1].start < entry.hands[0].start);
    }

    /** How charged an aiming hand is, 0 to 1. */
    public static float charge(LivingEntity entity, boolean left, float partialTick) {
        return aiming(entity, left)
            ? Mth.clamp((gameTime() - POSES.get(entity.getId()).hand(left).start + partialTick) / ModAbilities.REPULSOR.get().maxChargeTicks(), 0.0F, 1.0F)
            : 0.0F;
    }

    /** Kick of the last shot of a hand, 1 right after it and 0 when the arm has settled. */
    public static float recoil(LivingEntity entity, boolean left, float partialTick) {
        if (!aiming(entity, left) || !POSES.get(entity.getId()).hand(left).shot) {
            return 0.0F;
        }

        float rest = 1.0F - Mth.clamp((gameTime() - POSES.get(entity.getId()).hand(left).start + partialTick) / RECOIL_TICKS, 0.0F, 1.0F);
        return rest * rest;
    }

    /** How far up an aiming arm is, 0 to 1: four ticks up, then still; four ticks down. */
    public static float raised(LivingEntity entity, boolean left, float partialTick) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        if (entry != null) {
            return aiming(entity, left) ? ease((gameTime() - entry.start + partialTick) / RAISE_TICKS) : 0.0F;
        }

        ActionPoses.Lowering lowering = LOWERING.get(entity.getId());
        return lowering == null || !aims(entity, lowering.pose, left) ? 0.0F : ease(1.0F - (gameTime() - lowering.start + partialTick) / RAISE_TICKS);
    }

    /** One of the aiming hands has fired. */
    public static void shot(int entityId, boolean left) {
        ActionPoses.Entry entry = POSES.get(entityId);
        if (entry != null && entry.aiming()) {
            entry.hands[left ? 1 : 0] = new Hand(gameTime(), true);
        }
    }

    private static float ease(float share) {
        float x = Mth.clamp(share, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    /** Moves the arm from whatever it was doing to the line of sight. */
    private static void stretch(HumanoidModel<?> model, LivingEntity entity, boolean left, float amount, float recoil, float partialTick) {
        ModelPart arm = left ? model.leftArm : model.rightArm;
        Quaternionf pose = ArmAim.pose(entity, partialTick).rotateX(-0.3F * recoil);
        Quaternionf now = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).slerp(pose, amount);
        Vector3f angles = now.get(new Matrix3f()).getEulerAnglesZYX(new Vector3f());
        arm.setRotation(angles.x, angles.y, angles.z);
    }

    public static void set(int entityId, ActionPose pose, int ticks, boolean charging, float aimYaw, float aimPitch) {
        ActionPoses.Entry before = POSES.get(entityId);
        long now = gameTime();
        if (pose == ActionPose.NONE) {
            if (before != null && before.aiming()) {
                LOWERING.put(entityId, new ActionPoses.Lowering(before.pose, now));
            }

            POSES.remove(entityId);
        } else {
            ActionPoses.Entry entry = new ActionPoses.Entry(
                pose, now + (ticks <= 0 ? 600 : ticks), charging, aimYaw, aimPitch, ticks == ActionPose.HELD, now, new Hand[]{new Hand(now, false), new Hand(now, false)}
            );
            POSES.put(entityId, entry);
            LOWERING.remove(entityId);
            if (entry.aiming() && Minecraft.getInstance().level.getEntity(entityId) instanceof LivingEntity living) {
                AimEffects.startSound(living);
            }
        }
    }

    @Nullable
    public static float[] recallAim(LivingEntity entity, float bodyYaw) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        if (entry != null && entry.pose == ActionPose.RECALL && !Float.isNaN(entry.aimYaw)) {
            float yaw = Mth.clamp(Mth.wrapDegrees(entry.aimYaw - bodyYaw), -100.0F, 100.0F);
            return new float[]{yaw, entry.aimPitch};
        } else {
            return null;
        }
    }

    public static void tick(ClientLevel level) {
        long now = level.getGameTime();
        LOWERING.values().removeIf(lowering -> now - lowering.start > 10L);
        Iterator<Map.Entry<Integer, ActionPoses.Entry>> it = POSES.entrySet().iterator();

        while (it.hasNext()) {
            Map.Entry<Integer, ActionPoses.Entry> e = it.next();
            if (!(e.getValue().end > now && level.getEntity(e.getKey()) instanceof LivingEntity entity)) {
                it.remove();
            } else if (e.getValue().aiming()) {
                // Light and sound tell the charge; the body turns with the arm so that the shoulder never gets in its way.
                if (!(entity instanceof SuitShellEntity)) {
                    entity.yBodyRot = Mth.rotLerp(0.5F, entity.yBodyRot, entity.yHeadRot);
                }
            } else if (e.getValue().charging) {
                gather(level, entity, e.getValue().pose);
            }
        }
    }

    public static void clear() {
        POSES.clear();
        LOWERING.clear();
    }

    public static void apply(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        if (ageInTicks != 0.0F) {
            ActionPoses.Entry entry = POSES.get(entity.getId());
            if (entry != null && entry.pose == ActionPose.RECALL) {
                recall(model, entity);
            } else if (entry != null && !entry.aiming()) {
                float partialTick = Mth.frac(ageInTicks);
                pose(model, entity, entry.pose, ease((gameTime() - entry.start + partialTick) / RAISE_TICKS), partialTick);
            } else {
                float partialTick = Mth.frac(ageInTicks);
                for (boolean left : HANDS) {
                    float up = raised(entity, left, partialTick);
                    if (up > 0.0F) {
                        stretch(model, entity, left, up, recoil(entity, left, partialTick), partialTick);
                    }
                }
            }

            if (NanoShieldAbility.up(entity)) {
                model.leftArm.xRot = model.leftArm.xRot * 0.5F - 0.94F;
                model.leftArm.yRot = 0.52F;
                model.leftArm.zRot = 0.0F;
            }
        }
    }

    private static void pose(HumanoidModel<?> model, LivingEntity entity, ActionPose pose, float amount, float partialTick) {
        switch (pose) {
            case REPULSOR_RIGHT:
                stretch(model, entity, false, amount, 0.0F, partialTick);
                break;
            case REPULSOR_LEFT:
            case LASER:
            case CLAMP:
                stretch(model, entity, true, amount, 0.0F, partialTick);
                break;
            case TWIN:
                // Palms together in front of the chest, the light in between.
                stretch(model, entity, false, amount, 0.0F, partialTick);
                stretch(model, entity, true, amount, 0.0F, partialTick);
                model.rightArm.yRot -= 0.42F * amount;
                model.leftArm.yRot += 0.42F * amount;
                break;
            case REPULSORS:
            case RAM:
                stretch(model, entity, false, amount, 0.0F, partialTick);
                stretch(model, entity, true, amount, 0.0F, partialTick);
                break;
            case HAMMER:
            case PANELS:
                break;
            case CANNON:
                stretch(model, entity, false, amount, 0.0F, partialTick);
                model.leftArm.xRot = model.head.xRot - 1.2F;
                model.leftArm.yRot = model.head.yRot + 0.7F;
                model.leftArm.zRot = 0.0F;
                break;
            case UNIBEAM:
                model.rightArm.xRot = 0.45F;
                model.rightArm.yRot = 0.0F;
                model.rightArm.zRot = 0.55F;
                model.leftArm.xRot = 0.45F;
                model.leftArm.yRot = 0.0F;
                model.leftArm.zRot = -0.55F;
            case NONE:
            case RECALL:
        }
    }

    private static void recall(HumanoidModel<?> model, LivingEntity entity) {
        float[] aim = recallAim(entity, entity.yBodyRot);
        if (aim != null) {
            boolean left = aim[0] < RECALL_LEFT;
            ModelPart arm = left ? model.leftArm : model.rightArm;
            arm.xRot = aim[1] * (float) (Math.PI / 180.0) - (float) (Math.PI / 2);
            arm.yRot = aim[0] * (float) (Math.PI / 180.0);
            arm.zRot = 0.0F;
        }
    }

    private static void gather(ClientLevel level, LivingEntity entity, ActionPose pose) {
        Vec3 origin = switch (pose) {
            case REPULSOR_LEFT, LASER -> AbilityTargets.handPos(entity, true);
            default -> AbilityTargets.handPos(entity, false);
            case UNIBEAM -> AbilityTargets.chestPos(entity);
        };
        RandomSource random = level.random;

        for (int i = 0; i < 2; i++) {
            Vec3 offset = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
            if (!(offset.lengthSqr() < 1.0E-4)) {
                offset = offset.normalize().scale(0.45 + random.nextDouble() * 0.3);
                Vec3 from = origin.add(offset);
                level.addParticle(ModParticles.REPULSOR_SPARK.get(), from.x, from.y, from.z, -offset.x * 0.085, -offset.y * 0.085, -offset.z * 0.085);
            }
        }
    }

    private static long gameTime() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0L : mc.level.getGameTime();
    }

    private record Entry(ActionPose pose, long end, boolean charging, float aimYaw, float aimPitch, boolean held, long start, Hand[] hands) {
        Hand hand(boolean left) {
            return this.hands[left ? 1 : 0];
        }

        boolean aiming() {
            return this.held && this.charging;
        }
    }

    /** Since when a hand has been charging, and whether a shot set it back. */
    private record Hand(long start, boolean shot) {
    }

    private record Lowering(ActionPose pose, long start) {
    }
}

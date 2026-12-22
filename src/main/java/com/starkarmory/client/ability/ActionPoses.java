package com.starkarmory.client.ability;

import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.AbilityToggles;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.ModAbilities;
import com.starkarmory.ability.impl.NanoShieldAbility;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModParticles;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ActionPoses {
    private static final int MAX_HOLD = 600;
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

    public static void forEachAiming(ClientLevel level, BiConsumer<LivingEntity, Boolean> action) {
        POSES.forEach((id, entry) -> {
            if (entry.aiming() && level.getEntity(id) instanceof LivingEntity living) {
                action.accept(living, entry.pose == ActionPose.REPULSOR_LEFT);
            }
        });
    }

    public static ActionPose pose(LivingEntity entity) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        return entry == null ? ActionPose.NONE : entry.pose;
    }

    public static boolean leftHand(LivingEntity entity) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        return entry != null && entry.pose == ActionPose.REPULSOR_LEFT;
    }

    /** How charged the aiming hand is, 0 to 1. */
    public static float charge(LivingEntity entity, float partialTick) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        return entry == null || !entry.aiming()
            ? 0.0F
            : Mth.clamp((gameTime() - entry.start + partialTick) / ModAbilities.REPULSOR.get().maxChargeTicks(), 0.0F, 1.0F);
    }

    /** Kick of the last shot, 1 right after it and 0 when the arm has settled. */
    public static float recoil(LivingEntity entity, float partialTick) {
        ActionPoses.Entry entry = POSES.get(entity.getId());
        if (entry == null || !entry.shot) {
            return 0.0F;
        }

        float left = 1.0F - Mth.clamp((gameTime() - entry.start + partialTick) / RECOIL_TICKS, 0.0F, 1.0F);
        return left * left;
    }

    private static void aimPose(HumanoidModel<?> model, LivingEntity entity, ActionPoses.Entry entry, float partialTick) {
        float raise = Mth.clamp((gameTime() - entry.raised + partialTick) / RAISE_TICKS, 0.0F, 1.0F);
        reach(model, entry.pose, raise * raise * (3.0F - 2.0F * raise), recoil(entity, partialTick));
    }

    /** Moves the arm from whatever it was doing to the line of sight. */
    private static void reach(HumanoidModel<?> model, ActionPose pose, float amount, float recoil) {
        boolean left = pose == ActionPose.REPULSOR_LEFT;
        ModelPart arm = left ? model.leftArm : model.rightArm;
        arm.xRot = Mth.lerp(amount, arm.xRot, model.head.xRot - (float)(Math.PI / 2) - 0.45F * recoil);
        arm.yRot = Mth.lerp(amount, arm.yRot, model.head.yRot + (left ? 0.1F : -0.1F));
        arm.zRot = Mth.lerp(amount, arm.zRot, 0.0F);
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
            boolean shot = before != null && before.aiming() && ticks == ActionPose.HELD && before.pose == pose;
            ActionPoses.Entry entry = new ActionPoses.Entry(
                pose, now + (ticks <= 0 ? 600 : ticks), charging, aimYaw, aimPitch, ticks == ActionPose.HELD, now, shot ? before.raised : now, shot
            );
            POSES.put(entityId, entry);
            LOWERING.remove(entityId);
            if (entry.aiming() && !shot && Minecraft.getInstance().level.getEntity(entityId) instanceof LivingEntity living) {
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
            } else if (e.getValue().charging) {
                if (!e.getValue().aiming() || level.random.nextFloat() < 0.25F + 0.75F * charge(entity, 0.0F)) {
                    gather(level, entity, e.getValue().pose);
                }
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
            } else if (entry != null && entry.aiming()) {
                aimPose(model, entity, entry, Mth.frac(ageInTicks));
            } else if (entry != null) {
                pose(model, entry.pose);
            } else {
                ActionPoses.Lowering lowering = LOWERING.get(entity.getId());
                if (lowering != null) {
                    float left = 1.0F - (gameTime() - lowering.start + Mth.frac(ageInTicks)) / RAISE_TICKS;
                    if (left > 0.0F) {
                        reach(model, lowering.pose, left, 0.0F);
                    }
                }
            }

            if (shieldUp(entity)) {
                model.leftArm.xRot = model.leftArm.xRot * 0.5F - 0.94F;
                model.leftArm.yRot = 0.52F;
                model.leftArm.zRot = 0.0F;
            }
        }
    }

    private static void pose(HumanoidModel<?> model, ActionPose pose) {
        switch (pose) {
            case REPULSOR_RIGHT:
                aim(model.rightArm, model.head, -0.1F);
                break;
            case REPULSOR_LEFT:
            case LASER:
                aim(model.leftArm, model.head, 0.1F);
                break;
            case TWIN:
                aim(model.rightArm, model.head, -0.25F);
                aim(model.leftArm, model.head, 0.25F);
                break;
            case HAMMER:
                break;
            case CANNON:
                aim(model.rightArm, model.head, -0.1F);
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
            boolean left = aim[0] < -20.0F;
            ModelPart arm = left ? model.leftArm : model.rightArm;
            arm.xRot = aim[1] * (float) (Math.PI / 180.0) - (float) (Math.PI / 2);
            arm.yRot = aim[0] * (float) (Math.PI / 180.0);
            arm.zRot = 0.0F;
        }
    }

    private static void aim(ModelPart arm, ModelPart head, float yawOffset) {
        arm.xRot = head.xRot - (float) (Math.PI / 2);
        arm.yRot = head.yRot + yawOffset;
        arm.zRot = 0.0F;
    }

    private static boolean shieldUp(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof SuitArmorItem
            && AbilityToggles.anyOn(chest)
            && AbilityToggles.anyActive(chest, NanoShieldAbility.class)
            && SuitCapabilities.fullSuit(entity) != null;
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

    private record Entry(ActionPose pose, long end, boolean charging, float aimYaw, float aimPitch, boolean held, long start, long raised, boolean shot) {
        boolean aiming() {
            return this.held && this.charging;
        }
    }

    private record Lowering(ActionPose pose, long start) {
    }
}

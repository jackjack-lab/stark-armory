package com.starkarmory.client.ability;

import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.AbilityToggles;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.impl.NanoShieldAbility;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModParticles;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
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

    private ActionPoses() {
    }

    public static void set(int entityId, ActionPose pose, int ticks, boolean charging, float aimYaw, float aimPitch) {
        if (pose == ActionPose.NONE) {
            POSES.remove(entityId);
        } else {
            POSES.put(entityId, new ActionPoses.Entry(pose, gameTime() + (ticks <= 0 ? 600 : ticks), charging, aimYaw, aimPitch));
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
        Iterator<Map.Entry<Integer, ActionPoses.Entry>> it = POSES.entrySet().iterator();

        while (it.hasNext()) {
            Map.Entry<Integer, ActionPoses.Entry> e = it.next();
            if (!(e.getValue().end > now && level.getEntity(e.getKey()) instanceof LivingEntity entity)) {
                it.remove();
            } else if (e.getValue().charging) {
                gather(level, entity, e.getValue().pose);
            }
        }
    }

    public static void clear() {
        POSES.clear();
    }

    public static void apply(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        if (ageInTicks != 0.0F) {
            ActionPoses.Entry entry = POSES.get(entity.getId());
            if (entry != null && entry.pose == ActionPose.RECALL) {
                recall(model, entity);
            } else if (entry != null) {
                pose(model, entry.pose);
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

    private record Entry(ActionPose pose, long end, boolean charging, float aimYaw, float aimPitch) {
    }
}

package com.starkarmory.client.render.acheron;

import com.starkarmory.acheron.AcheronKind;
import com.starkarmory.acheron.AcheronMob;
import com.starkarmory.acheron.AcheronTurret;
import javax.annotation.Nullable;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Moves whatever parts a body has: legs, arms, wings, fins, floating pages. */
public class AcheronModel<T extends AcheronMob> extends HierarchicalModel<T> {
    private static final float QUARTER = Mth.HALF_PI;
    private static final float FOLDED = 8.0F;
    private final ModelPart root;
    private final AcheronKind kind;

    public AcheronModel(ModelPart root, AcheronKind kind) {
        this.root = root;
        this.kind = kind;
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Nullable
    private ModelPart part(String name) {
        return this.root.hasChild(name) ? this.root.getChild(name) : null;
    }

    @Override
    public void setupAnim(T mob, float walk, float speed, float age, float headYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        float yaw = headYaw * Mth.DEG_TO_RAD;
        float pitch = headPitch * Mth.DEG_TO_RAD;
        ModelPart head = this.part("head");
        if (head != null) {
            head.yRot = yaw;
            head.xRot = pitch;
        }

        if (this.kind == AcheronKind.SCOUT) {
            this.scout(mob, age, pitch);
        } else if (mob instanceof AcheronTurret turret) {
            // Down into its own base, guns level, until the alarm.
            float up = turret.lift(age - mob.tickCount);
            head.y += FOLDED * (1.0F - up);
            head.xRot *= up;
        } else {
            this.person(mob, walk, speed, age, yaw, pitch);
        }
    }

    private void scout(T mob, float age, float pitch) {
        ModelPart body = this.part("body");
        body.xRot = pitch * 0.6F;
        this.part("fin_r").zRot = 0.12F + 0.1F * Mth.sin(age * 0.5F);
        this.part("fin_l").zRot = -0.12F - 0.1F * Mth.sin(age * 0.5F);
        this.root.y += Mth.sin(age * 0.15F);
    }

    private void person(T mob, float walk, float speed, float age, float yaw, float pitch) {
        ModelPart right = this.part("right_arm");
        ModelPart left = this.part("left_arm");
        ModelPart rightLeg = this.part("right_leg");
        ModelPart leftLeg = this.part("left_leg");
        boolean flies = this.kind == AcheronKind.FLOCK || this.kind == AcheronKind.AUDITOR;
        float breath = Mth.sin(age * 0.08F) * 0.04F;
        if (flies) {
            rightLeg.xRot = 0.32F + breath * 2.0F;
            leftLeg.xRot = 0.18F - breath * 2.0F;
            this.root.y += Mth.sin(age * 0.09F) * 1.2F;
        } else {
            float stride = Math.min(1.0F, speed) * (this.kind == AcheronKind.SMELTER ? 0.7F : 1.1F);
            rightLeg.xRot = Mth.cos(walk * 0.6662F) * stride;
            leftLeg.xRot = -rightLeg.xRot;
            right.xRot = -rightLeg.xRot * 0.7F;
            left.xRot = rightLeg.xRot * 0.7F;
        }

        right.zRot = 0.06F + breath;
        left.zRot = -0.06F - breath;
        switch (mob.stance()) {
            case AcheronMob.AIM -> {
                right.xRot = -QUARTER + pitch;
                right.yRot = yaw - 0.1F;
                if (this.kind == AcheronKind.FLOCK) {
                    left.xRot = right.xRot;
                    left.yRot = yaw + 0.1F;
                } else {
                    left.xRot = -0.5F;
                }
            }
            case AcheronMob.RAISE -> {
                right.xRot = -2.7F + breath;
                left.xRot = -2.7F - breath;
            }
            case AcheronMob.OPEN -> {
                right.zRot = 1.35F;
                left.zRot = -1.35F;
            }
        }

        if (this.attackTime > 0.0F) {
            ModelPart arm = mob.swingingArm == net.minecraft.world.InteractionHand.OFF_HAND || this.kind == AcheronKind.SMELTER ? left : right;
            arm.xRot -= Mth.sin(this.attackTime * Mth.PI) * 1.5F;
        }

        this.wings(mob, age);
        this.pages(mob, age);
        ModelPart crane = this.part("crane");
        if (crane != null) {
            crane.yRot = mob.stance() == AcheronMob.AIM ? 0.25F * Mth.sin(age * 0.6F) : 0.4F;
        }

        ModelPart skirt = this.part("skirt");
        if (skirt != null) {
            skirt.xRot = 0.1F + breath;
        }
    }

    private void wings(T mob, float age) {
        ModelPart right = this.part("wing_r");
        ModelPart left = this.part("wing_l");
        if (right != null && left != null) {
            // Folded back in a dive, wide open otherwise.
            float fold = mob.stance() == AcheronMob.OPEN ? 1.05F : mob.stance() == AcheronMob.RAISE ? -0.35F : 0.3F + 0.08F * Mth.sin(age * 0.2F);
            right.yRot = fold;
            left.yRot = -fold;
            right.zRot = 0.12F + 0.06F * Mth.sin(age * 0.2F);
            left.zRot = -right.zRot;
        }
    }

    private void pages(T mob, float age) {
        for (int i = 0; i < 4; i++) {
            ModelPart page = this.part("seal" + i);
            if (page != null) {
                page.yRot = age * (mob.stance() == AcheronMob.REST ? 0.03F : 0.12F) + i * QUARTER;
                page.y += 2.0F * Mth.sin(age * 0.07F + i);
            }
        }
    }
}

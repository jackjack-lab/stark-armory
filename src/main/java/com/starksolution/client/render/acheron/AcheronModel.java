package com.starksolution.client.render.acheron;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.acheron.AcheronTurret;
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
        } else if (this.kind == AcheronKind.HOUND) {
            this.beast(walk, speed, age);
        } else if (this.kind == AcheronKind.JAMMER) {
            boolean on = mob.stance() == AcheronMob.OPEN;
            this.part("ring").yRot = age * (on ? 0.25F : 0.0F);
            this.part("ring").y += on ? 2.0F * Mth.sin(age * 0.15F) : 10.0F;
            this.part("core").yRot = -age * (on ? 0.1F : 0.0F);
        } else {
            this.person(mob, walk, speed, age, yaw, pitch);
        }
    }

    /** A gallop: the front legs together, the back legs after them. */
    private void beast(float walk, float speed, float age) {
        float stride = Math.min(1.0F, speed) * 1.1F;
        this.part("leg_fr").xRot = Mth.cos(walk * 0.7F) * stride;
        this.part("leg_fl").xRot = Mth.cos(walk * 0.7F + 0.5F) * stride;
        this.part("leg_br").xRot = Mth.cos(walk * 0.7F + 2.6F) * stride;
        this.part("leg_bl").xRot = Mth.cos(walk * 0.7F + 3.1F) * stride;
        this.part("body").xRot = Mth.sin(walk * 0.7F) * 0.08F * stride;
        this.part("tail").xRot = 0.6F + 0.1F * Mth.sin(age * 0.2F);
        this.part("tail").yRot = 0.3F * Mth.sin(age * 0.25F);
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
        boolean flies = this.kind == AcheronKind.FLOCK || this.kind == AcheronKind.AUDITOR || this.kind == AcheronKind.RAIDER;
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
                if (this.kind == AcheronKind.FLOCK || this.kind == AcheronKind.RAIDER) {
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

        if ((this.kind == AcheronKind.SHIELD || this.kind == AcheronKind.CASTELLAN) && (mob.stance() == AcheronMob.REST || mob.stance() == AcheronMob.AIM)) {
            // The forearm level, so that the plate stands in front of the body.
            left.xRot = -QUARTER;
            left.yRot = mob.stance() == AcheronMob.REST && !mob.alerted() ? -0.5F : 0.0F;
            left.zRot = 0.0F;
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

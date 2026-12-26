package com.starksolution.flight;

import com.starksolution.entity.SuitShellEntity;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitCapabilities;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Which nozzles are there to push: one for each mounted boot and arm, those on the back with the chest. Nothing else may show or sound. */
public record Thrusters(boolean leftHand, boolean rightHand, boolean leftFoot, boolean rightFoot, boolean back) {
    public static final Thrusters ALL = new Thrusters(true, true, true, true, true);

    public static Thrusters of(LivingEntity entity) {
        // Suits on their own always fly whole.
        return entity instanceof SuitShellEntity ? ALL : of(SuitCapabilities.of(entity));
    }

    public static Thrusters of(SuitCapabilities caps) {
        return new Thrusters(caps.arm(true), caps.arm(false), caps.has(SuitPiece.LEFT_BOOT), caps.has(SuitPiece.RIGHT_BOOT), caps.chest());
    }

    /** The same without the arms that are doing something else. */
    public Thrusters freeing(boolean left, boolean right) {
        return new Thrusters(this.leftHand && !left, this.rightHand && !right, this.leftFoot, this.rightFoot, this.back);
    }

    public boolean hand(boolean left) {
        return left ? this.leftHand : this.rightHand;
    }

    public boolean foot(boolean left) {
        return left ? this.leftFoot : this.rightFoot;
    }

    public int count() {
        return (this.leftHand ? 1 : 0) + (this.rightHand ? 1 : 0) + (this.leftFoot ? 1 : 0) + (this.rightFoot ? 1 : 0);
    }

    /** How loud they are together, against all four. */
    public float loudness() {
        return Mth.sqrt(this.count() / 4.0F);
    }
}

package com.starksolution.recall;

import com.starksolution.flight.BodyLean;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;
import net.minecraft.world.phys.Vec3;

public enum SuitPiece {
    LEFT_LEG(0, new EquipmentSlot[]{EquipmentSlot.LEGS}, 2.0, 8.5),
    RIGHT_LEG(0, new EquipmentSlot[]{EquipmentSlot.LEGS}, -2.0, 8.5),
    /** The gloves belong to the arms; on their own they only exist as launched weapons. */
    LEFT_GLOVE(1, new EquipmentSlot[]{EquipmentSlot.CHEST}, 6.0, 11.3),
    RIGHT_GLOVE(1, new EquipmentSlot[]{EquipmentSlot.CHEST}, -6.0, 11.3),
    LEFT_ARM(2, new EquipmentSlot[]{EquipmentSlot.CHEST}, 6.0, 18.5),
    RIGHT_ARM(2, new EquipmentSlot[]{EquipmentSlot.CHEST}, -6.0, 18.5),
    CHEST(3, new EquipmentSlot[]{EquipmentSlot.CHEST}, 0.0, 18.0),
    HELMET(4, new EquipmentSlot[]{EquipmentSlot.HEAD}, 0.0, 28.0),
    LEFT_BOOT(0, new EquipmentSlot[]{EquipmentSlot.FEET}, 2.0, 2.0),
    RIGHT_BOOT(0, new EquipmentSlot[]{EquipmentSlot.FEET}, -2.0, 2.0);

    private static final SuitPiece[] VALUES = values();
    /** The eight pieces a suit is built from. */
    public static final List<SuitPiece> BODY = List.of(HELMET, CHEST, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG, LEFT_BOOT, RIGHT_BOOT);
    private final int stage;
    private final EquipmentSlot[] slots;
    private final double modelX;
    private final double modelY;

    SuitPiece(int stage, EquipmentSlot[] slots, double modelX, double modelY) {
        this.stage = stage;
        this.slots = slots;
        this.modelX = modelX;
        this.modelY = modelY;
    }

    public static SuitPiece byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : CHEST;
    }

    public boolean isGlove() {
        return this == LEFT_GLOVE || this == RIGHT_GLOVE;
    }

    /** Whether the other part travels attached to this one. */
    public boolean carries(SuitPiece other) {
        return this == LEFT_ARM && other == LEFT_GLOVE || this == RIGHT_ARM && other == RIGHT_GLOVE;
    }

    public static int bodyMask() {
        int mask = 0;

        for (SuitPiece piece : BODY) {
            mask |= piece.bit();
        }

        return mask;
    }

    /** Adds to a mask of mounted pieces the gloves carried by its arms. */
    public static int withGloves(int mask) {
        if ((mask & LEFT_ARM.bit()) != 0) {
            mask |= LEFT_GLOVE.bit();
        }

        return (mask & RIGHT_ARM.bit()) != 0 ? mask | RIGHT_GLOVE.bit() : mask;
    }

    public int bit() {
        return 1 << this.ordinal();
    }

    public int stage() {
        return this.stage;
    }

    public EquipmentSlot[] slots() {
        return this.slots;
    }

    public boolean covers(EquipmentSlot slot) {
        for (EquipmentSlot s : this.slots) {
            if (s == slot) {
                return true;
            }
        }

        return false;
    }

    public double modelX() {
        return this.modelX;
    }

    public double modelY() {
        return this.modelY;
    }

    public static List<SuitPiece> of(EquipmentSlot slot) {
        List<SuitPiece> list = new ArrayList<>();

        for (SuitPiece piece : VALUES) {
            if (piece.covers(slot)) {
                list.add(piece);
            }
        }

        return list;
    }

    public static int fullMask(EquipmentSlot slot) {
        int mask = 0;

        for (SuitPiece piece : BODY) {
            if (piece.covers(slot)) {
                mask |= piece.bit();
            }
        }

        return mask;
    }

    public Vec3 anchor(Vec3 feet, float yaw) {
        return this.anchor(feet, yaw, 1.0F);
    }

    /** On a machine drawn that many times as large as a suit. */
    public Vec3 anchor(Vec3 feet, float yaw, float scale) {
        float rad = yaw * (float) (Math.PI / 180.0);
        double left = this.modelX / 16.0 * scale;
        return new Vec3(feet.x + Mth.cos(rad) * left, feet.y + this.modelY / 16.0 * scale, feet.z + Mth.sin(rad) * left);
    }

    /** On the body as it lies in the air: a wearer in flight or in a fall is not standing. */
    public Vec3 anchor(LivingEntity wearer) {
        BodyLean lean = BodyLean.of(wearer, 1.0F);
        if (lean.attitude() != null || Math.abs(lean.tilt()) > 20.0F) {
            Vector3f at = lean.world(wearer.yBodyRot).transform(new Vector3f((float)this.modelX / 16.0F, (float)this.modelY / 16.0F - BodyLean.PIVOT, 0.0F));
            return wearer.position().add(at.x, BodyLean.PIVOT + at.y, at.z);
        }

        Vec3 anchor = this.anchor(wearer.position(), wearer.yBodyRot);
        return wearer.isCrouching() && this.stage >= 1 ? anchor.subtract(0.0, 0.25, 0.0) : anchor;
    }
}

package com.starksolution.recall;

import com.starksolution.block.SuitCase;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** The way through the front of a case with a glass: a suit only ever takes it while the glass is up. */
public record CaseDoor(HallOfArmorBlockEntity hall, Vec3 feet, float yaw, Vec3 step) {
    private static final double SLIM = 1.5;
    private static final double BIG = 3.0;
    /** The glass comes down this long after the last one asked for it to stay up. */
    private static final int HOLD = 8;

    @Nullable
    public static CaseDoor at(ServerLevel level, @Nullable BlockPos pos) {
        if (pos == null || !level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof HallOfArmorBlockEntity hall) || !hall.hasGlass()) {
            return null;
        }

        float yaw = SuitCase.yaw(level, pos);
        return new CaseDoor(hall, SuitCase.feet(level, pos), yaw, Vec3.directionFromRotation(0.0F, yaw).scale(hall.big() ? BIG : SLIM));
    }

    /** Only for a case somebody can still move into. */
    @Nullable
    public static CaseDoor free(ServerLevel level, @Nullable GlobalPos home) {
        CaseDoor door = home == null || !home.dimension().equals(level.dimension()) ? null : at(level, home.pos());
        return door != null && door.hall.rack().isEmpty() ? door : null;
    }

    /** Where the feet are in front of the glass. */
    public Vec3 outside() {
        return this.feet.add(this.step);
    }

    /** The next point to head for from here: around the case and over it, never through it, down to the front. */
    public Vec3 approach(Vec3 feet) {
        Vec3 front = this.step.normalize();
        Vec3 off = feet.subtract(this.feet);
        double out = off.dot(front);
        double half = this.hall.big() ? 1.5 : 0.5;
        if (out >= half + 0.4 || off.horizontalDistance() > half + 4.0) {
            return this.outside();
        }

        double over = this.hall.big() ? 3.6 : 2.6;
        return off.y < over - 0.5 ? new Vec3(feet.x, this.feet.y + over, feet.z) : this.outside().add(0.0, over, 0.0);
    }

    /** That many blocks on the way from the inside out. */
    public Vec3 along(double blocks) {
        return this.feet.add(this.step.normalize().scale(Math.min(blocks, this.length())));
    }

    public double length() {
        return this.step.length();
    }

    /** Opens the glass, or keeps it up. True once nothing is in the way. */
    public boolean open() {
        return this.open(false);
    }

    public boolean open(boolean quick) {
        this.hall.openGlass(HOLD, quick);
        return this.hall.doorOpen();
    }
}

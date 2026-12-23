package com.starkarmory.dressing;

import com.starkarmory.recall.SuitPiece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Which arm handles which piece and when. Server and clients build the same plan from the same few numbers: the server
 * moves the pieces when an arm touches the body, the clients draw the arms.
 */
public final class DressingPlan {
    public static final int ARMS = 6;

    public enum Mode {
        /** Bring up, carry, press, screw, go back. */
        DRESS(8, 25, 36, 52, 66),
        /** Reach, unscrew, pull away, take down. */
        UNDRESS(8, 20, 24, 28, 46),
        /** Snatched from somebody walking over a row of platforms. */
        WALK(0, 6, 6, 7, 20);

        private final int lead;
        private final int every;
        /** Ticks from the start of a step to the moment the piece changes hands, the arm lets go and is back below. */
        public final int touch;
        public final int release;
        public final int end;

        Mode(int lead, int every, int touch, int release, int end) {
            this.lead = lead;
            this.every = every;
            this.touch = touch;
            this.release = release;
            this.end = end;
        }

        public boolean dressing() {
            return this == DRESS;
        }
    }

    public record Step(SuitPiece piece, int arm, int start) {
    }

    private final Mode mode;
    private final List<Step> steps = new ArrayList<>();

    /** @param yaw of the body relative to the platform, so that every piece gets an arm on its own side */
    public DressingPlan(Mode mode, int pieces, float yaw) {
        this.mode = mode;
        int[] busy = new int[ARMS];
        int start = mode.lead;
        int groups = Fitter.ORDER.size();
        for (int i = 0; i < groups; i++) {
            boolean any = false;
            for (SuitPiece piece : Fitter.ORDER.get(mode.dressing() ? i : groups - 1 - i)) {
                if ((pieces & piece.bit()) != 0) {
                    int arm = nearestFree(busy, start, side(piece, yaw));
                    busy[arm] = start + mode.end;
                    this.steps.add(new Step(piece, arm, start));
                    any = true;
                }
            }

            if (any) {
                start += mode.every;
            }
        }
    }

    private static int nearestFree(int[] busy, int start, Vec3 side) {
        int best = 0;
        double bestScore = Double.MAX_VALUE;
        for (int arm = 0; arm < ARMS; arm++) {
            double score = base(arm).distanceToSqr(side.scale(1.2)) + Math.max(0, busy[arm] - start) * 100.0;
            if (score < bestScore) {
                bestScore = score;
                best = arm;
            }
        }

        return best;
    }

    /** From where a piece comes at the body: arms and legs from their side, the chest from the front, the helmet from behind and above. */
    public static Vec3 side(SuitPiece piece, float yaw) {
        float rad = yaw * Mth.DEG_TO_RAD;
        Vec3 left = new Vec3(Mth.cos(rad), 0.0, Mth.sin(rad));
        Vec3 front = new Vec3(-Mth.sin(rad), 0.0, Mth.cos(rad));
        return switch (piece) {
            case CHEST -> front;
            case HELMET -> front.scale(-0.75).add(0.0, 0.66, 0.0);
            default -> left.scale(Math.signum(piece.modelX()));
        };
    }

    /** Foot of an arm on the platform seen with its front to the north, from the middle. */
    public static Vec3 base(int arm) {
        return new Vec3(arm % 2 == 0 ? -1.0625 : 1.0625, 0.0, (arm / 2 - 1) * 0.875);
    }

    public static Vec3 base(int arm, Direction front) {
        return base(arm).yRot((180.0F - front.toYRot()) * Mth.DEG_TO_RAD);
    }

    public Mode mode() {
        return this.mode;
    }

    public List<Step> steps() {
        return this.steps;
    }

    /** When the last screw is in: the pilot is free to go. */
    public int workEnd() {
        return this.steps.isEmpty() ? 0 : this.steps.get(this.steps.size() - 1).start() + this.mode.release;
    }

    public int end() {
        return this.steps.isEmpty() ? 0 : this.steps.get(this.steps.size() - 1).start() + this.mode.end;
    }
}

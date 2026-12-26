package com.starksolution.dressing;

import com.google.common.collect.Lists;
import com.starksolution.recall.SuitPiece;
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
        /** Bring up, carry, press, screw, go back; as quick as taking off. */
        DRESS(4, 10, 10, 15, 28),
        /** Reach, unscrew, pull away, take down. */
        UNDRESS(4, 10, 12, 15, 28),
        /** Snatched from somebody on a row of platforms, who may be walking. */
        WALK(0, 6, 6, 7, 20),
        /** One part after the other: the old one goes, the new one comes. Its steps are of the first two kinds. */
        SWAP(4, 0, 0, 0, 0),
        /** Thrown on on a row of platforms, as quick as it is snatched off there. An arm is back before the fourth group needs it. */
        WALK_ON(0, 6, 6, 7, 18);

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

        /** On a row: always at full speed, whatever the suit and the energy. */
        public boolean quick() {
            return this == WALK || this == WALK_ON;
        }

        public boolean dressing() {
            return this == DRESS || this == WALK_ON;
        }
    }

    public record Step(SuitPiece piece, int arm, int start, Mode mode) {
    }

    private static final int SWAP_OFF = 6;
    private static final int SWAP_ON = 8;
    /** What shares a piece of armor has to be off before any of the new one can go on. */
    private static final List<List<List<SuitPiece>>> PARTS = List.of(
        List.of(Fitter.ORDER.get(0)), List.of(Fitter.ORDER.get(1)), List.of(Fitter.ORDER.get(2), Fitter.ORDER.get(3)), List.of(Fitter.ORDER.get(4))
    );
    private final Mode mode;
    private final List<Step> steps = new ArrayList<>();

    /**
     * @param off pieces to take away
     * @param on pieces to put on
     * @param yaw of the body relative to the machine, so that every piece gets an arm on its own side
     */
    public DressingPlan(Mode mode, int off, int on, float yaw) {
        this.mode = mode;
        this.lay(off, on);
        this.assign(yaw, -1.0F);
    }

    /** The plan of somebody else, with the arms already chosen. */
    public DressingPlan(Mode mode, int off, int on, byte[] arms) {
        this.mode = mode;
        this.lay(off, on);
        for (int i = 0; i < Math.min(arms.length, this.steps.size()); i++) {
            Step step = this.steps.get(i);
            this.steps.set(i, new Step(step.piece(), Mth.clamp(arms[i], 0, ARMS - 1), step.start(), step.mode()));
        }
    }

    private void lay(int off, int on) {
        int start = this.mode.lead;
        if (this.mode == Mode.SWAP) {
            for (List<List<SuitPiece>> part : PARTS) {
                int freed = 0;
                for (List<SuitPiece> group : Lists.reverse(part)) {
                    if (this.add(group, off, start, Mode.UNDRESS)) {
                        freed = start + Mode.UNDRESS.touch;
                        start += SWAP_OFF;
                    }
                }

                for (List<SuitPiece> group : part) {
                    int at = Math.max(start, freed + 4 - Mode.DRESS.touch);
                    if (this.add(group, on, at, Mode.DRESS)) {
                        start = at + SWAP_ON;
                    }
                }
            }

            return;
        }

        for (List<SuitPiece> group : this.mode.dressing() ? Fitter.ORDER : Lists.reverse(Fitter.ORDER)) {
            if (this.add(group, this.mode.dressing() ? on : off, start, this.mode)) {
                start += this.mode.every;
            }
        }
    }

    private boolean add(List<SuitPiece> group, int pieces, int start, Mode how) {
        boolean any = false;
        for (SuitPiece piece : group) {
            if ((pieces & piece.bit()) != 0) {
                this.steps.add(new Step(piece, 0, start, how));
                any = true;
            }
        }

        return any;
    }

    /** Arms for everything that has not begun yet; the others are already on their way. */
    public void assign(float yaw, float now) {
        int[] busy = new int[ARMS];
        for (int i = 0; i < this.steps.size(); i++) {
            Step step = this.steps.get(i);
            int arm = step.start() <= now ? step.arm() : nearestFree(busy, step.start(), side(step.piece(), yaw));
            busy[arm] = step.start() + step.mode().end;
            this.steps.set(i, new Step(step.piece(), arm, step.start(), step.mode()));
        }
    }

    public byte[] arms() {
        byte[] arms = new byte[this.steps.size()];
        for (int i = 0; i < arms.length; i++) {
            arms[i] = (byte)this.steps.get(i).arm();
        }

        return arms;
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
        return this.steps.stream().mapToInt(step -> step.start() + step.mode().release).max().orElse(0);
    }

    public int end() {
        return this.steps.stream().mapToInt(step -> step.start() + step.mode().end).max().orElse(0);
    }
}

package com.starksolution.carousel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;

/**
 * Where the suits of a carousel stand and how they move, for one size of base. The number of places is not written anywhere:
 * it is the largest with which no suit touches another one at any moment.
 * <p>One or two blocks deep: a row; the suit at the end sinks into the floor and rises again at the other end. Deeper: a closed
 * track, round on a square base. With more floors one place of the track is the lift shaft and stays free at rest.
 * Seen from above, "side" is to the right of the front (clockwise) and "ahead" towards it, from the middle of the base.
 */
public final class CarouselPlan {
    public static final int STOREY = 3;
    /** Every suit on foot fits one of these two, as wide and as deep as it is drawn at full size. The scene "carousel" measures them all. */
    public static final double[][] SUITS = {{1.32, 0.66}, {1.24, 0.93}};
    public static final double TALL = 2.0;
    public static final double FLOOR = 0.32;
    public static final double CROWN = 0.34;
    /** What the corner posts take from each end of a row. */
    public static final double END = 0.12;
    private static final double EDGE = 0.03;
    private static final double ROW_GAP = 0.1;
    /** Room left around a suit on a track; the narrow one only where the wide one leaves less than three places. */
    private static final double[] GAPS = {0.06, 0.02};
    /** Parts of a step: into the shaft or the floor, up or down, out again. */
    private static final double IN = 0.3;
    private static final double OUT = 0.7;
    private static final Map<Integer, CarouselPlan> PLANS = new ConcurrentHashMap<>();

    /** The suit is drawn only between low and high: outside it is in the floor or behind the crown. */
    public record Pose(double side, double ahead, double y, float yaw, double low, double high) {
    }

    private final int wide;
    private final boolean row;
    private final int stations;
    private final double pitch;
    /** Half the straight parts of the track, and the radius of its corners. */
    private final double straightSide;
    private final double straightAhead;
    private final double bend;

    private CarouselPlan(int wide, int deep) {
        this.wide = wide;
        this.row = deep < 3;
        if (this.row) {
            double room = wide - 2.0 * END;
            this.stations = (int)((room + ROW_GAP) / (SUITS[0][0] + ROW_GAP));
            this.pitch = Math.min((room - SUITS[0][0]) / (this.stations - 1), SUITS[0][0] + 0.5);
            this.straightSide = 0.0;
            this.straightAhead = 0.0;
            this.bend = 0.0;
            return;
        }

        double widest = Double.MAX_VALUE;
        for (double[] suit : SUITS) {
            widest = Math.min(widest, Math.sqrt(Mth.square(deep / 2.0 - EDGE) - Mth.square(suit[0] / 2.0)) - suit[1] / 2.0);
        }

        int most = 0;
        double best = widest;
        for (double gap : GAPS) {
            for (double radius = widest; most < 3 || gap == GAPS[0]; radius -= 0.2) {
                int places = places(wide, deep, radius, gap);
                if (places > most) {
                    most = places;
                    best = radius;
                }

                if (wide == deep || radius < 0.8) {
                    break;
                }
            }
        }

        this.stations = most;
        this.bend = best;
        this.straightSide = straight(wide, best);
        this.straightAhead = straight(deep, best);
        this.pitch = length(this.straightSide, this.straightAhead, best) / most;
    }

    public static CarouselPlan of(int wide, int deep) {
        return PLANS.computeIfAbsent(wide * 16 + deep, key -> new CarouselPlan(wide, deep));
    }

    /** On a bend the shoulders reach further out than on a straight. */
    private static double straight(int blocks, double bend) {
        double reach = 0.0;
        for (double[] suit : SUITS) {
            reach = Math.max(reach, Math.hypot(bend + suit[1] / 2.0, suit[0] / 2.0));
        }

        return Math.max(0.0, blocks / 2.0 - EDGE - reach);
    }

    private static double length(double side, double ahead, double bend) {
        return 4.0 * (side + ahead) + 2.0 * Math.PI * bend;
    }

    private static int places(int wide, int deep, double bend, double gap) {
        double side = straight(wide, bend);
        double ahead = straight(deep, bend);
        double length = length(side, ahead, bend);
        for (int places = (int)(length / (SUITS[1][0] + 2.0 * gap)); places > 1; places--) {
            if (free(places, side, ahead, bend, length, gap)) {
                return places;
            }
        }

        return 1;
    }

    private static boolean free(int places, double side, double ahead, double bend, double length, double gap) {
        double[][] at = new double[places][];
        for (int phase = 0; phase < 20; phase++) {
            for (int i = 0; i < places; i++) {
                at[i] = track(side, ahead, bend, (i + phase / 20.0) * length / places);
                for (int j = 0; j < i; j++) {
                    for (double[] one : SUITS) {
                        for (double[] other : SUITS) {
                            if (touch(at[i], one, at[j], other, gap)) {
                                return false;
                            }
                        }
                    }
                }
            }
        }

        return true;
    }

    /** Two rectangles touch when no side of either separates them. */
    private static boolean touch(double[] a, double[] sizeA, double[] b, double[] sizeB, double gap) {
        double turn = Math.toRadians(b[2] - a[2]);
        double cos = Math.abs(Math.cos(turn));
        double sin = Math.abs(Math.sin(turn));
        double wideA = sizeA[0] / 2.0 + gap;
        double deepA = sizeA[1] / 2.0 + gap;
        double wideB = sizeB[0] / 2.0 + gap;
        double deepB = sizeB[1] / 2.0 + gap;
        return along(a, b, a[2], false) < wideA + wideB * cos + deepB * sin && along(a, b, a[2], true) < deepA + wideB * sin + deepB * cos
            && along(a, b, b[2], false) < wideB + wideA * cos + deepA * sin && along(a, b, b[2], true) < deepB + wideA * sin + deepA * cos;
    }

    private static double along(double[] a, double[] b, double yaw, boolean outwards) {
        double angle = Math.toRadians(yaw);
        double side = b[0] - a[0];
        double ahead = b[1] - a[1];
        return Math.abs(outwards ? side * Math.sin(angle) + ahead * Math.cos(angle) : side * Math.cos(angle) - ahead * Math.sin(angle));
    }

    /** Side, ahead and yaw after the given way along the track, clockwise from the middle of the front. */
    private static double[] track(double side, double ahead, double bend, double way) {
        double quarter = Math.PI / 2.0 * bend;
        double left = Mth.positiveModulo(way + side, length(side, ahead, bend));
        for (int face = 0; ; face++) {
            double half = face % 2 == 0 ? side : ahead;
            double other = face % 2 == 0 ? ahead : side;
            if (left <= 2.0 * half || face == 4) {
                return turned(left - half, other + bend, 90.0 * face, 0.0);
            }

            left -= 2.0 * half;
            if (left < quarter) {
                double angle = left / bend;
                return turned(half + bend * Math.sin(angle), other + bend * Math.cos(angle), 90.0 * face, Math.toDegrees(angle));
            }

            left -= quarter;
        }
    }

    private static double[] turned(double side, double ahead, double by, double more) {
        double cos = Math.round(Math.cos(Math.toRadians(by)));
        double sin = Math.round(Math.sin(Math.toRadians(by)));
        return new double[]{side * cos + ahead * sin, ahead * cos - side * sin, by + more};
    }

    public boolean row() {
        return this.row;
    }

    public int stations() {
        return this.stations;
    }

    /** Free at rest when there are more floors: there the suits change floor. */
    public int shaft() {
        return this.stations / 2;
    }

    public double straightSide() {
        return this.straightSide;
    }

    /** From the track to the nearest thing that may stand inside of it. */
    public double inside() {
        return this.bend - SUITS[1][1] / 2.0 - 0.08;
    }

    public double trackLength() {
        return this.row ? this.wide - 2.0 * END : length(this.straightSide, this.straightAhead, this.bend);
    }

    /** A point of the track, from 0 to 1 all the way around. */
    public Pose track(double part) {
        if (this.row) {
            return new Pose((part - 0.5) * this.trackLength(), 0.0, 0.0, 0.0F, 0.0, 0.0);
        }

        double[] at = track(this.straightSide, this.straightAhead, this.bend, part * this.trackLength());
        return new Pose(at[0], at[1], 0.0, (float)at[2], 0.0, 0.0);
    }

    private int perFloor(int floors) {
        return this.row || floors == 1 ? this.stations : this.stations - 1;
    }

    public int seats(int floors) {
        return this.perFloor(floors) * floors;
    }

    /** All suits move at the same time and at the same speed, the whole step long. */
    public boolean steady(int floors) {
        return !this.row && floors == 1;
    }

    private Pose at(double station, double y, double low, double high) {
        if (this.row) {
            return new Pose((station - (this.stations - 1) / 2.0) * this.pitch, 0.0, y, 0.0F, low, high);
        }

        double[] at = track(this.straightSide, this.straightAhead, this.bend, station * this.pitch);
        return new Pose(at[0], at[1], y, (float)at[2], low, high);
    }

    public static double floor(int floor) {
        return floor * STOREY + FLOOR;
    }

    private static double ease(double part) {
        double q = Mth.clamp(part, 0.0, 1.0);
        return q * q * (3.0 - 2.0 * q);
    }

    /**
     * The suit that is the given number of steps away from the front, on its way to being one less away. Slot 0 is the place of
     * honour, in the middle of the front on the ground floor. None while it is under the floor, two while it leaves at the
     * bottom of the shaft and comes back at the top.
     */
    public List<Pose> poses(int height, int slot, double step) {
        int floors = height / STOREY;
        int each = this.perFloor(floors);
        int seats = each * floors;
        double top = height - CROWN;
        int from = Math.floorMod(slot, seats);
        if (this.steady(floors)) {
            return List.of(this.at(from - step, FLOOR, FLOOR, top));
        }

        int first = this.row ? this.stations / 2 : each - this.shaft();
        int index = (from + first) % seats;
        int floor = index / each;
        int place = index % each;
        int next = Math.floorMod(floor - 1, floors);
        double y = floor(floor);
        if (this.row) {
            if (place > 0) {
                return List.of(this.at(place - ease((step - IN) / (OUT - IN)), y, y, top));
            }

            if (step < IN) {
                return List.of(this.at(0.0, y - ease(step / IN) * (TALL + 0.1), y, top));
            }

            return step < OUT ? List.of() : List.of(this.at(each - 1, floor(next) - (1.0 - ease((step - OUT) / (1.0 - OUT))) * (TALL + 0.1), floor(next), top));
        }

        int shaft = this.shaft();
        double leaving = ease((step - OUT) / (1.0 - OUT));
        if (place > 0) {
            return List.of(this.at(shaft + 1 + place - leaving, y, y, top));
        }

        if (step < IN) {
            return List.of(this.at(shaft + 1 - ease(step / IN), y, y, top));
        }

        if (step >= OUT) {
            return List.of(this.at(shaft - leaving, floor(next), floor(next), top));
        }

        double lift = (step - IN) / (OUT - IN);
        if (floor > 0) {
            return List.of(this.at(shaft, y - ease(lift) * STOREY, FLOOR, top));
        }

        // Out at the bottom, in again at the top.
        List<Pose> out = new ArrayList<>();
        if (lift < 0.5) {
            out.add(this.at(shaft, FLOOR - ease(2.0 * lift) * (TALL + 0.1), FLOOR, top));
        } else {
            out.add(this.at(shaft, Mth.lerp(ease(2.0 * lift - 1.0), top, floor(next)), FLOOR, top));
        }

        return out;
    }
}

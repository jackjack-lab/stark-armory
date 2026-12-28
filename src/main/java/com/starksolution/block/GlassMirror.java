package com.starksolution.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * What a sheet of glass shows of what stands in front of it, seen from an eye: every point mirrored behind the glass and
 * drawn flat where the line from the eye to it crosses the glass, cut at the edges of the sheet. Only geometry.
 */
public final class GlassMirror {
    private final Vec3 origin;
    private final Vec3 across;
    private final Vec3 up;
    private final Vec3 out;
    private final double left;
    private final double right;
    private final double low;
    private final double high;
    private final Vec3 eye;
    /** How far the eye stands in front of the glass. */
    private final double eyeAhead;

    /**
     * A sheet through origin, from left to right along across and from low to high along up; out is the side it is seen
     * from. The three directions are one block long and square to each other.
     */
    public GlassMirror(Vec3 origin, Vec3 across, Vec3 up, Vec3 out, double left, double right, double low, double high, Vec3 eye) {
        this.origin = origin;
        this.across = across;
        this.up = up;
        this.out = out;
        this.left = left;
        this.right = right;
        this.low = low;
        this.high = high;
        this.eye = eye;
        this.eyeAhead = this.ahead(eye);
    }

    /** Whether the eye is on the side the reflection is seen from. */
    public boolean seen() {
        return this.eyeAhead > 0.01;
    }

    /** How far a point stands in front of the glass; less than nothing behind it. */
    public double ahead(Vec3 point) {
        return point.subtract(this.origin).dot(this.out);
    }

    /** Where on the glass the eye sees the point mirrored, as {across, up}; null for a point behind the glass. */
    public double[] onGlass(Vec3 point) {
        double ahead = this.ahead(point);
        if (ahead <= 0.0 || !this.seen()) {
            return null;
        }

        Vec3 mirrored = point.subtract(this.out.scale(2.0 * ahead));
        Vec3 crossing = this.eye.add(mirrored.subtract(this.eye).scale(this.eyeAhead / (this.eyeAhead + ahead)));
        Vec3 along = crossing.subtract(this.origin);
        return new double[]{along.dot(this.across), along.dot(this.up)};
    }

    /** Whether a face with this outward normal turns toward the eye once mirrored. A face without a normal always does. */
    public boolean facesEye(Vec3 centre, Vec3 normal) {
        if (normal.lengthSqr() < 1.0E-6) {
            return true;
        }

        Vec3 mirroredCentre = centre.subtract(this.out.scale(2.0 * this.ahead(centre)));
        Vec3 mirroredNormal = normal.subtract(this.out.scale(2.0 * normal.dot(this.out)));
        return mirroredNormal.dot(this.eye.subtract(mirroredCentre)) > 0.0;
    }

    /**
     * The point the eye sees at x, y of the glass, brought that far in front of it along the line to the eye: the same
     * place on the screen, only nearer. What is nearer in the mirror can be brought nearer, so it hides what is behind it.
     */
    public Vec3 towardEye(double x, double y, double front) {
        Vec3 onGlass = this.origin.add(this.across.scale(x)).add(this.up.scale(y));
        return onGlass.add(this.eye.subtract(onGlass).scale(front / this.eyeAhead));
    }

    /**
     * The part of a flat polygon that falls on the glass. Every corner is {across, up, then anything carried along}: what
     * is carried is blended where an edge is cut.
     */
    public List<double[]> clip(List<double[]> polygon) {
        List<double[]> kept = cut(polygon, 0, this.left, true);
        kept = cut(kept, 0, this.right, false);
        kept = cut(kept, 1, this.low, true);
        return cut(kept, 1, this.high, false);
    }

    /** Keeps the side of a line where the coordinate on that axis is past the limit (above it or below it). */
    private static List<double[]> cut(List<double[]> polygon, int axis, double limit, boolean above) {
        int corners = polygon.size();
        List<double[]> kept = new ArrayList<>(corners + 2);
        for (int i = 0; i < corners; i++) {
            double[] from = polygon.get(i);
            double[] to = polygon.get((i + 1) % corners);
            boolean fromIn = above ? from[axis] >= limit : from[axis] <= limit;
            boolean toIn = above ? to[axis] >= limit : to[axis] <= limit;
            if (fromIn) {
                kept.add(from);
            }

            if (fromIn != toIn) {
                double t = (limit - from[axis]) / (to[axis] - from[axis]);
                double[] cut = new double[from.length];
                for (int k = 0; k < from.length; k++) {
                    cut[k] = from[k] + (to[k] - from[k]) * t;
                }

                cut[axis] = limit;
                kept.add(cut);
            }
        }

        return kept;
    }
}

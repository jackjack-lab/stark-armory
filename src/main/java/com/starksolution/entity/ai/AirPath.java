package com.starksolution.entity.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The way through the air for a suit that flies by itself: around corners and through doors, never through a wall. Points are middles of the body. */
public final class AirPath {
    private static final int MOST_NODES = 4000;
    private static final int REACH = 28;
    /** Ticks for one step of the way before it is looked for again. */
    private static final int PATIENCE = 25;
    private static final int REST = 20;
    private List<Vec3> way = List.of();
    private int next;
    private int age;
    private int rest;
    private Vec3 goal = Vec3.ZERO;
    private boolean lost;

    /** Where to head for now. */
    public Vec3 toward(Entity body, Vec3 center, Vec3 to, boolean blocked) {
        this.rest = Math.max(0, this.rest - 1);
        if (this.active() && (this.goal.distanceToSqr(to) > 9.0 || clear(body, center, to))) {
            this.way = List.of();
        }

        if (this.active()) {
            this.age++;
            while (this.active() && center.distanceToSqr(this.way.get(this.next)) < 0.36) {
                this.next++;
                this.age = 0;
            }

            if (this.active() && this.age <= PATIENCE) {
                // Straight on where there is nothing in between.
                while (this.next + 1 < this.way.size() && clear(body, center, this.way.get(this.next + 1))) {
                    this.next++;
                }

                return this.way.get(this.next);
            }
        }

        if (blocked && this.rest == 0) {
            this.rest = REST;
            this.goal = to;
            this.way = find(body, center, to);
            this.next = 0;
            this.age = 0;
            this.lost = this.way.isEmpty();
            if (this.lost) {
                // Looking everywhere for nothing is dear.
                this.rest = 3 * REST;
            }

            if (this.active()) {
                return this.way.get(0);
            }
        } else if (!blocked) {
            this.lost = false;
        }

        return to;
    }

    public boolean active() {
        return this.next < this.way.size();
    }

    /** The last time it was looked for there was no way at all. */
    public boolean lost() {
        return this.lost;
    }

    public static boolean fits(Entity body, Vec3 center) {
        return body.level().noCollision(null, around(body, center));
    }

    private static AABB around(Entity body, Vec3 center) {
        double half = body.getBbWidth() / 2.0;
        double high = body.getBbHeight() / 2.0;
        return new AABB(center.x - half, center.y - high, center.z - half, center.x + half, center.y + high, center.z + half).deflate(0.02);
    }

    /** Whether the whole body, not just its middle, gets there in a straight line. */
    public static boolean clear(Entity body, Vec3 from, Vec3 to) {
        double distance = from.distanceTo(to);
        if (distance > 48.0) {
            return false;
        }

        int steps = Math.max(1, (int)Math.ceil(distance / 0.4));
        for (int i = 1; i <= steps; i++) {
            if (!fits(body, from.lerp(to, (double)i / steps))) {
                return false;
            }
        }

        return true;
    }

    /** The farthest place toward a wish that can be reached from where somebody is: a place in the rock becomes the one in front of it. */
    public static Vec3 near(Entity body, Vec3 from, Vec3 wish) {
        double distance = from.distanceTo(wish);
        int steps = Math.max(1, (int)Math.ceil(distance / 0.4));
        Vec3 best = null;
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(wish, (double)i / steps);
            if (fits(body, at)) {
                best = at;
            } else if (best != null) {
                break;
            }
        }

        return best == null ? wish : best;
    }

    private record Node(BlockPos pos, double cost, double guess) {
    }

    /** One end of the search, looking for the other. */
    private static final class Front {
        private final Entity body;
        private final BlockPos middle;
        private final BlockPos from;
        private final BlockPos to;
        private final Map<BlockPos, BlockPos> before = new HashMap<>();
        private final Map<BlockPos, Double> costs = new HashMap<>();
        private final PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.guess, b.guess));

        private Front(Entity body, BlockPos middle, BlockPos from, BlockPos to) {
            this.body = body;
            this.middle = middle;
            this.from = from;
            this.to = to;
            this.open.add(new Node(from, 0.0, 0.0));
            this.costs.put(from, 0.0);
        }

        /** Looks at one more cell; true once it is the other end. */
        private boolean step() {
            Node node = this.open.poll();
            if (node.pos.equals(this.to)) {
                return true;
            }

            if (node.cost > this.costs.getOrDefault(node.pos, Double.MAX_VALUE)) {
                return false;
            }

            for (Direction side : Direction.values()) {
                BlockPos pos = node.pos.relative(side);
                double cost = node.cost + 1.0;
                if (cost < this.costs.getOrDefault(pos, Double.MAX_VALUE) && pos.closerThan(this.middle, REACH) && this.body.level().isLoaded(pos) && AirPath.open(this.body, pos)) {
                    this.costs.put(pos, cost);
                    this.before.put(pos, node.pos);
                    this.open.add(new Node(pos, cost, cost + 1.5 * Math.sqrt(pos.distSqr(this.to))));
                }
            }

            return false;
        }

        /** From the far end back to where this one began. */
        private List<BlockPos> back() {
            List<BlockPos> way = new ArrayList<>();
            for (BlockPos pos = this.to; pos != null; pos = this.before.get(pos)) {
                way.add(pos);
            }

            return way;
        }
    }

    /**
     * Empty if there is none within reach. It is looked for from both ends at once: whoever is in a room is soon out of its only door, while
     * from outside the door is one place among thousands. A closed room is known as soon as one end has nowhere left to go.
     */
    public static List<Vec3> find(Entity body, Vec3 from, Vec3 to) {
        BlockPos start = free(body, from);
        BlockPos end = free(body, to);
        if (start == null || end == null || !start.closerThan(end, REACH)) {
            return List.of();
        }

        Front there = new Front(body, start, start, end);
        Front here = new Front(body, start, end, start);
        for (int seen = 0; seen < MOST_NODES && !there.open.isEmpty() && !here.open.isEmpty(); seen += 2) {
            List<BlockPos> cells = null;
            if (there.step()) {
                cells = there.back();
                Collections.reverse(cells);
            } else if (here.step()) {
                cells = here.back();
            }

            if (cells != null) {
                List<Vec3> way = new ArrayList<>();
                cells.forEach(pos -> way.add(middle(body, pos)));
                way.add(near(body, middle(body, end), to));
                return way;
            }
        }

        return List.of();
    }

    /** The cell of a body, or one beside it if it does not fit there. */
    private static BlockPos free(Entity body, Vec3 center) {
        BlockPos at = BlockPos.containing(center.x, center.y - body.getBbHeight() / 2.0 + 0.2, center.z);
        if (fits(body, middle(body, at))) {
            return at;
        }

        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
            if ((best == null || pos.distToCenterSqr(center) < best.distToCenterSqr(center)) && fits(body, middle(body, pos))) {
                best = pos.immutable();
            }
        }

        return best;
    }

    /** The same as fits, but for a body no wider than a block empty cells are enough to know. */
    private static boolean open(Entity body, BlockPos feet) {
        if (body.getBbWidth() <= 1.0F) {
            boolean empty = true;
            for (int y = 0; y < body.getBbHeight() + 0.05F && empty; y++) {
                empty = body.level().getBlockState(feet.above(y)).getCollisionShape(body.level(), feet.above(y)).isEmpty();
            }

            if (empty) {
                return true;
            }
        }

        return fits(body, middle(body, feet));
    }

    private static Vec3 middle(Entity body, BlockPos feet) {
        return new Vec3(feet.getX() + 0.5, feet.getY() + 0.05 + body.getBbHeight() / 2.0, feet.getZ() + 0.5);
    }
}

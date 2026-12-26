package com.starksolution.energy;

import java.util.Arrays;
import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;

/**
 * Cuts a heap of reactor blocks into cuboids of at most 5x5x5. The biggest goes first; between equals the most compact,
 * then the lowest corner: the result depends only on where the blocks are, never on the order they were placed or loaded in.
 */
public final class ReactorShapes {
    public static final int MAX_SIDE = 5;
    /** Heaps bigger than this are first cut along a fixed grid, to keep the search short. */
    private static final int SEARCH_LIMIT = 512;
    private static final Comparator<BlockPos> ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getX);

    public record Cuboid(BlockPos origin, int x, int y, int z) {
        public int volume() {
            return this.x * this.y * this.z;
        }

        int from(Direction.Axis axis) {
            return this.origin.get(axis);
        }

        int size(Direction.Axis axis) {
            return axis.choose(this.x, this.y, this.z);
        }

        int longest() {
            return Math.max(this.x, Math.max(this.y, this.z));
        }

        /** The corner with the lowest coordinates comes first: that block leads the others. */
        public List<BlockPos> blocks() {
            List<BlockPos> blocks = new ArrayList<>(this.volume());
            for (int dy = 0; dy < this.y; dy++) {
                for (int dz = 0; dz < this.z; dz++) {
                    for (int dx = 0; dx < this.x; dx++) {
                        blocks.add(this.origin.offset(dx, dy, dz));
                    }
                }
            }

            return blocks;
        }
    }

    private ReactorShapes() {
    }

    public static List<Cuboid> split(Collection<BlockPos> heap) {
        return split(heap, MAX_SIDE);
    }

    /** The same with another largest side: the carousel uses it for what is left of its base. */
    public static List<Cuboid> split(Collection<BlockPos> heap, int side) {
        List<Cuboid> out = new ArrayList<>();
        if (heap.size() <= SEARCH_LIMIT) {
            search(heap, side, out);
        } else {
            Map<BlockPos, List<BlockPos>> cells = new TreeMap<>(ORDER);
            for (BlockPos pos : heap) {
                BlockPos cell = new BlockPos(Math.floorDiv(pos.getX(), side), Math.floorDiv(pos.getY(), side), Math.floorDiv(pos.getZ(), side));
                cells.computeIfAbsent(cell, k -> new ArrayList<>()).add(pos);
            }

            cells.values().forEach(cell -> search(cell, side, out));
        }

        return loosen(out);
    }

    /** A layer still being built on the side of a shape stays in single blocks until it covers that whole side. */
    private static List<Cuboid> loosen(List<Cuboid> found) {
        List<Cuboid> out = new ArrayList<>();
        for (Cuboid shape : found) {
            if (shape.volume() > 1 && found.stream().anyMatch(other -> other.volume() > shape.volume() && unfinished(shape, other))) {
                shape.blocks().forEach(pos -> out.add(new Cuboid(pos, 1, 1, 1)));
            } else {
                out.add(shape);
            }
        }

        return out;
    }

    /** One block thick, lying on a side of the other shape, inside its edges and smaller than it. */
    private static boolean unfinished(Cuboid layer, Cuboid shape) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            int from = layer.from(axis);
            boolean touching = layer.size(axis) == 1 && (from == shape.from(axis) - 1 || from == shape.from(axis) + shape.size(axis));
            boolean inside = true;
            boolean smaller = false;
            for (Direction.Axis side : Direction.Axis.values()) {
                if (side != axis) {
                    inside &= layer.from(side) >= shape.from(side) && layer.from(side) + layer.size(side) <= shape.from(side) + shape.size(side);
                    smaller |= layer.size(side) < shape.size(side);
                }
            }

            if (touching && inside && smaller) {
                return true;
            }
        }

        return false;
    }

    private static void search(Collection<BlockPos> heap, int side, List<Cuboid> out) {
        Set<BlockPos> left = new HashSet<>(heap);
        List<BlockPos> corners = new ArrayList<>(left);
        corners.sort(ORDER);
        while (!left.isEmpty()) {
            Cuboid best = null;
            for (BlockPos corner : corners) {
                best = grow(left, corner, side, best);
            }

            out.add(best);
            best.blocks().forEach(left::remove);
            corners.removeIf(pos -> !left.contains(pos));
        }
    }

    private static Cuboid grow(Set<BlockPos> left, BlockPos corner, int side, Cuboid best) {
        int[] rows = new int[side];
        Arrays.fill(rows, side);
        for (int y = 1; y <= side; y++) {
            int width = side;
            for (int z = 1; z <= side; z++) {
                int row = 0;
                while (row < rows[z - 1] && left.contains(corner.offset(row, y - 1, z - 1))) {
                    row++;
                }

                rows[z - 1] = row;
                width = Math.min(width, row);
                if (width == 0) {
                    break;
                }

                Cuboid found = new Cuboid(corner, width, y, z);
                if (best == null || found.volume() > best.volume() || found.volume() == best.volume() && found.longest() < best.longest()) {
                    best = found;
                }
            }

            if (rows[0] == 0) {
                break;
            }
        }

        return best;
    }
}

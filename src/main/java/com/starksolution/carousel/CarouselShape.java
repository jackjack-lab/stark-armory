package com.starksolution.carousel;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A carousel of blocks: the lowest corner, the size, and the side the suits are shown to. Longer than deep, it shows a long side. */
public record CarouselShape(BlockPos origin, int x, int z, int height, Direction front) {
    public static final int MOST = 9;
    public static final int LEAST = 3;

    public enum Part {
        /** The lowest corner: it turns the suits and holds the size. */
        CORE,
        /** A module that is a case. */
        SEAT,
        MODULE,
        POST,
        /** Nothing one can see: the room of the suits, which nobody can build in. */
        SPACE,
        SPACE_SEAT
    }

    public CarouselShape {
        origin = origin.immutable();
    }

    public static boolean possible(int x, int z, int height) {
        return Math.max(x, z) >= LEAST && Math.max(x, z) <= MOST && Math.min(x, z) >= 1 && height >= LEAST && height <= MOST;
    }

    /** The wished front, or the side next to it if that one is a short side. */
    public static Direction front(int x, int z, Direction wish) {
        return x == z || wish.getAxis() == (x > z ? Direction.Axis.Z : Direction.Axis.X) ? wish : wish.getClockWise();
    }

    public CarouselPlan plan() {
        return CarouselPlan.of(Math.max(this.x, this.z), Math.min(this.x, this.z));
    }

    public int floors() {
        return this.height / CarouselPlan.STOREY;
    }

    public int wide() {
        return Math.max(this.x, this.z);
    }

    public int deep() {
        return Math.min(this.x, this.z);
    }

    public int volume() {
        return this.x * this.z * this.height;
    }

    public int seats() {
        return this.plan().seats(this.floors());
    }

    public AABB box() {
        return new AABB(this.origin, this.origin.offset(this.x, this.height, this.z));
    }

    /** The middle of the base, on the ground. */
    public Vec3 middle() {
        return Vec3.atLowerCornerOf(this.origin).add(this.x / 2.0, 0.0, this.z / 2.0);
    }

    public boolean contains(BlockPos pos) {
        int dx = pos.getX() - this.origin.getX();
        int dy = pos.getY() - this.origin.getY();
        int dz = pos.getZ() - this.origin.getZ();
        return dx >= 0 && dx < this.x && dy >= 0 && dy < this.height && dz >= 0 && dz < this.z;
    }

    public boolean covers(CarouselShape other) {
        return this.contains(other.origin) && this.contains(other.origin.offset(other.x - 1, 0, other.z - 1));
    }

    public boolean meets(CarouselShape other) {
        return this.box().intersects(other.box());
    }

    /** The base first. */
    public Stream<BlockPos> cells() {
        return IntStream.range(0, this.volume()).mapToObj(i -> this.origin.offset(i % this.x, i / (this.x * this.z), i / this.x % this.z));
    }

    public Stream<BlockPos> base() {
        return this.cells().limit((long)this.x * this.z);
    }

    /** The column of a corner, base included. */
    public boolean corner(BlockPos pos) {
        int dx = pos.getX() - this.origin.getX();
        int dz = pos.getZ() - this.origin.getZ();
        return (dx == 0 || dx == this.x - 1) && (dz == 0 || dz == this.z - 1);
    }

    /** The blocks that count as cases, in the order of the seats. Upper floors use their own blocks as far as they go. */
    public List<BlockPos> seatBlocks() {
        int each = this.seats() / this.floors();
        List<BlockPos> out = new ArrayList<>(this.base().skip(1).limit(each).toList());
        for (int floor = 1; floor < this.floors(); floor++) {
            int low = this.origin.getY() + floor * CarouselPlan.STOREY;
            this.cells().filter(pos -> pos.getY() >= low && !this.corner(pos)).limit(each).forEach(out::add);
        }

        return out;
    }

    public BlockPos seatPos(int seat) {
        return this.seatBlocks().get(seat);
    }

    /** The round plate leaves the corners of a large square free to walk on. */
    public boolean solid(BlockPos pos) {
        if (this.x != this.z || this.floors() > 1) {
            return true;
        }

        double dx = Math.max(0.0, Math.abs(pos.getX() + 0.5 - this.middle().x) - 0.5);
        double dz = Math.max(0.0, Math.abs(pos.getZ() + 0.5 - this.middle().z) - 0.5);
        return dx * dx + dz * dz < Mth.square(this.x / 2.0 - 0.1);
    }

    public Part part(BlockPos pos, List<BlockPos> seats) {
        boolean seat = seats.contains(pos);
        if (pos.getY() == this.origin.getY()) {
            return pos.equals(this.origin) ? Part.CORE : seat ? Part.SEAT : Part.MODULE;
        }

        return this.corner(pos) ? Part.POST : seat ? Part.SPACE_SEAT : Part.SPACE;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", this.x);
        tag.putInt("Z", this.z);
        tag.putInt("Height", this.height);
        tag.putInt("Front", this.front.get2DDataValue());
        return tag;
    }

    @javax.annotation.Nullable
    public static CarouselShape load(BlockPos origin, CompoundTag tag) {
        int x = tag.getInt("X");
        int z = tag.getInt("Z");
        int height = tag.getInt("Height");
        return possible(x, z, height) ? new CarouselShape(origin, x, z, height, front(x, z, Direction.from2DDataValue(tag.getInt("Front")))) : null;
    }
}

package com.starkarmory.block.entity;

import com.starkarmory.block.HoloTableBlock;
import com.starkarmory.energy.ReactorGroup;
import com.starkarmory.energy.WirelessGrid;
import com.starkarmory.energy.WirelessReceiver;
import com.starkarmory.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Keeps the page it shows and what the reactors in range tell it. The suits are those of whoever looks. */
public class HoloTableBlockEntity extends StarkBlockEntity implements WirelessReceiver {
    public static final int SUITS = 0;
    public static final int MAP = 1;
    public static final int ENERGY = 2;
    public static final int MISSIONS = 3;
    public static final int PAGES = 4;
    private static final int MOST_REACTORS = 6;
    private static final int FORGET = 50;
    private int page;
    private List<Reactor> reactors = List.of();
    private final Map<BlockPos, Reactor> heard = new LinkedHashMap<>();
    private final Map<BlockPos, Long> heardAt = new LinkedHashMap<>();

    /** Energy in and out for each tick. */
    public record Reactor(int blocks, int stored, int capacity, int output, int spent) {
        public float ratio() {
            return this.capacity <= 0 ? 0.0F : (float)this.stored / this.capacity;
        }
    }

    public HoloTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOLO_TABLE.get(), pos, state);
    }

    public int page() {
        return this.page;
    }

    public void show(int next) {
        this.page = Math.floorMod(next, PAGES);
        this.sync();
    }

    public List<Reactor> reactors() {
        return this.reactors;
    }

    public Direction front() {
        return this.getBlockState().getValue(HoloTableBlock.FACING);
    }

    public Vec3 center() {
        return HoloTableBlock.center(this.worldPosition, this.front());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HoloTableBlockEntity table) {
        if (level.getGameTime() % 40L == 0L) {
            table.heardAt.values().removeIf(at -> level.getGameTime() - at > FORGET);
            table.heard.keySet().retainAll(table.heardAt.keySet());
            List<Reactor> now = new ArrayList<>(table.heard.values());
            now = now.size() > MOST_REACTORS ? List.copyOf(now.subList(0, MOST_REACTORS)) : List.copyOf(now);
            if (!now.equals(table.reactors)) {
                table.reactors = now;
                level.sendBlockUpdated(pos, state, state, 2);
            }
        }
    }

    @Override
    public int receiveWireless(int amount) {
        return 0;
    }

    @Override
    public void reactorNear(ReactorGroup reactor, int spent) {
        BlockPos at = BlockPos.containing(reactor.bounds().getCenter());
        this.heard.put(
            at,
            new Reactor(
                reactor.shape().volume(), reactor.energy().getEnergyStored(), reactor.energy().getMaxEnergyStored(), reactor.output(), spent / WirelessGrid.INTERVAL
            )
        );
        this.heardAt.put(at, this.level.getGameTime());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        WirelessGrid.join(this.level, this);
    }

    @Override
    public void setRemoved() {
        WirelessGrid.leave(this.level, this);
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Page", this.page);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.page = Math.floorMod(tag.getInt("Page"), PAGES);
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        tag.putInt("Page", this.page);
        ListTag list = new ListTag();
        for (Reactor reactor : this.reactors) {
            CompoundTag one = new CompoundTag();
            one.putIntArray("R", new int[]{reactor.blocks, reactor.stored, reactor.capacity, reactor.output, reactor.spent});
            list.add(one);
        }

        tag.put("Reactors", list);
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.page = tag.getInt("Page");
        List<Reactor> read = new ArrayList<>();
        ListTag list = tag.getList("Reactors", 10);
        for (int i = 0; i < list.size(); i++) {
            int[] r = list.getCompound(i).getIntArray("R");
            if (r.length == 5) {
                read.add(new Reactor(r[0], r[1], r[2], r[3], r[4]));
            }
        }

        this.reactors = read;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(2.0, 0.0, 2.0).expandTowards(0.0, 3.0, 0.0);
    }
}

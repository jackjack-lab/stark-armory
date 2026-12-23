package com.starkarmory.energy;

import com.starkarmory.block.ArcReactorBlock;
import com.starkarmory.block.ReactorTier;
import com.starkarmory.block.entity.ArcReactorBlockEntity;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.item.SuitArmorItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/**
 * Reactor blocks working as one. It lives only in memory: every block saves its own equal share of the energy, so a broken,
 * exploded or unloaded block leaves with exactly that, and the others put theirs together again.
 */
public final class ReactorGroup {
    private static final int FLOOD_LIMIT = 20000;
    private static final int PUSH_INTERVAL = 5;
    private static final int PUSH_PER_SIDE = 4000;
    private static final int SUIT_CHARGE = 4000;
    private static final int NEAR_CHARGE = 5000;
    private final Level level;
    private final ReactorShapes.Cuboid shape;
    private final ReactorTier tier;
    private final List<ArcReactorBlockEntity> members;
    private final List<BlockPos> chunks = new ArrayList<>();
    private final BlockEnergy energy;
    private long lastTick = Long.MIN_VALUE;
    private int shownCharge = -1;

    private ReactorGroup(Level level, ReactorShapes.Cuboid shape, ReactorTier tier, List<ArcReactorBlockEntity> members) {
        this.level = level;
        this.shape = shape;
        this.tier = tier;
        this.members = members;
        long stored = 0L;
        Map<Long, BlockPos> perChunk = new HashMap<>();
        for (ArcReactorBlockEntity member : members) {
            stored += member.stored();
            perChunk.putIfAbsent(ChunkPos.asLong(member.getBlockPos()), member.getBlockPos());
        }

        this.chunks.addAll(perChunk.values());
        int count = members.size();
        this.energy = new BlockEnergy((int)Math.min(Integer.MAX_VALUE, (long)tier.capacity() * count), 0, 8000 * count, this::changed);
        this.energy.set((int)Math.min(Integer.MAX_VALUE, stored));
    }

    /** Finds every reactor of the same level connected to this one and arranges them all. */
    public static void form(Level level, ArcReactorBlockEntity start) {
        ReactorTier tier = start.tier();
        Map<BlockPos, ArcReactorBlockEntity> heap = new HashMap<>();
        Deque<ArcReactorBlockEntity> open = new ArrayDeque<>();
        heap.put(start.getBlockPos(), start);
        open.add(start);
        while (!open.isEmpty() && heap.size() < FLOOD_LIMIT) {
            BlockPos at = open.poll().getBlockPos();
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (!heap.containsKey(next)
                    && level.isLoaded(next)
                    && level.getBlockEntity(next) instanceof ArcReactorBlockEntity other
                    && !other.isRemoved()
                    && other.tier() == tier) {
                    heap.put(next, other);
                    open.add(other);
                }
            }
        }

        heap.values().forEach(ArcReactorBlockEntity::leaveGroup);
        for (ReactorShapes.Cuboid shape : ReactorShapes.split(heap.keySet())) {
            List<ArcReactorBlockEntity> members = shape.blocks().stream().map(heap::get).toList();
            ReactorGroup group = new ReactorGroup(level, shape, tier, members);
            members.forEach(member -> member.join(group));
        }
    }

    /** Hands every block its share; whoever is still there will look for a new shape. */
    public void dissolve() {
        for (int i = 0; i < this.members.size(); i++) {
            this.members.get(i).leave(this.share(i));
        }
    }

    public int share(ArcReactorBlockEntity member) {
        return this.share(this.members.indexOf(member));
    }

    private int share(int index) {
        int stored = this.energy.getEnergyStored();
        int count = this.members.size();
        return stored / count + (index < stored % count ? 1 : 0);
    }

    /** Called by all the blocks, done once: so it works as long as any of them ticks. */
    public void tick() {
        long now = this.level.getGameTime();
        if (now != this.lastTick) {
            this.lastTick = now;
            this.energy.add(this.output());
            if (now % PUSH_INTERVAL == 0L) {
                this.push();
            }

            for (ArcReactorBlockEntity member : this.members) {
                if (!member.charging().isEmpty()) {
                    this.energy.take(SuitEnergy.receive(member.charging(), Math.min(SUIT_CHARGE, this.energy.getEnergyStored()), false));
                }
            }

            this.chargePlayers(now);
            int charge = Math.round(this.energy.ratio() * 4.0F);
            if (now % 10L == 0L && charge != this.shownCharge) {
                this.shownCharge = charge;
                this.master().refreshClient();
            }
        }
    }

    /** To whatever touches the outside, other reactors excluded. */
    private void push() {
        for (ArcReactorBlockEntity member : this.members) {
            for (Direction side : Direction.values()) {
                BlockPos next = member.getBlockPos().relative(side);
                if (this.energy.getEnergyStored() > 0 && !this.contains(next) && this.level.isLoaded(next)) {
                    BlockEntity neighbour = this.level.getBlockEntity(next);
                    if (neighbour != null && !(neighbour instanceof ArcReactorBlockEntity)) {
                        neighbour.getCapability(ForgeCapabilities.ENERGY, side.getOpposite()).ifPresent(target -> {
                            if (target.canReceive()) {
                                this.energy.take(target.receiveEnergy(Math.min(PUSH_PER_SIDE * PUSH_INTERVAL, this.energy.getEnergyStored()), false));
                            }
                        });
                    }
                }
            }
        }
    }

    /** Standing on the reactor charges fast, being near it slowly. */
    private void chargePlayers(long now) {
        for (Player player : this.level.getEntitiesOfClass(Player.class, this.bounds().inflate(2.5))) {
            if (player.onGround() && this.contains(player.getOnPos())) {
                this.charge(player, CommonConfig.ARC_REACTOR_FAST_CHARGE.get());
            } else if (now % 10L == 0L) {
                this.charge(player, NEAR_CHARGE);
            }
        }
    }

    private void charge(Player player, int amount) {
        this.energy.take(SuitEnergy.receive(player, Math.min(amount, this.energy.getEnergyStored()), false));
    }

    /** The highest reactor block above this one: there suits can hover while they charge. */
    public ArcReactorBlockEntity topOf(BlockPos pos) {
        int top = this.shape.origin().getY() + this.shape.y() - 1;
        return this.level.getBlockEntity(pos.atY(top)) instanceof ArcReactorBlockEntity reactor ? reactor : this.master();
    }

    public boolean contains(BlockPos pos) {
        BlockPos o = this.shape.origin();
        return pos.getX() >= o.getX() && pos.getX() < o.getX() + this.shape.x()
            && pos.getY() >= o.getY() && pos.getY() < o.getY() + this.shape.y()
            && pos.getZ() >= o.getZ() && pos.getZ() < o.getZ() + this.shape.z();
    }

    public AABB bounds() {
        return new AABB(this.shape.origin(), this.shape.origin().offset(this.shape.x(), this.shape.y(), this.shape.z()));
    }

    /** Swaps the core of all the blocks if there is enough material, else of this one only. Returns what it used. */
    public int upgrade(ArcReactorBlockEntity clicked, ReactorTier to, int available) {
        boolean all = available >= to.cost() * this.members.size();
        List<ArcReactorBlockEntity> chosen = all ? List.copyOf(this.members) : List.of(clicked);
        this.dissolve();
        for (ArcReactorBlockEntity member : chosen) {
            this.level.setBlock(member.getBlockPos(), member.getBlockState().setValue(ArcReactorBlock.TIER, to), 3);
        }

        return chosen.size() * to.cost();
    }

    /** Only the chunks have to know: the blocks work out their share when they are saved. */
    private void changed() {
        for (BlockPos pos : this.chunks) {
            this.level.blockEntityChanged(pos);
        }
    }

    public ArcReactorBlockEntity master() {
        return this.members.get(0);
    }

    public ReactorShapes.Cuboid shape() {
        return this.shape;
    }

    public ReactorTier tier() {
        return this.tier;
    }

    public int output() {
        return this.tier.output() * this.members.size();
    }

    public BlockEnergy energy() {
        return this.energy;
    }
}

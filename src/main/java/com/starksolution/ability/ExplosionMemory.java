package com.starksolution.ability;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.Tags.Blocks;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;

public final class ExplosionMemory {
    public static final int MEMORY_TICKS = 6000;
    private static final int MAX_ENTRIES = 8192;
    private static final Map<ResourceKey<Level>, LinkedHashMap<BlockPos, ExplosionMemory.Entry>> DESTROYED = new HashMap<>();

    private ExplosionMemory() {
    }

    public static void onDetonate(Detonate event) {
        if (event.getLevel() instanceof ServerLevel level && !event.getAffectedBlocks().isEmpty()) {
            LinkedHashMap<BlockPos, ExplosionMemory.Entry> destroyed = DESTROYED.computeIfAbsent(level.dimension(), k -> new LinkedHashMap<>());
            long now = level.getGameTime();

            for (BlockPos pos : event.getAffectedBlocks()) {
                BlockState state = level.getBlockState(pos);
                if (remembered(level, pos, state)) {
                    BlockPos key = pos.immutable();
                    destroyed.remove(key);
                    destroyed.put(key, new ExplosionMemory.Entry(state, now));
                }
            }

            trim(destroyed, now);
        }
    }

    private static boolean remembered(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir()
            && !state.hasBlockEntity()
            && !state.is(Blocks.ORES)
            && !state.is(net.minecraft.world.level.block.Blocks.TNT)
            && state.getFluidState().isEmpty()
            && state.getDestroySpeed(level, pos) >= 0.0F;
    }

    private static void trim(LinkedHashMap<BlockPos, ExplosionMemory.Entry> destroyed, long now) {
        Iterator<ExplosionMemory.Entry> it = destroyed.values().iterator();

        while (it.hasNext()) {
            ExplosionMemory.Entry entry = it.next();
            if (now - entry.time() <= 6000L && destroyed.size() <= 8192) {
                break;
            }

            it.remove();
        }
    }

    public static int rebuild(ServerPlayer player, double radius, int max) {
        ServerLevel level = player.serverLevel();
        LinkedHashMap<BlockPos, ExplosionMemory.Entry> destroyed = DESTROYED.get(level.dimension());
        if (destroyed != null && !destroyed.isEmpty()) {
            long now = level.getGameTime();
            trim(destroyed, now);
            double radiusSqr = radius * radius;
            int rebuilt = 0;
            Iterator<Map.Entry<BlockPos, ExplosionMemory.Entry>> it = destroyed.entrySet().iterator();

            while (it.hasNext() && rebuilt < max) {
                Map.Entry<BlockPos, ExplosionMemory.Entry> next = it.next();
                BlockPos pos = next.getKey();
                if (!(pos.distToCenterSqr(player.position()) > radiusSqr) && level.isLoaded(pos)) {
                    BlockState current = level.getBlockState(pos);
                    if (!current.isAir() && !current.canBeReplaced()) {
                        it.remove();
                    } else {
                        BlockState state = next.getValue().state();
                        if (state.canSurvive(level, pos) && level.isUnobstructed(state, pos, CollisionContext.empty())) {
                            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
                            level.setBlock(pos, state, 3);
                            if (ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
                                snapshot.restore(true, false);
                            } else {
                                it.remove();
                                if (++rebuilt <= 48) {
                                    level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.05);
                                    level.sendParticles(
                                        ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.05
                                    );
                                }
                            }
                        }
                    }
                }
            }

            return rebuilt;
        } else {
            return 0;
        }
    }

    public static void clear() {
        DESTROYED.clear();
    }

    private record Entry(BlockState state, long time) {
    }
}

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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.Tags.Blocks;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;

public final class ExplosionMemory {
    public static final int MEMORY_TICKS = 6000;
    private static final int MAX_ENTRIES = 8192;
    /** Blocks around a rebuilt place where its dropped item is looked for. */
    private static final double MATERIAL_REACH = 12.0;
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
            && !state.is(com.starksolution.registry.ModBlocks.SUIT_LIGHT.get())
            && !state.is(com.starksolution.registry.ModBlocks.DRONE_LIGHT.get())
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

    /** The explosion may have dropped the block as an item: outside creative, rebuilding uses up that item, from the ground or else from the inventory. */
    private static boolean takeMaterial(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (player.getAbilities().instabuild) {
            return true;
        }

        Item item = state.getBlock().asItem();
        if (item == Items.AIR) {
            return false;
        }

        for (ItemEntity dropped : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(MATERIAL_REACH), e -> e.isAlive() && e.getItem().is(item))) {
            dropped.getItem().shrink(1);
            if (dropped.getItem().isEmpty()) {
                dropped.discard();
            }

            return true;
        }

        Inventory inventory = player.getInventory();
        int slot = inventory.findSlotMatchingItem(new ItemStack(item));
        if (slot < 0) {
            return false;
        }

        inventory.removeItem(slot, 1);
        return true;
    }

    private static void giveBack(ServerPlayer player, BlockState state) {
        if (!player.getAbilities().instabuild) {
            ItemStack stack = new ItemStack(state.getBlock().asItem());
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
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
                        if (level.mayInteract(player, pos) && !player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())
                            && state.canSurvive(level, pos) && level.isUnobstructed(state, pos, CollisionContext.empty())
                            && takeMaterial(player, level, pos, state)) {
                            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
                            level.setBlock(pos, state, 3);
                            if (ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
                                snapshot.restore(true, false);
                                giveBack(player, state);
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

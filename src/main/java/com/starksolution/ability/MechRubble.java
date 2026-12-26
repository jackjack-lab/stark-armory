package com.starksolution.ability;

import com.starksolution.config.CommonConfig;
import com.starksolution.entity.MechEntity;
import com.starksolution.suit.SuitAccess;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;

/**
 * What the special attacks of a mech do to the ground. Only with a player at the controls: a machine on guard leaves the house alone.
 * Never touches blocks with something inside, blocks too hard for it, and protected land.
 */
public final class MechRubble {
    /** Shots that get further than this from the machine only leave sparks. */
    private static final double RANGE = 14.0;
    private static final int LOUD = 4;
    private static boolean crushing;

    private MechRubble() {
    }

    /** These blocks are not dug one by one: they cost no more energy than the attack. */
    public static boolean crushing() {
        return crushing;
    }

    /** A bowl under the feet, two blocks deep in the middle. */
    public static void crater(ServerPlayer pilot, Vec3 feet, double radius) {
        double reach = radius * CommonConfig.MECH_TERRAIN_SIZE.get();
        BlockPos center = BlockPos.containing(feet.x, feet.y - 0.5, feet.z);
        int far = (int)Math.ceil(reach);
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-far, -1, -far), center.offset(far, 0, far))) {
            double away = Math.hypot(pos.getX() - center.getX(), pos.getZ() - center.getZ());
            if (away <= (pos.getY() == center.getY() ? reach : reach * 0.55)) {
                blocks.add(pos.immutable());
            }
        }

        crush(pilot, blocks);
    }

    public static void ball(ServerPlayer pilot, Vec3 at, double radius) {
        double reach = radius * CommonConfig.MECH_TERRAIN_SIZE.get();
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at.subtract(reach, reach, reach)), BlockPos.containing(at.add(reach, reach, reach)))) {
            if (pos.getCenter().distanceTo(at) <= reach) {
                blocks.add(pos.immutable());
            }
        }

        crush(pilot, blocks);
    }

    /** The block in sight, if the arms get there. */
    public static void ahead(ServerPlayer pilot, double reach, double radius) {
        Vec3 eye = pilot.getEyePosition();
        BlockHitResult hit = pilot.level().clip(
            new ClipContext(eye, eye.add(pilot.getLookAngle().scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pilot)
        );
        if (hit.getType() == HitResult.Type.BLOCK) {
            ball(pilot, hit.getBlockPos().getCenter(), radius);
        }
    }

    /** A shot that hit something: it digs only if it left from a mech with its pilot inside, and not far away. */
    public static void shot(@Nullable Entity owner, Vec3 at, double radius) {
        if (owner instanceof ServerPlayer pilot && pilot.position().distanceTo(at) <= RANGE) {
            ball(pilot, at, radius);
        }
    }

    private static void crush(ServerPlayer pilot, List<BlockPos> blocks) {
        MechEntity mech = SuitAccess.drivenMech(pilot);
        if (mech == null || crushing || !CommonConfig.MECHS_BREAK_TERRAIN.get()) {
            return;
        }

        ServerLevel level = pilot.serverLevel();
        boolean drops = !pilot.getAbilities().instabuild;
        int broken = 0;
        crushing = true;
        try {
            for (BlockPos pos : blocks) {
                BlockState state = level.getBlockState(pos);
                if (!breaks(pilot, level, pos, state)) {
                    continue;
                }

                // All of them with their noise and splinters would be far too much.
                if (broken++ % LOUD == 0) {
                    level.destroyBlock(pos, drops, pilot);
                } else {
                    if (drops) {
                        Block.dropResources(state, level, pos, null, pilot, ItemStack.EMPTY);
                    }

                    level.setBlockAndUpdate(pos, state.getFluidState().createLegacyBlock());
                }
            }
        } finally {
            crushing = false;
        }
    }

    private static boolean breaks(ServerPlayer pilot, ServerLevel level, BlockPos pos, BlockState state) {
        float hardness = state.getDestroySpeed(level, pos);
        return !state.isAir()
            && !state.liquid()
            && !state.hasBlockEntity()
            && hardness >= 0.0F
            && hardness <= CommonConfig.MECH_TERRAIN_HARDNESS.get()
            && !state.is(BlockTags.NEEDS_DIAMOND_TOOL)
            && level.mayInteract(pilot, pos)
            && ForgeHooks.onBlockBreakEvent(level, pilot.gameMode.getGameModeForPlayer(), pilot, pos) != -1;
    }
}

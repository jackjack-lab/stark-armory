package com.starksolution.block;

import com.starksolution.registry.ModItems;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitCapabilities;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Armoured door of any size: neighbours move together. A badge opens it for a while, a strong blow for good. */
public class AcheronDoorBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty BROKEN = BooleanProperty.create("broken");
    public static final IntegerProperty DENTS = IntegerProperty.create("dents", 0, 2);
    private static final int OPEN_TICKS = 100;
    private static final int MOST = 64;
    private static final VoxelShape ALONG_X = box(0.0, 0.0, 5.0, 16.0, 16.0, 11.0);
    private static final VoxelShape ALONG_Z = box(5.0, 0.0, 0.0, 11.0, 16.0, 16.0);
    private static final VoxelShape SILL_X = box(0.0, 0.0, 5.0, 16.0, 1.0, 11.0);
    private static final VoxelShape SILL_Z = box(5.0, 0.0, 0.0, 11.0, 1.0, 16.0);

    public AcheronDoorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(OPEN, false).setValue(BROKEN, false).setValue(DENTS, 0));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(AXIS, OPEN, BROKEN, DENTS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(BROKEN)) {
            return Shapes.empty();
        }

        boolean x = state.getValue(AXIS) == Direction.Axis.X;
        return state.getValue(OPEN) ? x ? SILL_X : SILL_Z : x ? ALONG_X : ALONG_Z;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : this.getShape(state, level, pos, context);
    }

    /** Broken doors come from older worlds: nothing is seen of them, and they go away by themselves. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(BROKEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return state.getValue(BROKEN) || super.canBeReplaced(state, context);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(BROKEN);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
    }

    /** The Consortium's own plan their way through it: it opens when they reach it. */
    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return true;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(OPEN) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel server) {
            if (player.getInventory().contains(ModItems.ACHERON_BADGE.get().getDefaultInstance())) {
                open(server, pos);
            } else {
                player.displayClientMessage(Component.translatable("message.starkarmory.door.locked"), true);
                server.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.6F);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Fists of a whole suit dent it: the third blow brings it down. */
    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server && !state.getValue(OPEN) && SuitCapabilities.fullSuit(player) != null) {
            int dents = state.getValue(DENTS) + 1;
            server.playSound(null, pos, ModSounds.HEAVY_PUNCH.get(), SoundSource.BLOCKS, 1.0F, 0.8F + 0.1F * dents);
            if (dents > 2) {
                force(server, pos);
            } else {
                group(server, pos).forEach(at -> server.setBlock(at, server.getBlockState(at).setValue(DENTS, dents), UPDATE_CLIENTS));
            }
        }
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (level instanceof ServerLevel server) {
            force(server, pos);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN) || state.getValue(BROKEN)) {
            return;
        }

        Set<BlockPos> group = group(level, pos);
        if (group.stream().anyMatch(at -> !level.getEntitiesOfClass(LivingEntity.class, new AABB(at)).isEmpty())) {
            level.scheduleTick(pos, this, 20);
            return;
        }

        group.forEach(at -> level.setBlockAndUpdate(at, level.getBlockState(at).setValue(OPEN, false)));
        level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.8F, 0.6F);
    }

    /** Opens the whole door for five seconds. */
    public static void open(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof AcheronDoorBlock door && !state.getValue(OPEN)) {
            group(level, pos).forEach(at -> level.setBlockAndUpdate(at, level.getBlockState(at).setValue(OPEN, true)));
            // Each piece on its own: the door has to close even if one of them is taken away meanwhile.
            group(level, pos).forEach(at -> level.scheduleTick(at, door, OPEN_TICKS));
            level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.8F, 0.6F);
        }
    }

    /** The whole door is blown to pieces: nothing stays in the opening. */
    public static void force(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof AcheronDoorBlock && !state.getValue(BROKEN)) {
            for (BlockPos at : group(level, pos)) {
                level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 24, 0.35, 0.35, 0.35, 0.15);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.02);
            }

            level.playSound(null, pos, ModSounds.SHIELD_BREAK.get(), SoundSource.BLOCKS, 1.4F, 0.5F);
        }
    }

    /** A strong blow landed here: any door within reach gives way. */
    public static void blast(Level level, Vec3 at, double radius) {
        if (level instanceof ServerLevel server) {
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at.subtract(radius, radius, radius)), BlockPos.containing(at.add(radius, radius, radius)))) {
                if (server.getBlockState(pos).getBlock() instanceof AcheronDoorBlock) {
                    force(server, pos.immutable());
                }
            }
        }
    }

    private static Set<BlockPos> group(ServerLevel level, BlockPos start) {
        return group(level, start, AXIS);
    }

    /** All the blocks of the door this one belongs to. */
    static Set<BlockPos> group(ServerLevel level, BlockPos start, EnumProperty<Direction.Axis> axis) {
        BlockState state = level.getBlockState(start);
        Set<BlockPos> group = new LinkedHashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        open.add(start.immutable());
        while (!open.isEmpty() && group.size() < MOST) {
            BlockPos pos = open.poll();
            BlockState here = level.getBlockState(pos);
            if (here.is(state.getBlock()) && here.getValue(axis) == state.getValue(axis) && group.add(pos)) {
                for (Direction side : Direction.values()) {
                    open.add(pos.relative(side));
                }
            }
        }

        return group;
    }
}

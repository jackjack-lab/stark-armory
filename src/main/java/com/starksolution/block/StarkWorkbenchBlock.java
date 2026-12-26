package com.starksolution.block;

import com.starksolution.block.entity.StarkWorkbenchBlockEntity;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.research.Research;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class StarkWorkbenchBlock extends MachineBlock {
    private static final VoxelShape TABLE = Shapes.or(Block.box(1.0, 0.0, 1.0, 15.0, 12.0, 15.0), Block.box(0.0, 12.0, 0.0, 16.0, 15.0, 16.0));
    private final boolean crude;

    public StarkWorkbenchBlock(Properties properties, boolean crude) {
        super(properties);
        this.crude = crude;
    }

    public boolean crude() {
        return this.crude;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.crude ? Shapes.block() : TABLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StarkWorkbenchBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.STARK_WORKBENCH.get(), StarkWorkbenchBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof StarkWorkbenchBlockEntity bench) {
            Research.sync(serverPlayer);
            NetworkHooks.openScreen(serverPlayer, bench, buf -> {
                buf.writeBlockPos(pos);
                buf.writeBoolean(this.crude);
            });
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

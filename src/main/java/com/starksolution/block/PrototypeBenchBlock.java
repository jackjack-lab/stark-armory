package com.starksolution.block;

import com.starksolution.block.entity.PrototypeBenchBlockEntity;
import com.starksolution.client.screen.PrototypeBenchScreen;
import com.starksolution.gadget.GadgetTrials;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Where gadgets are born. */
public class PrototypeBenchBlock extends MachineBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0.0, 10.0, 0.0, 16.0, 13.0, 16.0), Block.box(1.0, 0.0, 1.0, 15.0, 10.0, 15.0));

    public PrototypeBenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PrototypeBenchBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PrototypeBenchScreen.open(pos));
        } else if (player instanceof ServerPlayer server) {
            GadgetTrials.sync(server, 0);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

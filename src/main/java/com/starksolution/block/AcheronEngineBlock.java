package com.starksolution.block;

import com.starksolution.block.entity.AcheronEngineBlockEntity;
import com.starksolution.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

/** What keeps the islands up: a jet that comes out below. Nine of them in a square make a single big one. Redstone turns it off. */
public class AcheronEngineBlock extends BaseEntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public AcheronEngineBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    /** Blocks across of the jet that starts here: 3 in the middle of a square of nine, 0 on its border, 1 for the others. */
    public static int width(BlockGetter level, BlockPos pos) {
        if (square(level, pos)) {
            return 3;
        }

        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (level.getBlockState(near).getBlock() instanceof AcheronEngineBlock && square(level, near)) {
                return 0;
            }
        }

        return 1;
    }

    private static boolean square(BlockGetter level, BlockPos middle) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (!(level.getBlockState(middle.offset(x, 0, z)).getBlock() instanceof AcheronEngineBlock)) {
                    return false;
                }
            }
        }

        return true;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(LIT, !context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        boolean lit = !level.hasNeighborSignal(pos);
        if (!level.isClientSide && state.getValue(LIT) != lit) {
            level.setBlock(pos, state.setValue(LIT, lit), UPDATE_CLIENTS);
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AcheronEngineBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.ACHERON_ENGINE.get(), AcheronEngineBlockEntity::tick);
    }

}

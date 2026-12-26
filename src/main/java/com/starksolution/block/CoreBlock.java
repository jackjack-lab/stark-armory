package com.starksolution.block;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import com.starksolution.assistant.Assistant;
import com.starksolution.protocol.CoreTerminal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class CoreBlock extends MachineBlock {
    public CoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MutableComponent getName() {
        return Component.translatable(this.getDescriptionId(), Assistant.shownName());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            CoreTerminal.open(serverPlayer, pos);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

package com.starksolution.block;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The head of a boss on its stand. A click, and for a moment it sounds as if it were still there. */
public class TrophyBlock extends AcheronScreenBlock {
    private static final VoxelShape SHAPE = box(2.0, 0.0, 2.0, 14.0, 15.0, 14.0);
    private final AcheronKind kind;

    public TrophyBlock(AcheronKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel server) {
            server.playSound(null, pos, ModSounds.BOSS_PHASE.get(), SoundSource.BLOCKS, 0.6F, this.kind == AcheronKind.FLOCK ? 1.5F : 1.1F);
            server.sendParticles(this.kind == AcheronKind.SMELTER ? ParticleTypes.LAVA : ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 12, 0.25, 0.2, 0.25, 0.0);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

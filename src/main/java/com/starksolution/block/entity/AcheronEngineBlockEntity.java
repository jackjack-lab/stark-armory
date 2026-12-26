package com.starksolution.block.entity;

import com.starksolution.acheron.AcheronMob;
import com.starksolution.block.AcheronEngineBlock;
import com.starksolution.config.CommonConfig;
import com.starksolution.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Knows how wide and how long the jet is; whoever is in it burns. */
public class AcheronEngineBlockEntity extends BlockEntity {
    private static final int EVERY = 10;
    private static final int BIG = 9;
    private static final int SMALL = 4;
    private int width;
    private int length;

    public AcheronEngineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ACHERON_ENGINE.get(), pos, state);
    }

    /** Blocks across, 0 when no jet starts here. */
    public int width() {
        return this.width;
    }

    /** Free blocks below, at most as many as the jet is long. */
    public int length() {
        return this.length;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, AcheronEngineBlockEntity engine) {
        long time = level.getGameTime() + (pos.asLong() & 0xFFL);
        if (time % EVERY != 0L) {
            return;
        }

        engine.width = state.getValue(AcheronEngineBlock.LIT) ? AcheronEngineBlock.width(level, pos) : 0;
        engine.length = engine.width == 0 ? 0 : free(level, pos, engine.width == 3 ? BIG : SMALL);
        if (engine.length == 0) {
            return;
        }

        if (level.isClientSide) {
            engine.roar(level, time);
            return;
        }

        float damage = CommonConfig.ENGINE_JET_DAMAGE.get().floatValue();
        double side = engine.width / 2.0;
        AABB jet = new AABB(pos.getX() + 0.5 - side, pos.getY() - engine.length, pos.getZ() + 0.5 - side, pos.getX() + 0.5 + side, pos.getY(), pos.getZ() + 0.5 + side);
        if (damage > 0.0F) {
            for (LivingEntity burnt : level.getEntitiesOfClass(LivingEntity.class, jet, entity -> !(entity instanceof AcheronMob) && !entity.isSpectator())) {
                if (burnt.hurt(level.damageSources().inFire(), damage)) {
                    burnt.setSecondsOnFire(2);
                }

                burnt.push(0.0, -0.3, 0.0);
            }
        }
    }

    private static int free(Level level, BlockPos pos, int most) {
        int free = 0;
        while (free < most && !level.getBlockState(pos.below(free + 1)).blocksMotion()) {
            free++;
        }

        return free;
    }

    private void roar(Level level, long time) {
        BlockPos pos = this.worldPosition;
        for (int i = 0; i < this.width; i++) {
            level.addParticle(
                level.getFluidState(pos.below()).isEmpty() ? ParticleTypes.CLOUD : ParticleTypes.BUBBLE,
                pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * this.width, pos.getY() - this.length + 0.3, pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * this.width,
                (level.random.nextDouble() - 0.5) * 0.1, -0.12, (level.random.nextDouble() - 0.5) * 0.1
            );
        }

        if (time % (EVERY * 3) == 0L) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() - 1.0, pos.getZ() + 0.5, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, this.width == 3 ? 2.0F : 0.7F, 0.5F, false);
        }
    }

    /** The jet hangs out of the block. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(1.5, 0.0, 1.5).expandTowards(0.0, -BIG - 1.0, 0.0);
    }
}

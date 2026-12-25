package com.starkarmory.acheron.base;

import com.starkarmory.acheron.AcheronKind;
import com.starkarmory.acheron.AcheronMob;
import com.starkarmory.block.AcheronConsoleBlock;
import com.starkarmory.block.entity.AcheronConsoleBlockEntity;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModEntities;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Puts a base down around its center, or only the part of it inside a box while a world is made. */
public final class BaseBuilder {
    private static final int FLAGS = 2;
    private final ServerLevelAccessor level;
    private final BlockPos center;
    @Nullable
    private final BoundingBox clip;
    private final RandomSource random;
    private final BaseKind kind;

    public BaseBuilder(ServerLevelAccessor level, BlockPos center, @Nullable BoundingBox clip, RandomSource random, BaseKind kind) {
        this.level = level;
        this.center = center;
        this.clip = clip;
        this.random = random;
        this.kind = kind;
    }

    @Nullable
    private BlockPos at(int x, int y, int z) {
        BlockPos pos = this.center.offset(x, y, z);
        return (this.clip == null || this.clip.isInside(pos)) && !this.level.isOutsideBuildHeight(pos) ? pos : null;
    }

    public void set(int x, int y, int z, BlockState state) {
        BlockPos pos = this.at(x, y, z);
        if (pos != null) {
            this.level.setBlock(pos, state, FLAGS);
        }
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    this.set(x, y, z, state);
                }
            }
        }
    }

    public void room(int x0, int y0, int z0, int x1, int y1, int z1, BlockState shell) {
        this.box(x0, y0, z0, x1, y1, z1, shell);
        this.box(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, Blocks.AIR.defaultBlockState());
    }

    public void disc(int cx, int y, int cz, double radius, BlockState state) {
        int reach = (int)Math.ceil(radius);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (x * x + z * z <= radius * radius) {
                    this.set(cx + x, y, cz + z, state);
                }
            }
        }
    }

    /** Down from here to the ground, so that nothing hangs over a slope. */
    public void footing(int x, int y, int z, int depth, BlockState state) {
        for (int i = 0; i < depth; i++) {
            BlockPos pos = this.at(x, y - i, z);
            if (pos == null || this.level.getBlockState(pos).isSolid()) {
                return;
            }

            this.level.setBlock(pos, state, FLAGS);
        }
    }

    public void chest(int x, int y, int z, Direction facing) {
        BlockPos pos = this.at(x, y, z);
        if (pos != null) {
            this.level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), FLAGS);
            RandomizableContainerBlockEntity.setLootTable(this.level, this.random, pos, this.kind.loot());
        }
    }

    /** arena: blocks to the south of the console where its boss appears. */
    public void console(int x, int y, int z, int arena) {
        BlockPos pos = this.at(x, y, z);
        if (pos != null) {
            this.level.setBlock(pos, ModBlocks.ACHERON_CONSOLE.get().defaultBlockState().setValue(AcheronConsoleBlock.FACING, Direction.SOUTH), FLAGS);
            if (this.level.getBlockEntity(pos) instanceof AcheronConsoleBlockEntity console) {
                console.setup(this.kind, arena);
            }
        }
    }

    /** round: the points it walks between while everything is quiet, none for whoever stays where it is. */
    public void guard(int x, int y, int z, AcheronKind kind, int[]... round) {
        BlockPos pos = this.at(x, y, z);
        AcheronMob mob = pos == null ? null : ModEntities.acheron(kind).create(this.level.getLevel());
        if (mob != null) {
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.random.nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
            mob.setPersistenceRequired();
            mob.patrol(Arrays.stream(round).map(point -> this.center.offset(point[0], point[1], point[2])).toList());
            this.level.addFreshEntityWithPassengers(mob);
        }
    }
}

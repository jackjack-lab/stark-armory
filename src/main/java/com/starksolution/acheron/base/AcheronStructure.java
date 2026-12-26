package com.starksolution.acheron.base;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starksolution.config.CommonConfig;
import com.starksolution.registry.ModStructures;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraftforge.common.world.PieceBeardifierModifier;

/** Only new chunks can hold one: what players have already seen or built stays as it is. */
public class AcheronStructure extends Structure {
    public static final Codec<AcheronStructure> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(settingsCodec(instance), BaseKind.CODEC.fieldOf("base").forGetter(structure -> structure.kind)).apply(instance, AcheronStructure::new)
    );
    private static final int DEPTH = 34;
    private static final int ALTITUDE = 75;
    private static final int SLOPE = 12;
    private final BaseKind kind;

    public AcheronStructure(StructureSettings settings, BaseKind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!CommonConfig.ACHERON_BASES.get()) {
            return Optional.empty();
        }

        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int ground = height(context, x, z);
        int shaft = 0;
        int y;
        switch (this.kind) {
            case OUTPOST -> {
                int level = level(context, x, z, 20);
                if (level < 0) {
                    return Optional.empty();
                }

                y = level;
            }
            case FACTORY -> {
                // The yard wants flat land; the hall wants rock over its ceiling.
                int top = level(context, x, z + (FactoryPlan.YARD_NORTH + FactoryPlan.YARD_SOUTH) / 2, 15);
                if (top < 0) {
                    return Optional.empty();
                }

                int least = Math.min(ground, top);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    least = Math.min(least, height(context, x + side.getStepX() * 30, z + side.getStepZ() * 24));
                }

                y = Math.max(context.heightAccessor().getMinBuildHeight() + 12, least - DEPTH);
                shaft = top - y;
                if (shaft < 28) {
                    return Optional.empty();
                }
            }
            case STATION -> {
                int floor = bed(context, x, z);
                if (floor < 0) {
                    return Optional.empty();
                }

                y = floor;
            }
            default -> y = Math.min(Math.max(ground + ALTITUDE, 150), context.heightAccessor().getMaxBuildHeight() - 30);
        }

        BlockPos center = new BlockPos(x, y, z);
        int up = shaft;
        BaseLook look = BaseLook.of(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), context.randomState().sampler()));
        BasePlan plan = BasePlan.fresh(context.random().nextLong(), look);
        return Optional.of(new GenerationStub(center, pieces -> pieces.addPiece(new Piece(this.kind, center, up, plan))));
    }

    /** Halfway between the lowest and the highest point around here; -1 where it is too steep or under water. */
    private static int level(GenerationContext context, int x, int z, int reach) {
        int least = Integer.MAX_VALUE;
        int most = Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {
            int corner = height(context, x + (i % 3 - 1) * reach, z + (i / 3 - 1) * reach);
            least = Math.min(least, corner);
            most = Math.max(most, corner);
        }

        return most - least > SLOPE || least < context.chunkGenerator().getSeaLevel() ? -1 : (least + most) / 2;
    }

    /** The bottom of the sea, where it is flat enough and deep enough for the whole station; -1 elsewhere. */
    private static int bed(GenerationContext context, int x, int z) {
        int least = Integer.MAX_VALUE;
        int most = Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {
            int bed = context.chunkGenerator().getFirstOccupiedHeight(x + (i % 3 - 1) * 28, z + 11 + (i / 3 - 1) * 24, Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            least = Math.min(least, bed);
            most = Math.max(most, bed);
        }

        int floor = (least + most) / 2;
        return most - least > SLOPE || floor > context.chunkGenerator().getSeaLevel() - StationPlan.DEEP ? -1 : floor;
    }

    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.ACHERON_BASE.get();
    }

    /** The whole base: every chunk builds its own slice of it. */
    public static class Piece extends StructurePiece implements PieceBeardifierModifier {
        private final BasePlan plan;
        private final BaseKind kind;
        private final BlockPos center;
        private final int shaft;

        public Piece(BaseKind kind, BlockPos center, int shaft, BasePlan plan) {
            super(ModStructures.ACHERON_PIECE.get(), 0, box(kind, center, shaft, plan));
            this.plan = plan;
            this.kind = kind;
            this.center = center;
            this.shaft = shaft;
        }

        public Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(ModStructures.ACHERON_PIECE.get(), tag);
            this.kind = BaseKind.valueOf(tag.getString("Base"));
            this.center = NbtUtils.readBlockPos(tag.getCompound("Center"));
            this.shaft = tag.getInt("Shaft");
            this.plan = BasePlan.load(tag);
        }

        private static BoundingBox box(BaseKind kind, BlockPos center, int shaft, BasePlan plan) {
            return plan.reach(kind, shaft).moved(center.getX(), center.getY(), center.getZ());
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putString("Base", this.kind.name());
            tag.put("Center", NbtUtils.writeBlockPos(this.center));
            tag.putInt("Shaft", this.shaft);
            this.plan.save(tag);
        }

        @Override
        public void postProcess(
            WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox slice, ChunkPos chunk, BlockPos pivot
        ) {
            this.plan.build(new BaseBuilder(level, this.center, slice, random, this.kind), this.kind, this.shaft);
        }

        public BasePlan plan() {
            return this.plan;
        }

        /** The land is levelled at the floor, not at the bottom of the cellar. */
        @Override
        public BoundingBox getBeardifierBox() {
            BoundingBox levelled = this.plan.levelled(this.kind, this.shaft);
            return levelled == null ? this.boundingBox : levelled.moved(this.center.getX(), this.center.getY(), this.center.getZ());
        }

        @Override
        public TerrainAdjustment getTerrainAdjustment() {
            return this.kind == BaseKind.OUTPOST || this.kind != BaseKind.PLATFORM && this.plan.redrawn(this.kind) ? TerrainAdjustment.BEARD_THIN : TerrainAdjustment.NONE;
        }

        @Override
        public int getGroundLevelDelta() {
            return 0;
        }
    }
}

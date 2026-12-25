package com.starkarmory.acheron.base;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.registry.ModStructures;
import java.util.Optional;
import net.minecraft.core.BlockPos;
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
                int least = ground;
                int most = ground;
                for (int i = 0; i < 9; i++) {
                    int corner = height(context, x + (i % 3 - 1) * 20, z + (i / 3 - 1) * 20);
                    least = Math.min(least, corner);
                    most = Math.max(most, corner);
                }

                if (most - least > SLOPE || least < context.chunkGenerator().getSeaLevel()) {
                    return Optional.empty();
                }

                y = (least + most) / 2;
            }
            case FACTORY -> {
                int top = height(context, x, z + AcheronBases.SHAFT);
                y = Math.max(context.heightAccessor().getMinBuildHeight() + 12, Math.min(ground, top) - DEPTH);
                shaft = top - y;
                if (top < context.chunkGenerator().getSeaLevel() || shaft < 20) {
                    return Optional.empty();
                }
            }
            default -> y = Math.min(Math.max(ground + ALTITUDE, 150), context.heightAccessor().getMaxBuildHeight() - 30);
        }

        BlockPos center = new BlockPos(x, y, z);
        int up = shaft;
        BaseLook look = BaseLook.of(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), context.randomState().sampler()));
        BasePlan plan = BasePlan.fresh(context.random().nextLong(), look);
        return Optional.of(new GenerationStub(center, pieces -> pieces.addPiece(new Piece(this.kind, center, up, plan))));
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
            int r = plan.radius(kind);
            return new BoundingBox(
                center.getX() - r, center.getY() + plan.low(kind), center.getZ() - r, center.getX() + r, center.getY() + Math.max(plan.high(kind), shaft + 6), center.getZ() + (plan.redrawn(kind) ? OutpostPlan.ROAD : r)
            );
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
            if (!this.plan.redrawn(this.kind)) {
                return this.boundingBox;
            }

            return new BoundingBox(this.center.getX() - 24, this.center.getY() + 1, this.center.getZ() - 24, this.center.getX() + 24, this.center.getY() + 18, this.center.getZ() + 24);
        }

        @Override
        public TerrainAdjustment getTerrainAdjustment() {
            return this.kind == BaseKind.OUTPOST ? TerrainAdjustment.BEARD_THIN : TerrainAdjustment.NONE;
        }

        @Override
        public int getGroundLevelDelta() {
            return 0;
        }
    }
}

package com.starksolution.acheron.base;

import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.block.AcheronConsoleBlock;
import com.starksolution.block.entity.AcheronConsoleBlockEntity;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModEntities;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import com.starksolution.block.AcheronVaultBlock;
import com.starksolution.block.AcheronVaultDoorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Puts a base down around its center, or only the part of it inside a box while a world is made. */
public final class BaseBuilder {
    /** As a world does it while it is made: nothing looks at its neighbours, every shape is the drawn one. */
    private static final int FLAGS = 2 | 16;
    public static final net.minecraft.resources.ResourceLocation VAULT_LOOT = com.starksolution.StarkSolution.id("chests/acheron_vault");
    private final ServerLevelAccessor level;
    private final BlockPos center;
    @Nullable
    private final BoundingBox clip;
    private final RandomSource random;
    private final BaseKind kind;
    /** Points to be able to walk to, with their names. */
    private final Map<String, BlockPos> marks = new LinkedHashMap<>();
    private Map<Block, Block[]> mixes = Map.of();
    private long seed;
    private boolean flip;
    private int version;
    private boolean sea;
    @Nullable
    private BoundingBox reach;

    /** Everything that is left to chance comes from here: every slice of a base must draw the same. flip: east becomes west. */
    public void vary(long seed, boolean flip) {
        this.seed = seed;
        this.flip = flip;
    }

    /** Which drawing this is: older ones do not get what came later. */
    public void version(int version) {
        this.version = version;
    }

    /** From here on every empty block is a block of water. */
    public void sea(boolean sea) {
        this.sea = sea;
    }

    /** Whether there is water and nothing else; false outside this slice. */
    public boolean wet(int x, int y, int z) {
        BlockPos pos = this.at(x, y, z);
        return pos != null && this.level.getBlockState(pos).is(Blocks.WATER);
    }

    /** From here on the blocks of this palette are mixed with others like them. */
    public void dress(BasePalette palette) {
        this.mixes = palette.mixes();
    }

    /** Small patches of two blocks, broken here and there: noise on every single block would look like sand. */
    private BlockState mixed(int x, int y, int z, BlockState state) {
        Block[] others = this.mixes.get(state.getBlock());
        if (others == null) {
            return state;
        }

        int roll = this.pick(x, y, z, 4) == 0 ? this.pick(x + 512, y, z, others.length) : this.pick(Math.floorDiv(x, 2), y + 512, Math.floorDiv(z, 2), others.length);
        return others[roll].withPropertiesOf(state);
    }

    /** A number below most, always the same for the same place. */
    public int pick(int x, int y, int z, int most) {
        return RandomSource.create(this.seed ^ Mth.getSeed(x, y, z)).nextInt(most);
    }

    public void mark(String name, int x, int y, int z) {
        String key = name;
        for (int i = 2; this.marks.containsKey(key); i++) {
            key = name + i;
        }

        this.marks.put(key, this.turned(x, y, z));
    }

    public Map<String, BlockPos> marks() {
        return this.marks;
    }

    /** What the drawing touches, whether or not this slice is asked for it. */
    @Nullable
    public BoundingBox reach() {
        return this.reach;
    }

    private BlockPos turned(int x, int y, int z) {
        return this.center.offset(this.flip ? -x : x, y, z);
    }

    /** Snow or moss on whatever lies open to the sky. */
    public void weather(BasePalette palette, int x0, int z0, int x1, int z1, int y0, int y1) {
        if (palette.look() != BaseLook.SNOW && palette.look() != BaseLook.MOSS) {
            return;
        }

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y1; y >= y0; y--) {
                    BlockPos pos = this.at(x, y, z);
                    if (pos == null) {
                        break;
                    }

                    BlockState state = this.level.getBlockState(pos);
                    if (!state.isAir()) {
                        if (state.isFaceSturdy(this.level, pos, Direction.UP) && this.level.getBlockState(pos.above()).isAir()) {
                            if (palette.look() == BaseLook.SNOW) {
                                this.set(x, y + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + this.pick(x, y, z, 2)));
                            } else if (this.pick(x, y, z, 3) == 0) {
                                this.set(x, y + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
                            }
                        }

                        break;
                    }
                }
            }
        }
    }

    /** The first free height over the land there, counted from the floor of the base; null outside this slice. */
    @Nullable
    public Integer land(int x, int z) {
        BlockPos pos = this.at(x, 0, z);
        if (pos == null) {
            return null;
        }

        return this.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - this.center.getY();
    }

    public BaseBuilder(ServerLevelAccessor level, BlockPos center, @Nullable BoundingBox clip, RandomSource random, BaseKind kind) {
        this.level = level;
        this.center = center;
        this.clip = clip;
        this.random = random;
        this.kind = kind;
    }

    @Nullable
    private BlockPos at(int x, int y, int z) {
        BlockPos pos = this.turned(x, y, z);
        this.reach = this.reach == null ? new BoundingBox(pos) : this.reach.encapsulate(pos);
        return (this.clip == null || this.clip.isInside(pos)) && !this.level.isOutsideBuildHeight(pos) ? pos : null;
    }

    public void set(int x, int y, int z, BlockState state) {
        BlockPos pos = this.at(x, y, z);
        if (pos != null) {
            state = this.mixed(x, y, z, state);
            if (this.sea && state.isAir()) {
                state = Blocks.WATER.defaultBlockState();
            } else if (this.kind == BaseKind.STATION && state.hasProperty(BlockStateProperties.WATERLOGGED) && this.level.getFluidState(pos).isSource()) {
                // No bubbles of air around what stands in the sea.
                state = state.setValue(BlockStateProperties.WATERLOGGED, true);
            }

            this.level.setBlock(pos, this.flip ? state.mirror(Mirror.FRONT_BACK) : state, FLAGS);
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

            this.level.setBlock(pos, this.mixed(x, y - i, z, state), FLAGS);
        }
    }

    public void chest(int x, int y, int z, Direction facing) {
        this.chest(x, y, z, facing, this.kind.loot());
    }

    /** In the older drawings every chest of a base is like the others. */
    public void room(Rooms room, int x, int y, int z, Direction facing) {
        this.chest(x, y, z, facing, this.version >= 4 ? room.loot() : this.kind.loot());
    }

    public boolean furnished() {
        return this.version >= 4;
    }

    /** Armour all around, nothing inside. */
    public void vault(int x0, int y0, int z0, int x1, int y1, int z1) {
        this.room(x0, y0, z0, x1, y1, z1, ModBlocks.ACHERON_VAULT.get().defaultBlockState().setValue(AcheronVaultBlock.SEALED, true));
    }

    public void vaultDoor(int x0, int y0, int z0, int x1, int y1, int z1, Direction.Axis axis) {
        this.box(x0, y0, z0, x1, y1, z1, ModBlocks.ACHERON_VAULT_DOOR.get().defaultBlockState().setValue(AcheronVaultBlock.SEALED, true).setValue(AcheronVaultDoorBlock.AXIS, axis));
    }

    public BlockState screen(Direction front) {
        return ModBlocks.ACHERON_SCREEN.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front);
    }

    public void chest(int x, int y, int z, Direction facing, net.minecraft.resources.ResourceLocation loot) {
        BlockPos pos = this.at(x, y, z);
        if (pos != null) {
            boolean wet = this.kind == BaseKind.STATION && this.level.getFluidState(pos).isSource();
            BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, wet);
            this.level.setBlock(pos, chest.setValue(ChestBlock.FACING, this.flip && facing.getAxis() == Direction.Axis.X ? facing.getOpposite() : facing), FLAGS);
            RandomizableContainerBlockEntity.setLootTable(this.level, this.random, pos, loot);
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

    /** An unfinished suit on its stand: pieces, from the boots up, says how far they got. */
    public void suit(int x, int y, int z, Direction front, int pieces) {
        BlockPos pos = this.at(x, y, z);
        net.minecraft.world.entity.decoration.ArmorStand stand = pos == null ? null : net.minecraft.world.entity.EntityType.ARMOR_STAND.create(this.level.getLevel());
        if (stand != null) {
            net.minecraft.nbt.CompoundTag arms = new net.minecraft.nbt.CompoundTag();
            arms.putBoolean("ShowArms", true);
            stand.readAdditionalSaveData(arms);
            Direction turned = this.flip && front.getAxis() == Direction.Axis.X ? front.getOpposite() : front;
            stand.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, turned.toYRot(), 0.0F);
            net.minecraft.world.item.Item[] parts = {net.minecraft.world.item.Items.IRON_BOOTS, net.minecraft.world.item.Items.IRON_LEGGINGS, net.minecraft.world.item.Items.IRON_CHESTPLATE, net.minecraft.world.item.Items.IRON_HELMET};
            net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.FEET, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.HEAD};
            for (int i = 0; i < Math.min(pieces, parts.length); i++) {
                stand.setItemSlot(slots[i], new net.minecraft.world.item.ItemStack(parts[i]));
            }

            this.level.addFreshEntity(stand);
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
            mob.patrol(Arrays.stream(round).map(point -> this.turned(point[0], point[1], point[2])).toList());
            this.level.addFreshEntityWithPassengers(mob);
        }
    }
}

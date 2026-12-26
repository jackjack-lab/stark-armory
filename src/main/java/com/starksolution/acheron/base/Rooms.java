package com.starksolution.acheron.base;

import com.starksolution.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** What a room is for. Furniture stands along the two long walls: the way through the middle stays free. */
public enum Rooms {
    DORMITORY,
    ARMOURY,
    RADIO,
    STORAGE,
    OFFICE,
    WORKSHOP,
    MESS,
    LABORATORY;

    /** What is in the chest of every room of this kind. */
    public net.minecraft.resources.ResourceLocation loot() {
        return com.starksolution.StarkSolution.id("chests/acheron_room_" + this.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** The first three are always there, the others come as the seed wants. */
    public static List<Rooms> pick(RandomSource random, int count) {
        List<Rooms> others = new ArrayList<>(List.of(STORAGE, OFFICE, WORKSHOP, MESS, LABORATORY));
        List<Rooms> rooms = new ArrayList<>(List.of(DORMITORY, ARMOURY, RADIO));
        while (rooms.size() < count) {
            rooms.add(others.isEmpty() ? STORAGE : others.remove(random.nextInt(others.size())));
        }

        for (int i = rooms.size() - 1; i > 0; i--) {
            java.util.Collections.swap(rooms, i, random.nextInt(i + 1));
        }

        return rooms;
    }

    /** The inside of the room, floor level y; doors: cells just inside each door, kept free. */
    public void furnish(BaseBuilder b, BasePalette p, int x0, int z0, int x1, int z1, int y, int[]... doors) {
        for (int side = 0; side < 2; side++) {
            int z = side == 0 ? z0 : z1;
            Direction front = side == 0 ? Direction.SOUTH : Direction.NORTH;
            for (int x = x0; x <= x1; x++) {
                boolean free = true;
                for (int[] door : doors) {
                    free &= Math.abs(door[0] - x) > 1 || Math.abs(door[1] - z) > 1;
                }

                if (free) {
                    this.piece(b, p, x, y, z, x - x0, side, front, x < x1);
                }
            }
        }

        if (b.furnished()) {
            this.stow(b, x0, z0, x1, y, doors);
        }

        for (int x = x0 + 1; x < x1; x += Math.max(2, (x1 - x0 - 2) / 2)) {
            b.set(x, y + 3, (z0 + z1) / 2, p.lamp());
        }

        b.mark(this.name(), (x0 + x1) / 2, y, (z0 + z1) / 2);
    }

    /** Its chest, against the first wall, as near as possible to the fourth block from the corner. */
    private void stow(BaseBuilder b, int x0, int z0, int x1, int y, int[]... doors) {
        for (int i = 0; i <= x1 - x0; i++) {
            int x = x0 + (3 + i) % (x1 - x0 + 1);
            boolean free = this != DORMITORY || (x - x0) % 2 == 1;
            for (int[] door : doors) {
                free &= Math.abs(door[0] - x) > 1 || Math.abs(door[1] - z0) > 1;
            }

            if (free) {
                b.set(x, y + 1, z0, air());
                b.room(this, x, y, z0, Direction.SOUTH);
                return;
            }
        }
    }

    private void piece(BaseBuilder b, BasePalette p, int x, int y, int z, int i, int side, Direction front, boolean more) {
        switch (this) {
            case DORMITORY -> {
                if (i % 2 == 0) {
                    // Head to the wall, foot toward the room.
                    b.set(x, y, z, Blocks.GRAY_BED.defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD).setValue(HorizontalDirectionalBlock.FACING, front.getOpposite()));
                    b.set(x, y, z + front.getStepZ(), Blocks.GRAY_BED.defaultBlockState().setValue(BedBlock.PART, BedPart.FOOT).setValue(HorizontalDirectionalBlock.FACING, front.getOpposite()));
                    b.set(x, y + 2, z, p.slab(SlabType.BOTTOM));
                } else {
                    b.set(x, y, z, p.crate());
                }
            }
            case ARMOURY -> {
                b.set(x, y, z, i % 3 == 0 ? p.crate() : i % 3 == 1 ? state(side == 0 ? Blocks.SMITHING_TABLE : Blocks.GRINDSTONE) : p.beam(Direction.Axis.Y));
                if (i % 3 != 1) {
                    b.set(x, y + 1, z, i % 3 == 0 ? p.panel() : p.crate());
                }

                if (i == 3 && side == 0 && !b.furnished()) {
                    b.room(this, x, y, z, front);
                }
            }
            case RADIO -> {
                b.set(x, y, z, side == 0 ? p.dark() : p.slab(SlabType.TOP));
                b.set(x, y + 1, z, side == 0 || i % 2 == 0 ? screen(front) : air());
                if (side == 0) {
                    b.set(x, y + 2, z, i % 2 == 0 ? p.cable(Direction.Axis.Y) : p.panel());
                }
            }
            case STORAGE -> {
                int tall = 1 + b.pick(x, y, z, 3);
                for (int h = 0; h < tall; h++) {
                    b.set(x, y + h, z, b.pick(x, y + h, z, 3) == 0 ? state(Blocks.BARREL) : p.crate());
                }
            }
            case OFFICE -> {
                if (side == 0) {
                    b.set(x, y, z, state(i % 3 == 2 ? Blocks.CHISELED_BOOKSHELF : Blocks.BOOKSHELF));
                    b.set(x, y + 1, z, state(Blocks.BOOKSHELF));
                } else {
                    b.set(x, y, z, i % 3 == 1 ? p.stairs(Direction.SOUTH, Half.BOTTOM) : p.slab(SlabType.TOP));
                    if (i % 3 == 0) {
                        b.set(x, y + 1, z, screen(front));
                    }
                }
            }
            case WORKSHOP -> {
                Block[] tools = {Blocks.SMITHING_TABLE, Blocks.BLAST_FURNACE, Blocks.ANVIL, Blocks.CRAFTING_TABLE, Blocks.STONECUTTER};
                b.set(x, y, z, state(tools[(i + side * 2) % tools.length]));
                if (i % 4 == 1) {
                    b.set(x, y + 1, z, p.pipe(Direction.Axis.Y));
                    b.set(x, y + 2, z, p.pipe(Direction.Axis.Y));
                }
            }
            case MESS -> {
                if (side == 0) {
                    b.set(x, y, z, i % 3 == 0 ? state(Blocks.SMOKER) : i % 3 == 1 ? p.crate() : state(Blocks.BARREL));
                } else {
                    b.set(x, y, z, i % 3 == 1 ? p.slab(SlabType.TOP) : p.stairs(i % 3 == 0 ? Direction.WEST : Direction.EAST, Half.BOTTOM));
                }
            }
            case LABORATORY -> {
                if (i % 2 == 0) {
                    b.set(x, y, z, p.glass());
                    b.set(x, y + 1, z, p.glass());
                    b.set(x, y + 2, z, p.lamp());
                } else {
                    b.set(x, y, z, side == 0 ? state(Blocks.BREWING_STAND) : state(Blocks.CAULDRON));
                }
            }
        }
    }

    private static BlockState screen(Direction front) {
        return ModBlocks.ACHERON_SCREEN.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front);
    }

    private static BlockState state(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }
}

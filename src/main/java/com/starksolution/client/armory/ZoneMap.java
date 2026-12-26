package com.starksolution.client.armory;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;

/** The ground around a point as this client knows it: height and color for each block, looked at again every two seconds. */
public final class ZoneMap {
    public static final int RADIUS = 32;
    public static final int SIDE = RADIUS * 2;
    public static final int UNKNOWN = Integer.MIN_VALUE;
    private static final int REFRESH = 40;
    private static final ZoneMap SHARED = new ZoneMap();
    private final int[] heights = new int[SIDE * SIDE];
    private final int[] colors = new int[SIDE * SIDE];
    private BlockPos center;
    private ClientLevel level;
    private long drawn;
    private int lowest;
    private int highest;

    private ZoneMap() {
    }

    public static ZoneMap around(ClientLevel level, BlockPos center) {
        if (SHARED.level != level || !center.equals(SHARED.center) || Math.abs(level.getGameTime() - SHARED.drawn) >= REFRESH) {
            SHARED.look(level, center);
        }

        return SHARED;
    }

    public static void clear() {
        SHARED.level = null;
        SHARED.center = null;
    }

    private void look(ClientLevel in, BlockPos at) {
        this.level = in;
        this.center = at.immutable();
        this.drawn = in.getGameTime();
        this.lowest = Integer.MAX_VALUE;
        this.highest = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                int i = z * SIDE + x;
                pos.set(at.getX() - RADIUS + x, 0, at.getZ() - RADIUS + z);
                int top = in.hasChunkAt(pos) ? in.getHeight(Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1 : UNKNOWN;
                if (top < in.getMinBuildHeight()) {
                    this.heights[i] = UNKNOWN;
                    continue;
                }

                pos.setY(top);
                MapColor color = in.getBlockState(pos).getMapColor(in, pos);
                this.heights[i] = top;
                this.colors[i] = color == MapColor.NONE ? 0x8090A0 : color.col;
                this.lowest = Math.min(this.lowest, top);
                this.highest = Math.max(this.highest, top);
            }
        }
    }

    public int height(int x, int z) {
        return this.heights[Mth.clamp(z, 0, SIDE - 1) * SIDE + Mth.clamp(x, 0, SIDE - 1)];
    }

    /** Lighter towards the north west when it climbs, like a paper map. */
    public int color(int x, int z) {
        int here = this.height(x, z);
        int behind = this.height(x, z - 1);
        float light = behind == UNKNOWN || here == behind ? 0.86F : here > behind ? 1.0F : 0.7F;
        int rgb = this.colors[z * SIDE + x];
        return mix(rgb, 0x4FD8FF, 0.22F, light);
    }

    private static int mix(int a, int b, float part, float light) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            float channel = Mth.lerp(part, a >> shift & 0xFF, b >> shift & 0xFF) * light;
            result |= Mth.clamp((int)channel, 0, 255) << shift;
        }

        return result;
    }

    public int lowest() {
        return this.lowest;
    }

    public int highest() {
        return this.highest;
    }
}

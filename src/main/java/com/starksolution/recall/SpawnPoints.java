package com.starksolution.recall;

import com.starksolution.config.CommonConfig;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SpawnPoints {
    private static final double MIN_DISTANCE = 16.0;
    private static final double HEIGHT = 16.0;

    private SpawnPoints() {
    }

    public static Vec3 far(ServerLevel level, LivingEntity wearer, @Nullable Vec3 origin) {
        RandomSource random = level.random;
        Vec3 dir = null;
        if (origin != null) {
            Vec3 flat = new Vec3(origin.x - wearer.getX(), 0.0, origin.z - wearer.getZ());
            if (flat.lengthSqr() > 1.0) {
                dir = flat.normalize();
            }
        }

        if (dir == null) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            dir = new Vec3(Mth.cos(angle), 0.0, Mth.sin(angle));
        }

        int view = level.getServer().getPlayerList().getViewDistance() * 16;
        double distance = Math.min(CommonConfig.RECALL_SPAWN_DISTANCE.get(), Math.max(24, view - 24));
        if (origin != null) {
            distance = Math.min(distance, Math.max(16.0, origin.distanceTo(wearer.position())));
        }

        Vec3 point;
        for (point = wearer.position().add(dir.scale(distance)).add(0.0, 16.0, 0.0);
            distance > 16.0 && !level.isLoaded(BlockPos.containing(point));
            point = wearer.position().add(dir.scale(distance)).add(0.0, 16.0, 0.0)
        ) {
            distance -= 8.0;
        }

        BlockPos pos = BlockPos.containing(point);
        double y = point.y;
        if (level.isLoaded(pos)) {
            y = Math.max(y, level.getHeight(Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) + 6);
        }

        y = Math.min(y, level.getMaxBuildHeight() - 2);
        return new Vec3(point.x, y, point.z);
    }

    public static Vec3 intercept(ServerLevel level, LivingEntity wearer, @Nullable Vec3 origin) {
        Vec3 dir = null;
        if (origin != null) {
            Vec3 flat = new Vec3(origin.x - wearer.getX(), 0.0, origin.z - wearer.getZ());
            if (flat.lengthSqr() > 1.0) {
                dir = flat.normalize();
            }
        }

        if (dir == null) {
            float angle = level.random.nextFloat() * (float) (Math.PI * 2);
            dir = new Vec3(Mth.cos(angle), 0.0, Mth.sin(angle));
        }

        Vec3 point = wearer.position().add(dir.scale(18.0)).add(0.0, -8.0, 0.0);
        double floor = level.getMinBuildHeight() + 2;
        BlockPos column = BlockPos.containing(point);
        if (level.isLoaded(column)) {
            floor = Math.max(floor, level.getHeight(Types.MOTION_BLOCKING, column.getX(), column.getZ()) + 1);
        }

        return new Vec3(point.x, Math.max(point.y, floor), point.z);
    }

    public static Map<SuitPiece, Vec3> scatter(Vec3 base, RandomSource random) {
        Map<SuitPiece, Vec3> spawns = new EnumMap<>(SuitPiece.class);

        for (SuitPiece piece : SuitPiece.BODY) {
            spawns.put(piece, base.add((random.nextDouble() - 0.5) * 5.0, (random.nextDouble() - 0.5) * 3.0, (random.nextDouble() - 0.5) * 5.0));
        }

        return spawns;
    }

    public static Map<SuitPiece, Vec3> body(Vec3 feet, float yaw) {
        Map<SuitPiece, Vec3> spawns = new EnumMap<>(SuitPiece.class);

        for (SuitPiece piece : SuitPiece.BODY) {
            spawns.put(piece, piece.anchor(feet, yaw));
        }

        return spawns;
    }

    @Nullable
    public static Vec3 podLanding(ServerLevel level, LivingEntity wearer) {
        return podLanding(level, wearer, 0);
    }

    /** @param index the first of several is in front, the others around */
    @Nullable
    public static Vec3 podLanding(ServerLevel level, LivingEntity wearer, int index) {
        Vec3 look = wearer.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        flat = (flat.lengthSqr() < 0.001 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize()).yRot(index * 55 * Mth.DEG_TO_RAD);

        for (double distance : new double[]{7.0, 5.0, 9.0}) {
            for (int turn : new int[]{0, 35, -35, 70, -70, 120, -120, 180}) {
                Vec3 dir = flat.yRot(turn * (float) (Math.PI / 180.0));
                BlockPos column = BlockPos.containing(wearer.position().add(dir.scale(distance)));
                if (level.isLoaded(column)) {
                    int top = level.getHeight(Types.MOTION_BLOCKING, column.getX(), column.getZ());
                    if (!(Math.abs(top - wearer.getY()) > 4.0)) {
                        BlockPos ground = new BlockPos(column.getX(), top, column.getZ());
                        BlockPos floor = ground.below();
                        if (level.canSeeSky(ground) && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
                            return new Vec3(column.getX() + 0.5, top, column.getZ() + 0.5);
                        }
                    }
                }
            }
        }

        return null;
    }
}

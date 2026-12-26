package com.starksolution.protocol;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmoryState;
import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.recall.SuitSource;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Brings a suit out near a player, on its own legs: the one already standing there, or a new one from its case or its copy. */
public final class Deploy {
    private static final double SAME_SUIT = 160.0;

    private Deploy() {
    }

    /** The suit standing on its own, wherever in the world it is loaded. */
    @Nullable
    public static SuitShellEntity find(ServerPlayer player, ArmoryRecord record) {
        ServerLevel level = record.state() == ArmoryState.SHELL && record.holder() != null ? player.server.getLevel(record.dimension()) : null;
        return level != null && level.getEntity(record.holder()) instanceof SuitShellEntity shell && shell.isAlive() ? shell : null;
    }

    /** Nobody is in it, flying it from afar or about to lose it. */
    public static boolean free(SuitShellEntity shell) {
        ShellMode mode = shell.mode();
        return !shell.isVehicle() && mode != ShellMode.CLOSING && mode != ShellMode.REMOTE && mode != ShellMode.CLEAN_SLATE && mode != ShellMode.SELF_DESTRUCT;
    }

    @Nullable
    public static SuitShellEntity near(ServerPlayer player, ArmoryRecord record, int index) {
        if (record.state() != ArmoryState.SHELL && record.state() != ArmoryState.HALL && record.state() != ArmoryState.PLATFORM && record.state() != ArmoryState.DEPOSIT) {
            return null;
        }

        SuitShellEntity standing = find(player, record);
        if (standing != null) {
            if (!free(standing)) {
                return null;
            }

            if (standing.level() == player.level() && standing.distanceTo(player) <= SAME_SUIT) {
                return standing;
            }
        }

        return launch(player.serverLevel(), player, record, index);
    }

    @Nullable
    static SuitShellEntity launch(ServerLevel level, ServerPlayer player, ArmoryRecord record, int index) {
        SuitDefinition suit = record.suit();
        SuitSource source = suit == null ? null : SuitSource.take(level.getServer(), player, record, false);
        if (source == null || source.items() == null) {
            return null;
        }

        Vec3 start = source.near() && source.feet() != null ? source.feet() : inFormation(level, player, index);
        SuitShellEntity shell = SuitShellEntity.forSuit(level, suit, source.items(), start, source.yaw(), record.id(), record.owner());
        record.setShell(shell.getUUID(), level.dimension(), BlockPos.containing(start), source.items());
        level.addFreshEntity(shell);
        source.sendOut(shell);

        return shell;
    }

    private static Vec3 inFormation(ServerLevel level, ServerPlayer player, int index) {
        int view = level.getServer().getPlayerList().getViewDistance();
        double distance = Math.min(40, Math.max(16, (view - 1) * 16 - 8));
        double yaw = (player.getYRot() + 180.0F) * (float) (Math.PI / 180.0);
        Vec3 away = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
        int row = index / 2 + 1;
        double side = (index % 2 == 0 ? 1 : -1) * row * 3;
        Vec3 spot = player.position().add(away.scale(distance + row * 3)).add(right.scale(side));
        int ground = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(spot.x), Mth.floor(spot.z));
        double y = Math.max(player.getY() + 24.0, ground + 12);
        return new Vec3(spot.x, Math.min(y, level.getMaxBuildHeight() - 4), spot.z);
    }
}

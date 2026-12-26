package com.starksolution.dressing;

import net.minecraft.network.chat.Component;
import com.starksolution.recall.RecallFx;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.GlobalPos;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.armory.SuitIds;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The loaded platforms of every level: where a called suit can land, and what waits in them. */
public final class Platforms {
    private static final Map<Level, Set<DressingPlatformBlockEntity>> LOADED = new WeakHashMap<>();

    private Platforms() {
    }

    public static void join(Level level, DressingPlatformBlockEntity platform) {
        LOADED.computeIfAbsent(level, k -> Collections.newSetFromMap(new WeakHashMap<>())).add(platform);
    }

    public static void leave(Level level, DressingPlatformBlockEntity platform) {
        Set<DressingPlatformBlockEntity> set = LOADED.get(level);
        if (set != null) {
            set.remove(platform);
        }
    }

    @Nullable
    public static DressingPlatformBlockEntity nearestFree(Level level, Vec3 to, double range) {
        DressingPlatformBlockEntity best = null;
        double bestDistance = range * range;
        for (DressingPlatformBlockEntity platform : LOADED.getOrDefault(level, Set.of())) {
            double distance = platform.floor().distanceToSqr(to);
            if (!platform.isRemoved() && platform.open() && distance <= bestDistance) {
                best = platform;
                bestDistance = distance;
            }
        }

        return best;
    }

    /** The platform the player stands on, wherever in its row. */
    @Nullable
    public static DressingPlatformBlockEntity under(Player player) {
        for (DressingPlatformBlockEntity platform : LOADED.getOrDefault(player.level(), Set.of())) {
            if (!platform.isRemoved() && platform.leader() == platform && platform.above(player)) {
                return platform;
            }
        }

        return null;
    }

    /** Whoever stands on the platform where the suit waits gets it put on. */
    public static boolean wear(ServerPlayer player, ArmoryRecord record) {
        DressingPlatformBlockEntity platform = record.state() == ArmoryState.PLATFORM ? under(player) : null;
        return platform != null
            && record.dimension().equals(player.level().dimension())
            && platform.row().stream().anyMatch(module -> module.getBlockPos().equals(record.pos()))
            && platform.wish(player, record.pos());
    }

    /** Tells the owner that the suit sent or called here can be put on. */
    public static void ready(MinecraftServer server, ArmoryRecord record, DressingPlatformBlockEntity platform) {
        ServerPlayer owner = server.getPlayerList().getPlayer(record.owner());
        if (owner != null && record.suit() != null) {
            Component suit = Component.translatable(record.suit().translationKey());
            RecallFx.say(owner, platform.name().isEmpty() ? "message.starkarmory.platform_arrived" : "message.starkarmory.platform_arrived_at", suit, platform.name());
        }
    }

    /** Also in chunks that are not loaded: asking for it loads it. */
    @Nullable
    public static DressingPlatformBlockEntity at(MinecraftServer server, @Nullable GlobalPos at) {
        ServerLevel level = at == null ? null : server.getLevel(at.dimension());
        return level != null && level.getBlockEntity(at.pos()) instanceof DressingPlatformBlockEntity platform ? platform : null;
    }

    /** What the armory knows about the suit in here, after anything went in or out. */
    static void rackChanged(ServerLevel level, BlockPos pos, SuitRack rack) {
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ArmoryRecord inside = rack.isComplete() ? data.get(SuitIds.common(rack.stacks())) : null;
        if (inside != null && !DeliveryManager.isBusy(inside.id())) {
            inside.setPlatform(level.dimension(), pos, rack.stacks());
            data.changed(inside);
        }

        for (ArmoryRecord other : data.all()) {
            if (other != inside && other.state() == ArmoryState.PLATFORM && other.at(level.dimension(), pos)) {
                other.setLoose(level.dimension(), pos);
                data.changed(other);
            }
        }
    }

    /** Keeps the list of platforms, by the first of each row, up to date. */
    public static void note(DressingPlatformBlockEntity platform) {
        if (platform.getLevel() instanceof ServerLevel level) {
            PlatformBook.get(level.getServer()).note(level, platform);
        }
    }

    public static void changed(DressingPlatformBlockEntity platform) {
        if (platform.getLevel() instanceof ServerLevel level) {
            rackChanged(level, platform.getBlockPos(), platform.rack());
            note(platform.leader());
        }
    }

    public static void forget(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            PlatformBook.get(server.getServer()).forget(GlobalPos.of(server.dimension(), pos.immutable()));
        }
    }
}

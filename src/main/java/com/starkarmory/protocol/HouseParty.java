package com.starkarmory.protocol;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.entity.ShellMode;
import com.starkarmory.entity.SuitShellEntity;
import com.starkarmory.recall.DeliveryManager;
import com.starkarmory.recall.RecallFx;
import com.starkarmory.recall.SuitSource;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitDefinition;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class HouseParty {
    private HouseParty() {
    }

    public static void start(ServerPlayer player) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        if (!data.jarvisLinked(player.getUUID(), player.server)) {
            RecallFx.say(player, "message.starkarmory.house_party_no_jarvis");
        } else {
            List<ArmoryRecord> legion = data.owned(player.getUUID())
                .stream()
                .filter(recordx -> recordx.suit() != null && recordx.suit().legion() && recordx.state() != ArmoryState.DESTROYED)
                .toList();
            int needed = CommonConfig.LEGION_MIN_FOR_HOUSE_PARTY.get();
            if (legion.size() < needed) {
                RecallFx.say(player, "message.starkarmory.house_party_too_few", legion.size(), needed);
            } else {
                ServerLevel level = player.serverLevel();
                int max = CommonConfig.LEGION_MAX.get();
                int sent = 0;

                for (ArmoryRecord record : legion) {
                    if (sent >= max) {
                        break;
                    }

                    if (!DeliveryManager.isBusy(record.id())) {
                        SuitShellEntity shell = switch (record.state()) {
                            case SHELL -> alreadyOut(level, record);
                            case HALL -> launch(level, player, record, sent);
                            default -> null;
                        };
                        if (shell != null) {
                            shell.follow(sent);
                            data.changed(record);
                            sent++;
                        }
                    }
                }

                if (sent == 0) {
                    RecallFx.say(player, "message.starkarmory.house_party_none_free");
                } else {
                    RecallFx.hud(player, Component.translatable("hud.starkarmory.house_party", sent), true);
                    level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), ModSounds.HUD_ALERT.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
                }
            }
        }
    }

    @Nullable
    private static SuitShellEntity alreadyOut(ServerLevel level, ArmoryRecord record) {
        if (record.dimension().equals(level.dimension()) && record.holder() != null) {
            if (level.getEntity(record.holder()) instanceof SuitShellEntity shell && shell.isAlive()) {
                ShellMode mode = shell.mode();
                boolean free = mode == ShellMode.STANDING || mode == ShellMode.OPEN || mode.fights();
                return free && !shell.isVehicle() ? shell : null;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    @Nullable
    private static SuitShellEntity launch(ServerLevel level, ServerPlayer player, ArmoryRecord record, int index) {
        SuitDefinition suit = record.suit();
        SuitSource source = SuitSource.take(level.getServer(), player, record, false);
        if (suit != null && source != null && source.items() != null) {
            Vec3 start = source.near() && source.feet() != null ? source.feet() : inFormation(level, player, index);
            SuitShellEntity shell = SuitShellEntity.forSuit(level, suit, source.items(), start, source.yaw(), record.id(), player.getUUID());
            record.setShell(shell.getUUID(), level.dimension(), BlockPos.containing(start), source.items());
            level.addFreshEntity(shell);
            if (source.fromCase()) {
                shell.ghost(15);
            }

            return shell;
        } else {
            return null;
        }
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

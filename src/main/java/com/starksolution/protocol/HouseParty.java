package com.starksolution.protocol;

import com.starksolution.progress.Milestone;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.Orbit;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.RecallFx;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

public final class HouseParty {
    private HouseParty() {
    }

    public static void start(ServerPlayer player) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        if (!data.coreLinked(player.getUUID(), player.server)) {
            RecallFx.say(player, "message.starkarmory.house_party_no_core", com.starksolution.assistant.Assistant.name(player));
        } else {
            List<ArmoryRecord> legion = data.owned(player.getUUID())
                .stream()
                .filter(recordx -> recordx.suit() != null && recordx.suit().legion() && recordx.state() != ArmoryState.DESTROYED && recordx.lentTo() == null)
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

                    if (record.state() == ArmoryState.ORBIT) {
                        int slot = sent;
                        if (Orbit.drop(player, record, sent, shell -> shell.follow(slot))) {
                            data.changed(record);
                            sent++;
                        }
                    } else if (!DeliveryManager.isBusy(record.id())) {
                        SuitShellEntity shell = switch (record.state()) {
                            case SHELL -> alreadyOut(level, record);
                            case HALL, DEPOSIT -> Deploy.launch(level, player, record, sent);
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
                    Milestone.HOUSE_PARTY.reached(player);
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
}

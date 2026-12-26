package com.starksolution.protocol;

import com.starksolution.progress.Milestone;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.recall.RecallFx;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class CleanSlate {
    private static final int STAGGER = 6;

    private CleanSlate() {
    }

    public static void start(ServerPlayer player) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        int count = 0;

        for (ArmoryRecord record : data.owned(player.getUUID())) {
            SuitDefinition suit = record.suit();
            if (suit != null && suit.legion() && record.state() == ArmoryState.SHELL) {
                ServerLevel there = player.server.getLevel(record.dimension());
                Entity entity = there != null && record.holder() != null ? there.getEntity(record.holder()) : null;
                record.setDestroyed(record.dimension(), record.pos(), List.of());
                data.changed(record);
                if (entity instanceof SuitShellEntity shell && shell.isAlive()) {
                    shell.ejectPassengers();
                    shell.cleanSlate(count * 6);
                }

                count++;
            }
        }

        if (count == 0) {
            RecallFx.say(player, "message.starkarmory.clean_slate_none");
        } else {
            RecallFx.say(player, "message.starkarmory.clean_slate", count);
            Milestone.CLEAN_SLATE.reached(player);
        }
    }
}

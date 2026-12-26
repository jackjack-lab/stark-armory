package com.starksolution.recall;

import com.starksolution.suit.SuitCapabilities;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.config.CommonConfig;
import com.starksolution.item.RecallBraceletsItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.DeployType;
import com.starksolution.suit.SuitDefinition;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class AutoCatch {
    private static final int RETRY_TICKS = 100;
    private static final Map<UUID, Long> LAST_TRIGGER = new HashMap<>();

    private AutoCatch() {
    }

    public static void tick(ServerPlayer player) {
        if (!(player.fallDistance < CommonConfig.AUTOCATCH_FALL_DISTANCE.get().intValue()) && player.tickCount % 4 == 0) {
            if (!player.isSpectator()
                && !player.getAbilities().flying
                && !player.isFallFlying()
                && SuitCapabilities.wornSuit(player) == null
                && RecallBraceletsItem.carries(player)) {
                long now = player.level().getGameTime();
                Long last = LAST_TRIGGER.get(player.getUUID());
                if (last == null || now - last >= 100L) {
                    ArmoryRecord suit = catchSuit(player);
                    if (suit != null) {
                        LAST_TRIGGER.put(player.getUUID(), now);
                        RecallService.call(player, suit.id(), null);
                    }
                }
            }
        }
    }

    private static ArmoryRecord catchSuit(ServerPlayer player) {
        for (ArmoryRecord record : ArmorySavedData.get(player.server).owned(player.getUUID())) {
            SuitDefinition suit = record.suit();
            if (suit != null && suit.deployType() == DeployType.AUTOCATCH && record.state().recallable() && !DeliveryManager.isBusy(record.id())) {
                return record;
            }
        }

        return null;
    }

    public static void clear() {
        LAST_TRIGGER.clear();
    }
}

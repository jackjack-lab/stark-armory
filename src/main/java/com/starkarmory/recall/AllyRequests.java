package com.starkarmory.recall;

import com.starkarmory.network.HudMessagePacket;
import com.starkarmory.network.ModNetwork;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class AllyRequests {
    private static final int TIMEOUT = 200;
    private static final Map<UUID, AllyRequests.Request> PENDING = new HashMap<>();

    private AllyRequests() {
    }

    public static void ask(ServerPlayer caller, ServerPlayer ally, UUID suit) {
        PENDING.put(ally.getUUID(), new AllyRequests.Request(caller.getUUID(), suit, ally.level().getGameTime() + 200L));
        ModNetwork.sendToPlayer(ally, new HudMessagePacket(Component.translatable("hud.starkarmory.ally_offer", caller.getDisplayName()), true));
        RecallFx.say(caller, "message.starkarmory.ally_asked", ally.getDisplayName());
    }

    public static void tick(ServerPlayer player) {
        if (!PENDING.isEmpty()) {
            AllyRequests.Request request = PENDING.get(player.getUUID());
            if (request != null) {
                if (player.level().getGameTime() > request.expires) {
                    PENDING.remove(player.getUUID());
                } else if (player.isCrouching()) {
                    PENDING.remove(player.getUUID());
                    ServerPlayer caller = player.server.getPlayerList().getPlayer(request.caller);
                    if (caller != null && caller.distanceTo(player) <= 64.0) {
                        RecallService.call(caller, request.suit, player);
                    }
                }
            }
        }
    }

    public static void clear() {
        PENDING.clear();
    }

    public static void prune(long gameTime) {
        Iterator<Entry<UUID, AllyRequests.Request>> it = PENDING.entrySet().iterator();

        while (it.hasNext()) {
            if (it.next().getValue().expires < gameTime - 200L) {
                it.remove();
            }
        }
    }

    private record Request(UUID caller, UUID suit, long expires) {
    }
}

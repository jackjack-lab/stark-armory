package com.starksolution.progress;

import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.assistant.Assistant;
import com.starksolution.assistant.AssistantChat;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** The assistant explains the glasses in the chat, one line after the other: the first time they are lit, and whenever one asks. */
@EventBusSubscriber(modid = "starkarmory")
public final class GlassesLesson {
    public static final int LINES = 6;
    /** Long enough to read one and try it. */
    private static final int PAUSE = 90;
    /** Ticks since the first line. */
    private static final Map<UUID, Integer> RUNNING = new HashMap<>();

    private GlassesLesson() {
    }

    public static void first(ServerPlayer player) {
        boolean taught = StarkPlayerData.get(player).map(StarkPlayerData::glassesTaught).orElse(true);
        if (!taught && CommonConfig.ASSISTANT_REMARKS.get()) {
            // Once and for all from the first line on, even for whoever leaves before the last.
            StarkPlayerData.get(player).ifPresent(data -> data.setGlassesTaught(true));
            start(player);
        }
    }

    public static void start(ServerPlayer player) {
        RUNNING.put(player.getUUID(), 0);
        say(player, 1);
    }

    public static void tick(ServerPlayer player) {
        Integer before = RUNNING.get(player.getUUID());
        if (before != null) {
            int now = before + 1;
            RUNNING.put(player.getUUID(), now);
            if (now % PAUSE == 0) {
                int line = now / PAUSE + 1;
                say(player, line);
                if (line == LINES) {
                    RUNNING.remove(player.getUUID());
                }
            }
        }
    }

    private static void say(ServerPlayer player, int line) {
        Object[] about = switch (line) {
            case 3 -> new Object[]{Component.keybind("key.starkarmory.glasses_orders")};
            case 4 -> new Object[]{Component.keybind("key.pickItem")};
            case 6 -> new Object[]{Component.keybind("key.starkarmory.glasses"), Component.keybind("key.starkarmory.details"), Assistant.name(player)};
            default -> new Object[0];
        };
        AssistantChat.reply(player, Component.translatable("assistant.starkarmory.glasses." + line, about));
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        RUNNING.remove(event.getEntity().getUUID());
    }
}

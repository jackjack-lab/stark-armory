package com.starksolution.recall;

import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.Assistant;
import com.starksolution.armory.ArmoryHalls;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmorySync;
import com.starksolution.armory.ArmoryTracker;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.protocol.RemotePilot;
import com.starksolution.suit.MechEvents;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory")
public final class RecallServerEvents {
    private static final Queue<GlobalPos> LOADED = new ConcurrentLinkedQueue<>();

    private RecallServerEvents() {
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && !event.isNewChunk()) {
            // Not from inside the loading: touching other chunks there can lock the server.
            ArmorySavedData data = ArmorySavedData.known(level.getServer());
            if (data != null) {
                LOADED.addAll(data.hallsIn(level.dimension(), event.getChunk().getPos()));
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            DeliveryManager.tick();
            for (GlobalPos at = LOADED.poll(); at != null; at = LOADED.poll()) {
                ServerLevel level = event.getServer().getLevel(at.dimension());
                if (level != null) {
                    ArmoryHalls.checkMissing(level, at);
                }
            }

            ArmorySync.flush(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player) {
            MechEvents.tick(player);
            if (player.tickCount % 10 == 0) {
                RemotePilot.check(player);
            }

            StarkPlayerData.get(player).ifPresent(stark -> ArmoryTracker.tick(player, stark));
            Lending.tick(player);
            AutoCatch.tick(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ArmorySync.send(player);
            if (!ArmorySavedData.get(player.server).owned(player.getUUID()).isEmpty()) {
                Assistant.remark(player, Assistant.Line.HELLO, player.getDisplayName());
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ArmorySync.send(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        DeliveryManager.entityGone(event.getEntity());
        RemotePilot.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide) {
            DeliveryManager.entityGone(event.getEntity());
        }

        if (event.getEntity() instanceof ServerPlayer player) {
            RemotePilot.stop(player, false);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (!event.getEntity().level().isClientSide) {
            DeliveryManager.entityGone(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        DeliveryManager.finishAll();
        LOADED.clear();
        ArmorySync.clear();
        RemotePilot.clear();
        SuitOffers.clear();
        AssistantOrders.clear();
        AutoCatch.clear();
    }
}

package com.starkarmory.recall;

import com.starkarmory.armory.ArmorySync;
import com.starkarmory.armory.ArmoryTracker;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.protocol.RemotePilot;
import com.starkarmory.suit.MechEvents;
import net.minecraft.server.level.ServerPlayer;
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
    private RecallServerEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            DeliveryManager.tick();
            ArmorySync.flush(event.getServer());
            if (event.getServer().getTickCount() % 200 == 0) {
                AllyRequests.prune(event.getServer().overworld().getGameTime());
            }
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
            AllyRequests.tick(player);
            AutoCatch.tick(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ArmorySync.send(player);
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
        ArmorySync.clear();
        RemotePilot.clear();
        AllyRequests.clear();
        AutoCatch.clear();
    }
}

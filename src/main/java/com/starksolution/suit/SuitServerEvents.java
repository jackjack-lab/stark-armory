package com.starksolution.suit;

import com.starksolution.progress.MilestoneTrigger;
import com.starksolution.progress.GlassesLesson;
import com.starksolution.command.AssistantCommand;
import com.starksolution.flight.BoostPhase;
import com.starksolution.energy.SuitPowerHandler;
import com.starksolution.config.CommonConfig;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.network.SyncAbilityTuningPacket;
import com.starksolution.ability.AbilityExplosions;
import com.starksolution.ability.AbilityManager;
import com.starksolution.ability.ExplosionMemory;
import com.starksolution.ability.impl.NanoCombat;
import com.starksolution.command.StarkCommand;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.PalladiumHandler;
import com.starksolution.flight.FlightServer;
import com.starksolution.flight.FlightState;
import com.starksolution.flight.SuperheroLanding;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.FlightStatePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.SyncSuitStatsPacket;
import com.starksolution.research.Research;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerFlyableFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory")
public final class SuitServerEvents {
    private SuitServerEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player) {
            com.starksolution.gadget.Glasses.convert(player);
            StarkPlayerData.get(player).ifPresent(data -> {
                SuitPowerHandler.tick(player, data);
                FlightServer.tick(player, data);
                SuitStatus.tick(player, data);
                PalladiumHandler.tick(player, data);
                AbilityManager.tick(player, data);
            });
            GlassesLesson.tick(player);
            if (player.tickCount % 20 == 0) {
                MilestoneTrigger.INSTANCE.look(player);
            }

            NanoRepair.tick(player);
            NanoReactors.tick(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Research.sync(player);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        NanoCombat.onAttack(event);
        if (!event.isCanceled()) {
            SuitPowers.onAttack(event);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        NanoCombat.onHurt(event);
        SuitPowers.onHurt(event);
        SuitDamage.onHurt(event);
    }

    @SubscribeEvent
    public static void onExplosion(Detonate event) {
        AbilityExplosions.onDetonate(event);
        ExplosionMemory.onDetonate(event);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !SuitPowerHandler.online(player) && SuitCapabilities.mounted(player).absorbsFall()) {
            // A dark suit still is a shell of metal: it takes part of the blow, the thrusters none.
            event.setDamageMultiplier(event.getDamageMultiplier() * CommonConfig.SUIT_OFF_FALL.get().floatValue());
        } else if (event.getEntity() instanceof ServerPlayer player && SuitCapabilities.of(player).absorbsFall()) {
            if (SuitCapabilities.of(player).full()) {
                landFromFall(player, event.getDistance());
            }

            event.setDamageMultiplier(0.0F);
        }
    }

    @SubscribeEvent
    public static void onFlyableFall(PlayerFlyableFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SuitCapabilities.fullSuit(player) != null) {
            landFromFall(player, event.getDistance());
        }
    }

    private static void landFromFall(ServerPlayer player, float distance) {
        if (distance > 7.0F) {
            StarkPlayerData.get(player).ifPresent(data -> SuperheroLanding.trigger(player, data, Math.sqrt(distance) / 3.0));
        }
    }

    @SubscribeEvent
    public static void onStartTracking(StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            StarkPlayerData.get(target).ifPresent(data -> {
                if (data.flight().boost() != BoostPhase.OFF) {
                    ModNetwork.sendToPlayer(viewer, data.flight().boostPacket(target));
                }

                if (data.lastFlightState() != FlightState.NONE) {
                    ModNetwork.sendToPlayer(viewer, new FlightStatePacket(target.getId(), data.lastFlightState()));
                }
            });
        }
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncAbilityTuningPacket values = new SyncAbilityTuningPacket(AbilityTuning.snapshot());
        SyncSuitStatsPacket packet = new SyncSuitStatsPacket(SuitStatsManager.snapshot());
        if (event.getPlayer() != null) {
            ModNetwork.sendToPlayer(event.getPlayer(), packet);
            ModNetwork.sendToPlayer(event.getPlayer(), values);
        } else {
            ModNetwork.sendToAll(packet);
            ModNetwork.sendToAll(values);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        StarkCommand.register(event.getDispatcher());
        AssistantCommand.register(event.getDispatcher());
    }
}

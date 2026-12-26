package com.starksolution.energy;

import com.starksolution.suit.NanoReactors;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.ChestReactorPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/** Runs the chest reactor and decides when a worn suit goes dark and when it starts again. */
@EventBusSubscriber(modid = "starkarmory")
public final class SuitPowerHandler {
    public static final int BOOT_TICKS = 40;

    private SuitPowerHandler() {
    }

    /** Nobody but players has a suit that can be switched off. */
    public static boolean online(@Nullable net.minecraft.world.entity.LivingEntity entity) {
        return !(entity instanceof Player player) || StarkPlayerData.get(player).map(data -> data.reactor().power() == ChestReactor.Power.ON).orElse(true);
    }

    public static boolean strongEnough(Player player, SuitDefinition suit) {
        return !suit.nanotech()
            || player.getAbilities().instabuild
            || StarkPlayerData.get(player).map(data -> data.reactor().level() >= CommonConfig.NANOTECH_LEVEL.get() || data.reactor().nano() == suit).orElse(false);
    }

    public static void tick(ServerPlayer player, StarkPlayerData data) {
        ChestReactor reactor = data.reactor();
        boolean drained = reactor.installed() && reactor.energy() <= 0;
        reactor.regenerate(data.flight().boosting());
        SuitCapabilities mounted = SuitCapabilities.mounted(player);
        boolean fed = mounted.any() && (mounted.chest() || reactor.installed()) && SuitAccess.drivenMech(player) == null;
        if (!fed) {
            reactor.setPower(ChestReactor.Power.ON, 0);
        } else {
            tickSuit(player, reactor, mounted);
        }

        tickBody(player, reactor, drained);
        if (reactor.takeDirty()) {
            ModNetwork.sendToTrackingAndSelf(player, ChestReactorPacket.of(player, reactor));
        } else if (reactor.installed() && player.tickCount % 10 == 0) {
            ModNetwork.sendToPlayer(player, ChestReactorPacket.of(player, reactor));
        }
    }

    private static void tickSuit(ServerPlayer player, ChestReactor reactor, SuitCapabilities mounted) {
        float ratio = SuitEnergy.ratio(player);
        boolean weak = !strongEnough(player, mounted.suit());
        boolean empty = ratio <= CommonConfig.SUIT_OFF_AT.get();
        switch (reactor.power()) {
            case ON -> {
                if (weak || empty) {
                    reactor.setPower(ChestReactor.Power.OFF, 0);
                    sound(player, ModSounds.SUIT_POWER_DOWN.get());
                    say(player, weak
                        ? Component.translatable("message.starkarmory.reactor_too_weak", CommonConfig.NANOTECH_LEVEL.get())
                        : Component.translatable("message.starkarmory.suit_off", percent(CommonConfig.SUIT_ON_AT.get())));
                }
            }
            case OFF -> {
                if (!weak && ratio >= CommonConfig.SUIT_ON_AT.get()) {
                    reactor.setPower(ChestReactor.Power.BOOTING, BOOT_TICKS);
                    sound(player, ModSounds.SUIT_POWER_UP.get());
                }
            }
            case BOOTING -> {
                if (weak || empty) {
                    reactor.setPower(ChestReactor.Power.OFF, 0);
                } else if (reactor.advanceBoot()) {
                    reactor.setPower(ChestReactor.Power.ON, 0);
                    ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("message.starkarmory.suit_on"), false));
                }
            }
        }

        // The battery of the suit is topped up slowly, so that it can stand guard or fly home by itself. Nanotech has none of its own.
        if (reactor.power() == ChestReactor.Power.ON && reactor.installed() && player.tickCount % 20 == 0 && ratio > 0.2F) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (chest.getItem() instanceof SuitArmorItem && !NanoReactors.isPiece(chest)) {
                int room = SuitEnergy.receive(chest, CommonConfig.BATTERY_TOP_UP.get(), true);
                SuitEnergy.receive(chest, reactor.drain(room), false);
            }
        }
    }

    /** An empty reactor weighs on the body, but never kills. Who never had one feels nothing. */
    private static void tickBody(ServerPlayer player, ChestReactor reactor, boolean drained) {
        if (!reactor.installed()) {
            reactor.setExhausted(false);
        } else if (drained) {
            reactor.setExhausted(true);
        } else if (reactor.ratio() >= CommonConfig.SUIT_OFF_AT.get()) {
            reactor.setExhausted(false);
        }

        if (reactor.exhausted() && player.tickCount % 20 == 0 && !player.getAbilities().instabuild) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false, true));
        }
    }

    public static int percent(double share) {
        return (int)Math.round(share * 100.0);
    }

    private static void sound(ServerPlayer player, SoundEvent sound) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.9F, 1.0F);
    }

    /** On the action bar: with the suit dark there is no visor to write on. */
    private static void say(ServerPlayer player, Component text) {
        player.displayClientMessage(text.copy().withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public static void onStartTracking(StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            StarkPlayerData.get(target).ifPresent(data -> ModNetwork.sendToPlayer(viewer, ChestReactorPacket.of(target, data.reactor())));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerRespawnEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void onDimension(PlayerChangedDimensionEvent event) {
        refresh(event.getEntity());
    }

    private static void refresh(Player player) {
        StarkPlayerData.get(player).ifPresent(data -> data.reactor().markDirty());
    }
}

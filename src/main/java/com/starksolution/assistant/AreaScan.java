package com.starksolution.assistant;

import com.starksolution.config.CommonConfig;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.ScanPacket;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitAccess;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** A look around, asked for in the chat: a wave leaves the suit, and whoever it meets is outlined for a while. The server decides who. */
@EventBusSubscriber(modid = "starkarmory")
public final class AreaScan {
    private static final int REST = 200;
    private static final int MOST = 200;
    private static final String[] POINTS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};
    private static final Map<UUID, Scan> SCANS = new HashMap<>();

    private record Scan(long at, List<LivingEntity> found) {
    }

    private AreaScan() {
    }

    /** Whoever the latest scan of a player found. */
    public static List<LivingEntity> last(ServerPlayer player) {
        Scan scan = SCANS.get(player.getUUID());
        return scan == null ? List.of() : scan.found;
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        SCANS.clear();
    }

    static void start(ServerPlayer player) {
        if (SuitCapabilities.fullSuit(player) == null && SuitAccess.drivenMech(player) == null) {
            say(player, "no_suit");
            return;
        }

        long now = player.level().getGameTime();
        Scan before = SCANS.get(player.getUUID());
        if (before != null && now >= before.at && now - before.at < REST) {
            say(player, "wait", Mth.positiveCeilDiv((int)(REST - now + before.at), 20));
            return;
        }

        int radius = CommonConfig.SCAN_RADIUS.get();
        Entity vehicle = player.getVehicle();
        List<LivingEntity> found = player.level()
            .getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), other -> other != player && other != vehicle && other.isAlive() && !other.isSpectator() && !(other instanceof ArmorStand) && other.distanceTo(player) <= radius)
            .stream()
            .sorted(Comparator.comparingDouble(player::distanceToSqr))
            .limit(MOST)
            .toList();
        SCANS.put(player.getUUID(), new Scan(now, found));
        int[] ids = found.stream().mapToInt(Entity::getId).toArray();
        int seconds = CommonConfig.SCAN_SECONDS.get();
        for (ServerPlayer other : player.serverLevel().players()) {
            // The others see the wave go by, not what it found.
            if (other == player || other.distanceTo(player) < radius) {
                ModNetwork.sendToPlayer(other, new ScanPacket(player.getId(), radius, seconds * 20, other == player ? ids : new int[0]));
            }
        }

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SONIC_WAVE.get(), SoundSource.PLAYERS, 0.6F, 1.8F);
        List<LivingEntity> enemies = found.stream().filter(Enemy.class::isInstance).toList();
        int players = (int)found.stream().filter(Player.class::isInstance).count();
        MutableComponent text = Component.translatable("assistant.starkarmory.chat.scan.found", radius, enemies.size(), players, found.size() - enemies.size() - players);
        if (!enemies.isEmpty()) {
            LivingEntity near = enemies.get(0);
            double angle = Math.toDegrees(Math.atan2(player.getX() - near.getX(), near.getZ() - player.getZ()));
            String point = POINTS[Math.floorMod(Math.round((float)angle / 45.0F), 8)];
            text.append(" ").append(Component.translatable("assistant.starkarmory.chat.scan.nearest", near.getDisplayName(), Math.round(near.distanceTo(player)), Component.translatable("direction.starkarmory." + point)));
        }

        AssistantChat.reply(player, text);
        com.starksolution.progress.Milestone.SCAN.reached(player);
    }

    private static void say(ServerPlayer player, String key, Object... args) {
        AssistantChat.reply(player, Component.translatable("assistant.starkarmory.chat.scan." + key, args));
    }
}

package com.starksolution.protocol;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.TicketType;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.entity.ai.ShellAttacks;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.RemoteControlPacket;
import com.starksolution.network.RemoteViewPacket;
import com.starksolution.recall.RecallFx;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitStats;
import com.starksolution.suit.SuitStatsManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class RemotePilot {
    private static final int FIRE_COOLDOWN = 8;
    private static final int SILENCE_LIMIT = 100;
    private static final int WAIT_TICKS = 200;
    private static final Map<UUID, RemotePilot.Link> BY_PLAYER = new HashMap<>();
    private static final Map<UUID, RemotePilot.Link> BY_SHELL = new HashMap<>();

    /** Calls to a suit whose chunk still has to load: player, suit and the last tick worth waiting for. */
    private static final Map<UUID, RemotePilot.Pending> WAITING = new HashMap<>();

    private RemotePilot() {
    }

    public static boolean isPiloting(ServerPlayer player) {
        return BY_PLAYER.containsKey(player.getUUID());
    }

    public static void start(ServerPlayer player, UUID recordId) {
        stop(player, false);
        ArmoryRecord record = ArmorySavedData.get(player.server).get(recordId);
        SuitDefinition suit = record == null ? null : record.suit();
        if (record != null && suit != null && record.owner().equals(player.getUUID())) {
            if (!suit.remotePilot()) {
                RecallFx.say(player, "message.starkarmory.remote_not_supported");
            } else {
                ServerLevel level = player.serverLevel();
                if ((
                        record.state() == ArmoryState.SHELL && record.holder() != null && record.dimension().equals(level.dimension())
                            ? level.getEntity(record.holder())
                            : null
                    ) instanceof SuitShellEntity shell
                    && shell.isAlive()
                    && !shell.isVehicle()
                    && !(shell.distanceTo(player) > range(level, suit))) {
                    ShellMode mode = shell.mode();
                    if (mode != ShellMode.STANDING && mode != ShellMode.OPEN && !mode.fights()) {
                        RecallFx.say(player, "message.starkarmory.remote_out_of_reach");
                    } else {
                        RemotePilot.Link link = new RemotePilot.Link(player.getUUID(), shell.getUUID(), shell.getYRot());
                        link.eyes = unlimited(suit) ? shell : null;
                        BY_PLAYER.put(link.player, link);
                        BY_SHELL.put(link.shell, link);
                        shell.setMode(ShellMode.REMOTE);
                        shell.setNoGravity(true);
                        level.getChunkSource().move(player);
                        ModNetwork.sendToPlayer(player, new RemoteViewPacket(shell.getId()));
                        RecallFx.hud(player, Component.translatable("hud.starkarmory.remote_on", Component.translatable(suit.translationKey())), false);
                    }
                } else if (unlimited(suit) && record.state() == ArmoryState.SHELL && record.dimension().equals(level.dimension())
                    && !level.isPositionEntityTicking(record.pos())) {
                    // Far away: its place has to be loaded before anybody can look through its eyes.
                    ChunkPos chunk = new ChunkPos(record.pos());
                    level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 3, record.pos());
                    WAITING.putIfAbsent(player.getUUID(), new RemotePilot.Pending(recordId, level.getGameTime() + WAIT_TICKS));
                    RecallFx.hud(player, Component.translatable("hud.starkarmory.remote_linking"), false);
                } else {
                    RecallFx.say(player, "message.starkarmory.remote_out_of_reach");
                }
            }
        }
    }

    private static boolean unlimited(SuitDefinition suit) {
        return AbilityTuning.passive(suit, "remote_unlimited", 0.0F) > 0.0F;
    }

    /** Whose surroundings the player has to see: the piloted suit's, as long as it is in the same world. */
    public static Entity eyes(ServerPlayer player) {
        RemotePilot.Link link = BY_PLAYER.get(player.getUUID());
        return link != null && link.eyes != null && !link.eyes.isRemoved() && link.eyes.level() == player.level() ? link.eyes : player;
    }

    public static void stop(ServerPlayer player, boolean tell) {
        RemotePilot.Link link = BY_PLAYER.remove(player.getUUID());
        if (link != null) {
            BY_SHELL.remove(link.shell);

            for (ServerLevel level : player.server.getAllLevels()) {
                if (level.getEntity(link.shell) instanceof SuitShellEntity shell && shell.mode() == ShellMode.REMOTE) {
                    letGo(shell);
                }
            }

            player.serverLevel().getChunkSource().move(player);
            ModNetwork.sendToPlayer(player, new RemoteViewPacket(-1));
            if (tell) {
                RecallFx.hud(player, Component.translatable("hud.starkarmory.remote_off"), false);
            }
        }
    }

    public static void forget(UUID player) {
        WAITING.remove(player);
        RemotePilot.Link link = BY_PLAYER.remove(player);
        if (link != null) {
            BY_SHELL.remove(link.shell);
        }
    }

    public static void clear() {
        BY_PLAYER.clear();
        WAITING.clear();
        BY_SHELL.clear();
    }

    private static void letGo(SuitShellEntity shell) {
        SuitDefinition suit = shell.suit();
        if (suit != null && suit.sentry()) {
            shell.guard(shell.position());
        } else {
            shell.stand();
        }
    }

    public static void input(ServerPlayer player, RemoteControlPacket packet) {
        RemotePilot.Link link = BY_PLAYER.get(player.getUUID());
        if (link != null) {
            if (Float.isFinite(packet.forward()) && Float.isFinite(packet.strafe()) && Float.isFinite(packet.yaw()) && Float.isFinite(packet.pitch())) {
                link.forward = Mth.clamp(packet.forward(), -1.0F, 1.0F);
                link.strafe = Mth.clamp(packet.strafe(), -1.0F, 1.0F);
                link.up = packet.up();
                link.down = packet.down();
                link.fire = packet.fire();
                link.yaw = Mth.wrapDegrees(packet.yaw());
                link.pitch = Mth.clamp(packet.pitch(), -90.0F, 90.0F);
                link.silence = 0;
            } else {
                stop(player, true);
            }
        }
    }

    public static void check(ServerPlayer player) {
        RemotePilot.Pending pending = WAITING.get(player.getUUID());
        if (pending != null) {
            ArmoryRecord record = ArmorySavedData.get(player.server).get(pending.record);
            boolean there = record != null && record.holder() != null && player.serverLevel().getEntity(record.holder()) != null;
            if (there || player.level().getGameTime() > pending.until) {
                WAITING.remove(player.getUUID());
                if (there) {
                    start(player, pending.record);
                } else {
                    RecallFx.say(player, "message.starkarmory.remote_out_of_reach");
                }
            }
        }

        RemotePilot.Link link = BY_PLAYER.get(player.getUUID());
        if (link != null) {
            if (!(player.isAlive() && player.serverLevel().getEntity(link.shell) instanceof SuitShellEntity shell)
                || !shell.isAlive()
                || shell.mode() != ShellMode.REMOTE
                || shell.distanceTo(player) > range(player.serverLevel(), shell.suit())) {
                stop(player, true);
            } else if (link.eyes != null) {
                player.serverLevel().getChunkSource().move(player);
            }
        }
    }

    public static void drive(SuitShellEntity shell) {
        RemotePilot.Link link = BY_SHELL.get(shell.getUUID());
        ServerLevel level = (ServerLevel)shell.level();
        ServerPlayer player = link == null ? null : level.getServer().getPlayerList().getPlayer(link.player);
        if (link != null && player != null) {
            SuitDefinition suit = shell.suit();
            if (suit != null && ++link.silence <= 100) {
                SuitStats stats = SuitStatsManager.get(suit);
                boolean moving = link.forward != 0.0F || link.strafe != 0.0F || link.up || link.down;
                if (shell.tickCount % 20 == 0 && !ShellAttacks.spend(shell, stats.hoverCost() * 20 * (moving ? 2 : 1))) {
                    stop(player, false);
                    RecallFx.hud(player, Component.translatable("hud.starkarmory.remote_no_energy"), true);
                } else {
                    shell.setYRot(link.yaw);
                    shell.yBodyRot = link.yaw;
                    shell.yHeadRot = link.yaw;
                    shell.setXRot(link.pitch);
                    double speed = 0.45 * stats.flightSpeed();
                    Vec3 look = Vec3.directionFromRotation(link.pitch, link.yaw);
                    double yaw = link.yaw * (float) (Math.PI / 180.0);
                    Vec3 left = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
                    Vec3 wanted = look.scale(link.forward * speed)
                        .add(left.scale(link.strafe * speed * 0.7))
                        .add(0.0, ((link.up ? 1 : 0) - (link.down ? 1 : 0)) * 0.35, 0.0);
                    shell.setDeltaMovement(shell.getDeltaMovement().lerp(wanted, 0.25));
                    shell.hasImpulse = true;
                    if (link.cooldown > 0) {
                        link.cooldown--;
                    }

                    if (link.fire && link.cooldown == 0) {
                        link.cooldown = 8;
                        fire(level, shell, look, suit);
                    }
                }
            } else {
                stop(player, true);
            }
        } else {
            if (link != null) {
                forget(link.player);
            }

            letGo(shell);
        }
    }

    private static void fire(ServerLevel level, SuitShellEntity shell, Vec3 look, SuitDefinition suit) {
        if (ShellAttacks.spend(shell, 250)) {
            Vec3 from = shell.getEyePosition().add(look.scale(0.6));
            float damage = 6.0F * SuitStatsManager.get(suit).damageMultiplier() * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue();
            level.addFreshEntity(RepulsorBlastEntity.create(level, shell, from, look.scale(2.4), 0.3F, damage, 0.0F, suit.palette().glow()));
            level.playSound(null, shell.getX(), shell.getEyeY(), shell.getZ(), ModSounds.REPULSOR_FIRE.get(), SoundSource.NEUTRAL, 0.8F, 1.1F);
        }
    }

    private static double range(ServerLevel level, @Nullable SuitDefinition suit) {
        if (suit != null && unlimited(suit)) {
            return Double.MAX_VALUE;
        }

        int view = level.getServer().getPlayerList().getViewDistance();
        return Math.min(CommonConfig.REMOTE_PILOT_RANGE.get(), Math.max(16, (view - 1) * 16));
    }

    @Nullable
    public static UUID shellOf(ServerPlayer player) {
        RemotePilot.Link link = BY_PLAYER.get(player.getUUID());
        return link == null ? null : link.shell;
    }

    private record Pending(UUID record, long until) {
    }

    private static final class Link {
        @Nullable
        SuitShellEntity eyes;
        final UUID player;
        final UUID shell;
        float forward;
        float strafe;
        boolean up;
        boolean down;
        boolean fire;
        float yaw;
        float pitch;
        int cooldown;
        int silence;

        Link(UUID player, UUID shell, float yaw) {
            this.player = player;
            this.shell = shell;
            this.yaw = yaw;
        }
    }
}

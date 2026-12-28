package com.starksolution.flight;

import com.starksolution.ability.AbilityFx;
import com.starksolution.config.CommonConfig;
import com.starksolution.network.AbilityFxPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The sound barrier: a suit flying past `sonicBoomSpeed` makes a boom, heard far away, and a cone of vapour around it for a moment.
 * Decided here on the server from the speed the flight measures; the clients only show it.
 */
public final class SonicBoom {
    /** Under this share of the speed of the boom, the next boom is armed again. */
    static final double REARM = 0.8;
    /** Ticks between two booms of the same pilot, at least. */
    static final int GAP = 40;
    /** How long the cone of vapour stays around the suit, in ticks. */
    static final int CONE_TICKS = 16;
    private static final Map<Player, Barrier> PILOTS = new WeakHashMap<>();

    private SonicBoom() {
    }

    /** Every tick of a pilot; velocity in blocks per tick. */
    public static void tick(ServerPlayer player, boolean flying, Vec3 velocity) {
        double speed = flying ? velocity.length() * 20.0 : 0.0;
        Barrier barrier = PILOTS.computeIfAbsent(player, p -> new Barrier());
        if (barrier.passes(speed, player.level().getGameTime(), CommonConfig.SONIC_BOOM_SPEED.get())) {
            float pitch = 0.9F + 0.2F * player.getRandom().nextFloat();
            player.level().playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), ModSounds.SONIC_BOOM.get(), SoundSource.PLAYERS, 6.0F, pitch);
            ModNetwork.sendToTrackingAndSelf(player, new AbilityFxPacket(player.getId(), AbilityFx.SONIC_BOOM, CONE_TICKS, (float)speed));
            com.starksolution.progress.Milestone.SOUND_BARRIER.reached(player);
        }
    }

    /** How many booms this pilot has made. */
    public static int booms(Player player) {
        Barrier barrier = PILOTS.get(player);
        return barrier == null ? 0 : barrier.booms;
    }

    /** One pilot against the speed of the boom. */
    public static final class Barrier {
        private boolean armed = true;
        private long last = Long.MIN_VALUE / 2L;
        private int booms;
        /** Ticks in a row past the limit: a single one is a short teleport, not flight. */
        private int over;

        /** True the second tick in a row the pilot is past the limit (blocks per second; 0 or less turns the boom off). */
        public boolean passes(double speed, long now, double limit) {
            if (limit <= 0.0) {
                return false;
            }

            if (speed < limit * REARM) {
                this.armed = true;
                this.over = 0;
                return false;
            }

            if (speed < limit) {
                this.over = 0;
                return false;
            }

            this.over++;
            if (!this.armed || this.over < 2) {
                return false;
            }

            this.armed = false;
            if (now - this.last < GAP) {
                return false;
            }

            this.last = now;
            this.booms++;
            return true;
        }
    }
}

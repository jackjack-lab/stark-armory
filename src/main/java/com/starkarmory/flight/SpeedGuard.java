package com.starkarmory.flight;

import com.starkarmory.StarkArmory;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.suit.SuitCapabilities;
import net.minecraft.Util;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The client flies the suit: this brings back whoever goes faster than the suit can. Measured in real time, so a slow server blames nobody. */
final class SpeedGuard {
    private static final long WINDOW = 1000L;
    private static final double TOLERANCE = 1.5;
    /** Dashes, explosions and the glide after a boost. */
    private static final double SLACK = 14.0;
    private static final double JUMP = 32.0;
    private Vec3 anchor;
    private Vec3 last;
    private long since;
    private double travelled;
    private double allowed;
    private double before;

    void tick(ServerPlayer player, SuitCapabilities caps, boolean flying, boolean rolling) {
        boolean checked = flying && CommonConfig.SPEED_CHECK.get() && !player.isPassenger() && !player.server.isSingleplayerOwner(player.getGameProfile());
        long now = Util.getMillis();
        Vec3 at = player.position();
        if (!checked || this.last == null || at.distanceToSqr(this.last) > JUMP * JUMP) {
            this.restart(checked ? at : null, now);
            return;
        }

        this.travelled += at.distanceTo(this.last);
        this.last = at;
        this.allowed = Math.max(this.allowed, FlightModel.speed(player, caps) + (rolling ? 1.0 : 0.0));
        if (now - this.since >= WINDOW) {
            double most = Math.max(this.allowed, this.before) * 20.0 * (now - this.since) / 1000.0 * TOLERANCE + SLACK;
            if (this.travelled > most) {
                StarkArmory.LOGGER.warn("A pilot flew {} blocks where {} were possible: moved back", Math.round(this.travelled), Math.round(most));
                Vec3 back = this.anchor;
                player.connection.teleport(back.x, back.y, back.z, player.getYRot(), player.getXRot());
                at = back;
            }

            this.before = this.allowed;
            this.restart(at, now);
        }
    }

    private void restart(Vec3 at, long now) {
        this.anchor = at;
        this.last = at;
        this.since = now;
        this.travelled = 0.0;
        this.allowed = 0.0;
        if (at == null) {
            this.before = 0.0;
        }
    }
}

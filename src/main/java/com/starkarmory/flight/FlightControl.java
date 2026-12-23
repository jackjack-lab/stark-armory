package com.starkarmory.flight;

import com.starkarmory.config.CommonConfig;
import com.starkarmory.network.AttitudePacket;
import com.starkarmory.network.BarrelRollPacket;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitCapabilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** What a pilot is doing with the controls, kept and decided by the server. */
public final class FlightControl {
    public static final int ROLL_TICKS = 12;
    private static final int REFRESH = 20;
    private final SpeedGuard guard = new SpeedGuard();
    private boolean free;
    private float bank;
    private int rollTicks = ROLL_TICKS;
    private int rollDirection;
    private int rollCooldown;
    private Attitude sent;

    /** The pilot asks for a roll: -1 left, 1 right. */
    public boolean roll(ServerPlayer player, int direction) {
        SuitCapabilities caps = SuitCapabilities.of(player);
        if (!player.getAbilities().flying || !caps.canFly() || player.isPassenger() || this.rolling() || this.rollCooldown > 0
            || caps.energy(player) < CommonConfig.ROLL_COST.get()) {
            return false;
        }

        caps.drain(player, CommonConfig.ROLL_COST.get());
        this.rollTicks = 0;
        this.rollDirection = direction < 0 ? -1 : 1;
        this.rollCooldown = CommonConfig.ROLL_COOLDOWN.get();
        ModNetwork.sendToTrackingAndSelf(
            player, new BarrelRollPacket(player.getId(), this.rollDirection, CommonConfig.ROLL_DISTANCE.get().floatValue())
        );
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DASH_BURST.get(), SoundSource.PLAYERS, 0.6F, 1.5F);
        return true;
    }

    public void steer(boolean free, float bank) {
        this.free = free;
        this.bank = Float.isFinite(bank) ? Mth.wrapDegrees(bank) : 0.0F;
    }

    public void tick(ServerPlayer player, SuitCapabilities caps, boolean flying) {
        if (this.rolling()) {
            this.rollTicks++;
        }

        this.rollCooldown = Math.max(0, this.rollCooldown - 1);
        if (!flying) {
            this.free = false;
            this.bank = 0.0F;
            this.rollTicks = ROLL_TICKS;
        }

        this.guard.tick(player, caps, flying, this.rolling());
        Attitude now = this.free || this.bank != 0.0F ? new Attitude(player.getYRot(), player.getXRot(), this.bank) : null;
        if (now == null ? this.sent != null : !now.equals(this.sent) || player.tickCount % REFRESH == 0) {
            this.sent = now;
            ModNetwork.sendToTracking(player, new AttitudePacket(player.getId(), this.free, now == null ? new Attitude(player.getYRot(), player.getXRot(), 0.0F) : now));
        }
    }

    public boolean rolling() {
        return this.rollTicks < ROLL_TICKS;
    }

    /** The first half of the roll throws projectiles aside. */
    public boolean deflecting() {
        return this.rollTicks < CommonConfig.ROLL_DEFLECT_TICKS.get() && this.rolling();
    }

    public int rollCooldown() {
        return this.rollCooldown;
    }

    public boolean free() {
        return this.free;
    }

    /** Null while the two vanilla angles say it all. */
    @Nullable
    public Attitude attitude(ServerPlayer player) {
        float spin = this.rolling() ? Attitude.spin(this.rollTicks, this.rollDirection) : 0.0F;
        return this.free || this.bank != 0.0F || spin != 0.0F ? new Attitude(player.getYRot(), player.getXRot(), this.bank + spin) : null;
    }
}

package com.starksolution.flight;

import net.minecraft.world.phys.Vec3;
import com.starksolution.suit.Stabilizers;
import com.starksolution.network.BoostPacket;
import com.starksolution.config.CommonConfig;
import com.starksolution.network.AttitudePacket;
import com.starksolution.network.BarrelRollPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.ability.AbilityManager;
import com.starksolution.ability.ModAbilities;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** What a pilot is doing with the controls, kept and decided by the server. */
public final class FlightControl {
    public static final int ROLL_TICKS = 12;
    /** Ticks to come back upright when the suit slows down to a hover. */
    public static final int LEVEL_TICKS = 15;
    private static final int LEVEL_SLACK = 5;
    private static final int REFRESH = 20;
    /** Times the normal speed from which braking is an emergency. */
    public static final double EMERGENCY = 1.03;
    private final SpeedGuard guard = new SpeedGuard();
    private final FlightRegime regime = new FlightRegime();
    private boolean free;
    private float bank;
    private int rollTicks = ROLL_TICKS;
    private int rollDirection;
    private int rollCooldown;
    private Attitude sent;
    private boolean boostHeld;
    private int boostTicks;
    private BoostPhase phase = BoostPhase.OFF;
    private boolean stabilized;
    private boolean brakeHeld;
    private boolean braking;
    private float turn;
    private float lastYaw;

    /** The pilot asks for a roll: -1 left, 1 right. */
    public boolean roll(ServerPlayer player, int direction) {
        SuitCapabilities caps = SuitCapabilities.of(player);
        if (!player.getAbilities().flying || !this.regime.flying() || !caps.canFly() || player.isPassenger() || this.rolling() || this.rollCooldown > 0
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

    public void holdBoost(boolean held) {
        this.boostHeld = held;
    }

    /** Above the normal speed, or with the mega thruster out, the brake key means an emergency: it ends in a hover, or when the key comes up. */
    private void tickBrake(ServerPlayer player, SuitCapabilities caps, boolean flying, double speed) {
        boolean able = this.brakeHeld && flying && caps.canFly();
        if (this.braking) {
            this.braking = able && speed * 20.0 >= CommonConfig.HOVER_BELOW.get();
        } else if (able && this.regime.flying() && (this.boosting() || FlightModifiers.megaThruster(player) || speed > FlightModel.speed(player, caps) * EMERGENCY)) {
            this.braking = true;
            if (FlightModifiers.megaThruster(player)) {
                AbilityManager.switchOff(player, caps.suit(), player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.NANO_THRUSTER.get());
            }

            caps.drain(player, Math.min(CommonConfig.BRAKE_COST.get(), caps.energy(player)));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.EMERGENCY_BRAKE.get(), SoundSource.PLAYERS, 1.2F, 1.0F);
        }
    }

    /** Three seconds with the key down, then the boost lasts as long as the key stays down. */
    private void tickBoost(ServerPlayer player, SuitCapabilities caps, boolean flying) {
        // Both keys down: the brake wins.
        boolean held = this.boostHeld && !this.brakeHeld && flying && caps.canBoost() && caps.energy(player) > 0;
        this.boostTicks = held ? this.boostTicks + 1 : 0;
        BoostPhase now = !held ? BoostPhase.OFF : (this.boostTicks > CommonConfig.BOOST_CHARGE_TICKS.get() ? BoostPhase.ON : BoostPhase.CHARGING);
        boolean fins = now == BoostPhase.ON && caps.full() && Stabilizers.has(caps.suit());
        if (now != this.phase || fins != this.stabilized) {
            this.phase = now;
            this.stabilized = fins;
            ModNetwork.sendToTrackingAndSelf(player, this.boostPacket(player));
        }
    }

    public void holdBrake(boolean held) {
        this.brakeHeld = held;
    }

    /** An emergency brake is on. */
    public boolean braking() {
        return this.braking;
    }

    public BoostPacket boostPacket(ServerPlayer player) {
        return new BoostPacket(player.getId(), this.phase, this.stabilized, CommonConfig.BOOST_CHARGE_TICKS.get());
    }

    public BoostPhase boost() {
        return this.phase;
    }

    public boolean boosting() {
        return this.phase == BoostPhase.ON;
    }

    public boolean stabilized() {
        return this.stabilized;
    }

    public void steer(boolean free, float bank) {
        this.free = free;
        this.bank = Float.isFinite(bank) ? Mth.wrapDegrees(bank) : 0.0F;
    }

    /** True above the speed at which a suit flies like a plane, false while it hovers. */
    public boolean cruising() {
        return this.regime.flying();
    }

    /** Degrees per tick the pilot is turning, smoothed. */
    public float turn() {
        return this.turn;
    }

    public void tick(ServerPlayer player, SuitCapabilities caps, boolean flying, Vec3 velocity) {
        // Position packets overwrite the yaw of the tick before: it has to be kept here.
        this.turn = BodyLean.turning(this.turn, player.getYRot() - this.lastYaw, player.getXRot());
        this.lastYaw = player.getYRot();
        this.regime.update(flying, velocity, player.getLookAngle(), this.boosting() && this.boostHeld, this.brakeHeld);
        if (!this.regime.flying()) {
            // Nobody hovers upside down, whatever the client says: there is just the time to come back upright.
            this.free = false;
            if (this.regime.hovering() > LEVEL_TICKS + LEVEL_SLACK) {
                this.bank = 0.0F;
            }
        }

        if (this.rolling()) {
            this.rollTicks++;
        }

        this.rollCooldown = Math.max(0, this.rollCooldown - 1);
        if (!flying) {
            this.free = false;
            this.bank = 0.0F;
            this.rollTicks = ROLL_TICKS;
        }

        if (this.stabilized) {
            this.rollCooldown = 0;
        }

        this.tickBrake(player, caps, flying, velocity.length());
        this.tickBoost(player, caps, flying);
        this.guard.tick(
            player,
            (this.boosting() ? FlightModel.boostSpeed(player, caps, this.stabilized) : FlightModel.speed(player, caps)) * (this.cruising() ? CommonConfig.DIVE_SPEED.get().floatValue() : 1.0F),
            flying,
            this.rolling()
        );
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

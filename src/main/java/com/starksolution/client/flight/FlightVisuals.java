package com.starksolution.client.flight;

import com.starksolution.flight.Stance;
import com.starksolution.suit.Stabilizers;
import com.starksolution.network.BoostPacket;
import com.starksolution.flight.BoostPhase;
import net.minecraft.client.Minecraft;
import org.joml.Quaternionf;
import com.starksolution.flight.FlightControl;
import com.starksolution.flight.Attitude;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.SuitShellEntity;
import net.minecraft.world.entity.LivingEntity;
import com.starksolution.flight.BodyFrame;
import com.starksolution.flight.BodyLean;
import com.starksolution.flight.FlightState;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class FlightVisuals {
    private static final Map<Integer, FlightVisuals.Entry> ENTRIES = new HashMap<>();
    private static final float SMOOTHING = BodyLean.SMOOTHING;

    private FlightVisuals() {
    }

    public static void setState(int entityId, FlightState state) {
        FlightVisuals.Entry entry = ENTRIES.computeIfAbsent(entityId, id -> new FlightVisuals.Entry());
        if (state == FlightState.BRAKE && entry.state != state && Minecraft.getInstance().level != null
            && Minecraft.getInstance().level.getEntity(entityId) instanceof LivingEntity living) {
            BrakeEffects.start(living);
        }

        entry.state = state;
    }

    public static void roll(int entityId, int direction) {
        FlightVisuals.Entry entry = ENTRIES.computeIfAbsent(entityId, id -> new FlightVisuals.Entry());
        entry.rollTicks = 0;
        entry.rollDirection = direction;
    }

    public static void boost(BoostPacket packet) {
        FlightVisuals.Entry entry = ENTRIES.computeIfAbsent(packet.entityId(), id -> new FlightVisuals.Entry());
        if (packet.phase() == BoostPhase.CHARGING && entry.boost != BoostPhase.CHARGING) {
            entry.boostTicks = 0;
            entry.boostCharge = Math.max(1, packet.chargeTicks());
            if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(packet.entityId()) instanceof LivingEntity living) {
                Minecraft.getInstance().getSoundManager().play(new BoostChargeSound(living));
            }
        }

        entry.boost = packet.phase();
        entry.stabilized = packet.stabilized();
    }

    /** Free flight of somebody else. */
    public static void attitude(int entityId, boolean free, Attitude attitude) {
        FlightVisuals.Entry entry = ENTRIES.computeIfAbsent(entityId, id -> new FlightVisuals.Entry());
        entry.free = free;
        entry.wantedView = attitude.view();
        entry.wantedLevel = !free && attitude.bank() == 0.0F;
        if (entry.view == null && !entry.wantedLevel) {
            entry.view = entry.prevView = entry.wantedView;
        }
    }

    @Nullable
    public static FlightVisuals.Entry get(Entity entity) {
        return ENTRIES.get(entity.getId());
    }

    public static FlightState state(Entity entity) {
        FlightVisuals.Entry entry = get(entity);
        return entry == null ? FlightState.NONE : entry.state;
    }

    public static void forEach(ClientLevel level, BiConsumer<LivingEntity, FlightVisuals.Entry> action) {
        ENTRIES.forEach((id, entry) -> {
            if (level.getEntity(id) instanceof LivingEntity living) {
                action.accept(living, entry);
            }
        });
    }

    public static void tick(ClientLevel level) {
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof SuitShellEntity shell && !(shell instanceof MechEntity)) {
                FlightState state = shell.motion().pose();
                if (state != FlightState.NONE || ENTRIES.containsKey(shell.getId())) {
                    setState(shell.getId(), state);
                }
            }
        }

        Iterator<Map.Entry<Integer, FlightVisuals.Entry>> it = ENTRIES.entrySet().iterator();

        while (it.hasNext()) {
            Map.Entry<Integer, FlightVisuals.Entry> mapEntry = it.next();
            FlightVisuals.Entry entry = mapEntry.getValue();
            if (level.getEntity(mapEntry.getKey()) instanceof LivingEntity living) {
                entry.prevTilt = entry.tilt;
                entry.prevRoll = entry.roll;
                entry.prevPose = entry.pose;
                entry.prevStretch = entry.stretch;
                entry.prevLanding = entry.landing;
                entry.prevBrake = entry.brake;
                entry.brake = entry.brake + ((entry.state == FlightState.BRAKE ? 1.0F : 0.0F) - entry.brake) * SMOOTHING;
                boolean free = free(living, entry);
                entry.turnView();
                entry.prevPitch = entry.seen ? entry.pitch : living.getXRot();
                entry.pitch = entry.prevPitch + (living.getXRot() - entry.prevPitch) * SMOOTHING;
                entry.tilt = entry.tilt + (targetTilt(living, entry.state, free) - entry.tilt) * BodyLean.smoothing(entry.state);
                entry.prevFall = entry.fall;
                entry.fall = entry.fall + ((entry.state == FlightState.FALL ? 1.0F : 0.0F) - entry.fall) * BodyLean.smoothing(entry.state);
                float yaw = living instanceof SuitShellEntity ? living.yBodyRot : living.getYRot();
                entry.turn = BodyLean.turning(entry.turn, entry.seen ? yaw - entry.lastYaw : 0.0F, living.getXRot());
                entry.lastYaw = yaw;
                entry.seen = true;
                entry.roll = BodyLean.bank(entry.roll, free ? 0.0F : targetRoll(living, entry));
                entry.boostTicks++;
                entry.prevFins = entry.fins;
                entry.fins = Mth.approach(entry.fins, entry.stabilized ? 1.0F : 0.0F, 1.0F / Stabilizers.OPEN_TICKS);
                entry.rollTicks = Math.min(entry.rollTicks + 1, FlightControl.ROLL_TICKS);
                entry.pose = entry.pose + ((entry.state.thrusting() ? 1.0F : 0.0F) - entry.pose) * SMOOTHING;
                boolean stretched = entry.state == FlightState.FLY || entry.state == FlightState.BOOST;
                Stance stance = Stance.of(living);
                entry.stretch = entry.stretch + ((stretched ? stance.lean() : 0.0F) - entry.stretch) * SMOOTHING;
                entry.prevWobble = entry.wobble;
                entry.wobble = entry.wobble + (stance.wobble() - entry.wobble) * SMOOTHING;
                entry.landing = entry.landing + (landingTarget(entry.state) - entry.landing) * SMOOTHING;
                if (entry.settled()) {
                    it.remove();
                }
            } else {
                it.remove();
            }
        }
    }

    public static void clear() {
        ENTRIES.clear();
    }

    private static float targetRoll(LivingEntity entity, FlightVisuals.Entry entry) {
        double speed = entity.position().distanceTo(new net.minecraft.world.phys.Vec3(entity.xo, entity.yo, entity.zo));
        return BodyLean.targetRoll(entry.state, Stance.of(entity), entry.turn, speed);
    }

    public static BodyLean lean(LivingEntity entity, float partialTick) {
        FlightVisuals.Entry entry = get(entity);
        if (entry == null) {
            return BodyLean.NONE;
        }

        return new BodyLean(entry.tilt(partialTick), entry.roll(partialTick), attitude(entity, entry, partialTick));
    }

    /** The eyes this picture is taken from are those of this pilot. */
    public static boolean inside(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        return mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == entity;
    }

    /** Where every part of the body is in this frame, between one tick and the next. */
    public static BodyFrame frame(LivingEntity entity, float partialTick) {
        BodyLean lean = lean(entity, partialTick);
        if (!inside(entity)) {
            return BodyFrame.of(entity.getPosition(partialTick), lean, Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot));
        }

        FlightVisuals.Entry entry = get(entity);
        float yaw = entity.getViewYRot(partialTick);
        float pitch = entity.getViewXRot(partialTick);
        BodyLean aimed = entry == null ? lean : lean.aimed(Mth.lerp(partialTick, entry.prevPitch, entry.pitch), yaw, pitch, free(entity, entry));
        return BodyFrame.inside(entity.getEyePosition(partialTick), entity.getEyeHeight(), aimed, yaw);
    }

    /** Null while the usual two angles are enough. */
    @Nullable
    private static Attitude attitude(LivingEntity entity, FlightVisuals.Entry entry, float partialTick) {
        float spin = entry.spin(partialTick);
        if (entity == Minecraft.getInstance().player && FreeFlight.turned()) {
            return FreeFlight.attitude(partialTick).rolled(spin);
        } else if (entry.view != null) {
            return Attitude.of(new Quaternionf(entry.prevView).slerp(entry.view, partialTick)).rolled(spin);
        } else {
            return spin == 0.0F ? null : new Attitude(Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot), entity.getViewXRot(partialTick), spin);
        }
    }

    private static boolean free(LivingEntity entity, FlightVisuals.Entry entry) {
        return entity == Minecraft.getInstance().player ? FreeFlight.active() : entry.free;
    }

    private static float landingTarget(FlightState state) {
        return switch (state) {
            case LANDING -> 1.0F;
            case SLAM -> 0.8F;
            case TOUCHDOWN -> 0.35F;
            default -> 0.0F;
        };
    }

    private static float targetTilt(LivingEntity player, FlightState state, boolean free) {
        return free
            ? BodyLean.freeTilt(state, Stance.of(player), player.getXRot(), forwardSpeed(player))
            : BodyLean.targetTilt(state, Stance.of(player), player.getXRot(), forwardSpeed(player), player.tickCount);
    }

    private static double forwardSpeed(LivingEntity player) {
        return player.position().subtract(player.xo, player.yo, player.zo).dot(player.getLookAngle());
    }

    public static final class Entry {
        private FlightState state = FlightState.NONE;
        private float tilt;
        private float prevTilt;
        /** Follows the sight as slowly as the tilt does. */
        private float pitch;
        private float prevPitch;
        private float roll;
        private float prevRoll;
        private float turn;
        private float lastYaw;
        private boolean seen;
        private float pose;
        private float prevPose;
        private float stretch;
        private float prevStretch;
        private float wobble;
        private float prevWobble;
        private float landing;
        private float brake;
        private float prevBrake;
        private float fall;
        private float prevFall;
        private float prevLanding;
        private boolean free;
        private boolean wantedLevel;
        @Nullable
        private Quaternionf view;
        private Quaternionf prevView;
        private Quaternionf wantedView;
        private int rollTicks = FlightControl.ROLL_TICKS;
        private int rollDirection;
        private BoostPhase boost = BoostPhase.OFF;
        private int boostTicks;
        private int boostCharge = 60;
        private boolean stabilized;
        private float fins;
        private float prevFins;

        public BoostPhase boost() {
            return this.boost;
        }

        public boolean stabilized() {
            return this.stabilized;
        }

        /** 0 = the key just went down, 1 = off it goes. */
        public float charge(float partialTick) {
            return this.boost == BoostPhase.CHARGING ? Mth.clamp((this.boostTicks + partialTick) / this.boostCharge, 0.0F, 1.0F) : (this.boost == BoostPhase.ON ? 1.0F : 0.0F);
        }

        public int chargeTicks() {
            return this.boostCharge;
        }

        /** 0 = folded into the back, 1 = wide open. */
        public float fins(float partialTick) {
            return Mth.lerp(partialTick, this.prevFins, this.fins);
        }

        /** Follows the last orientation received; back to level it lets go. */
        private void turnView() {
            if (this.view != null) {
                this.prevView = this.view;
                this.view = new Quaternionf(this.view).slerp(this.wantedView, 0.6F);
                if (this.wantedLevel && Math.abs(this.view.dot(this.wantedView)) > 0.9999F) {
                    this.view = null;
                }
            }
        }

        public float spin(float partialTick) {
            return this.rollTicks >= FlightControl.ROLL_TICKS ? 0.0F : Attitude.spin(this.rollTicks + partialTick, this.rollDirection);
        }

        /** A light nod of the camera to the side of the roll, back to level at its end. */
        public float cameraRoll(float partialTick) {
            float nod = this.rollTicks >= FlightControl.ROLL_TICKS
                ? 0.0F
                : Mth.sin(Mth.PI * (this.rollTicks + partialTick) / FlightControl.ROLL_TICKS) * 16.0F * this.rollDirection;
            return this.roll(partialTick) + nod;
        }

        /** Head and body look the same way: the bank belongs to both. */
        public boolean free(LivingEntity entity) {
            return FlightVisuals.free(entity, this);
        }

        public FlightState state() {
            return this.state;
        }

        public float tilt(float partialTick) {
            return Mth.lerp(partialTick, this.prevTilt, this.tilt);
        }

        public float roll(float partialTick) {
            return Mth.lerp(partialTick, this.prevRoll, this.roll);
        }

        public float pose(float partialTick) {
            return Mth.lerp(partialTick, this.prevPose, this.pose);
        }

        public float stretch(float partialTick) {
            return Mth.lerp(partialTick, this.prevStretch, this.stretch);
        }

        /** 1 = balancing on the boots alone, 0 = the whole flight pose. */
        public float wobble(float partialTick) {
            return Mth.lerp(partialTick, this.prevWobble, this.wobble);
        }

        /** 1 = arms and legs thrown forward against the motion. */
        public float brake(float partialTick) {
            return Mth.lerp(partialTick, this.prevBrake, this.brake);
        }

        /** 1 = arms and legs wide, belly on the wind. */
        public float fall(float partialTick) {
            return Mth.lerp(partialTick, this.prevFall, this.fall);
        }

        public float landing(float partialTick) {
            return Mth.lerp(partialTick, this.prevLanding, this.landing);
        }

        private boolean settled() {
            return this.state == FlightState.NONE && this.view == null && this.boost == BoostPhase.OFF && this.fins == 0.0F && !this.free && this.rollTicks >= FlightControl.ROLL_TICKS && Math.abs(this.tilt) < 0.1F && Math.abs(this.roll) < 0.1F && this.pose < 0.01F && this.fall < 0.01F && this.landing < 0.01F;
        }
    }
}

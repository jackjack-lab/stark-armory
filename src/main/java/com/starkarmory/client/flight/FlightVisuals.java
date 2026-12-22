package com.starkarmory.client.flight;

import com.starkarmory.entity.MechEntity;
import com.starkarmory.entity.SuitShellEntity;
import net.minecraft.world.entity.LivingEntity;
import com.starkarmory.flight.FlightState;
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
    /** Nine tenths of any change of pose happen within five ticks. */
    private static final float SMOOTHING = 0.38F;
    private static final float ROLL_PER_DEGREE = 3.5F;
    private static final float MAX_ROLL = 35.0F;
    private static final double FULL_TILT_SPEED = 0.9;

    private FlightVisuals() {
    }

    public static void setState(int entityId, FlightState state) {
        ENTRIES.computeIfAbsent(entityId, id -> new FlightVisuals.Entry()).state = state;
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
                entry.tilt = entry.tilt + (targetTilt(living, entry.state) - entry.tilt) * SMOOTHING;
                entry.roll = entry.roll + (targetRoll(living, entry.state) - entry.roll) * SMOOTHING;
                entry.pose = entry.pose + ((entry.state.thrusting() ? 1.0F : 0.0F) - entry.pose) * SMOOTHING;
                boolean stretched = entry.state == FlightState.FLY || entry.state == FlightState.BOOST;
                entry.stretch = entry.stretch + ((stretched ? 1.0F : 0.0F) - entry.stretch) * SMOOTHING;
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

    /** Leaning into the turns. */
    private static float targetRoll(LivingEntity entity, FlightState state) {
        if (state != FlightState.FLY && state != FlightState.BOOST) {
            return 0.0F;
        }

        float turn = Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO);
        double dx = entity.getX() - entity.xo;
        double dz = entity.getZ() - entity.zo;
        float share = Mth.clamp((float)Math.sqrt(dx * dx + dz * dz) / 0.6F, 0.0F, 1.0F);
        return Mth.clamp(turn * ROLL_PER_DEGREE, -MAX_ROLL, MAX_ROLL) * share;
    }

    private static float landingTarget(FlightState state) {
        return switch (state) {
            case LANDING -> 1.0F;
            case SLAM -> 0.8F;
            case TOUCHDOWN -> 0.35F;
            default -> 0.0F;
        };
    }

    private static float targetTilt(LivingEntity player, FlightState state) {
        return switch (state) {
            case FLY, BOOST -> {
                double share = Mth.clamp(forwardSpeed(player) / 0.9, -0.3, 1.0);
                if (state == FlightState.BOOST) {
                    share = Math.max(share, 0.85);
                }

                yield share < 0.0 ? (float)(share * 50.0) : (float)(share * Mth.clamp(90.0F + player.getXRot(), 15.0F, 165.0F));
            }
            case HOVER -> (float)(Mth.clamp(forwardSpeed(player) / 0.9, -0.3, 1.0) * 20.0);
            case ICED -> Mth.sin(player.tickCount * 0.4F) * 12.0F;
            case LANDING, SLAM -> 22.0F;
            case TOUCHDOWN -> 8.0F;
            case NONE -> 0.0F;
        };
    }

    private static double forwardSpeed(LivingEntity player) {
        double yaw = Math.toRadians(player.yBodyRot);
        return -Math.sin(yaw) * (player.getX() - player.xo) + Math.cos(yaw) * (player.getZ() - player.zo);
    }

    public static final class Entry {
        private FlightState state = FlightState.NONE;
        private float tilt;
        private float prevTilt;
        private float roll;
        private float prevRoll;
        private float pose;
        private float prevPose;
        private float stretch;
        private float prevStretch;
        private float landing;
        private float prevLanding;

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

        public float landing(float partialTick) {
            return Mth.lerp(partialTick, this.prevLanding, this.landing);
        }

        private boolean settled() {
            return this.state == FlightState.NONE && Math.abs(this.tilt) < 0.1F && Math.abs(this.roll) < 0.1F && this.pose < 0.01F && this.landing < 0.01F;
        }
    }
}

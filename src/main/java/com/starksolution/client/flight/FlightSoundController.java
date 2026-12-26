package com.starksolution.client.flight;

import com.starksolution.client.ability.ActionPoses;
import com.starksolution.flight.Thrusters;
import com.starksolution.config.ClientConfig;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.flight.FlightMix;
import com.starksolution.flight.FlightState;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitCapabilities;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** The only owner of the engine sounds: one voice per suit, whose layers start once and are then only turned up, down and off. */
public final class FlightSoundController {
    private static final int MAX_NEARBY = 4;
    private static final double RANGE = 40.0;
    /** A suit already heard keeps its place unless another one is clearly closer. */
    private static final double KEEP = 6.0;
    private static final float VIEW_FADE_TICKS = 6.0F;
    private static final int RETRY_TICKS = 40;
    private static final Map<Integer, Voice> VOICES = new HashMap<>();

    private FlightSoundController() {
    }

    public static void tick(Minecraft mc, ClientLevel level, Player viewer) {
        Set<Integer> heard = nearest(level, viewer);
        FlightVisuals.forEach(level, (entity, entry) -> {
            Voice voice = VOICES.get(entity.getId());
            if (voice != null && voice.entity != entity) {
                voice.end();
                voice = null;
            }

            if (voice == null && entry.state().thrusting() && heard.contains(entity.getId())) {
                VOICES.put(entity.getId(), new Voice(entity, entity == viewer));
            }
        });
        Iterator<Voice> it = VOICES.values().iterator();
        while (it.hasNext()) {
            Voice voice = it.next();
            if (!voice.tick(mc, level, heard.contains(voice.entity.getId()))) {
                voice.end();
                it.remove();
            }
        }
    }

    /** The viewer and the closest four: a whole Legion in the air is a handful of voices, not sixteen. */
    private static Set<Integer> nearest(ClientLevel level, Player viewer) {
        List<LivingEntity> others = new ArrayList<>();
        Set<Integer> heard = new HashSet<>();
        heard.add(viewer.getId());
        FlightVisuals.forEach(level, (entity, entry) -> {
            if (entity != viewer && entity.distanceTo(viewer) < RANGE) {
                others.add(entity);
            }
        });
        others.sort(Comparator.comparingDouble(entity -> entity.distanceTo(viewer) - (VOICES.containsKey(entity.getId()) ? KEEP : 0.0)));
        others.stream().limit(MAX_NEARBY).forEach(entity -> heard.add(entity.getId()));
        return heard;
    }

    /** Number of layers now handed to the sound engine, for the checks. */
    public static int layers() {
        return VOICES.values().stream().mapToInt(voice -> voice.layers.length).sum();
    }

    public static int started() {
        return started;
    }

    private static int started;

    public static void clear() {
        VOICES.values().forEach(Voice::end);
        VOICES.clear();
    }

    private static final class Voice {
        final LivingEntity entity;
        final boolean own;
        final FlightMix mix = new FlightMix();
        final Layer[] layers;
        private FlightState last = FlightState.NONE;
        private int offTicks = 100;
        private int sinceBoost = 100;
        private float gate;
        /** 1 = heard from inside the helmet, 0 = from outside. */
        private float inside;
        private float shut;
        private int age;

        Voice(LivingEntity entity, boolean own) {
            this.entity = entity;
            this.own = own;
            this.inside = own && Minecraft.getInstance().options.getCameraType().isFirstPerson() ? 1.0F : 0.0F;
            this.shut = helmetShut(entity) ? 1.0F : 0.0F;
            this.layers = new Layer[own ? FlightMix.LAYERS * 2 : FlightMix.LAYERS];
        }

        boolean tick(Minecraft mc, ClientLevel level, boolean heard) {
            FlightState state = this.entity.isRemoved() ? FlightState.NONE : FlightVisuals.state(this.entity);
            double dx = this.entity.getX() - this.entity.xo;
            double dy = this.entity.getY() - this.entity.yo;
            double dz = this.entity.getZ() - this.entity.zo;
            Thrusters mounted = Thrusters.of(this.entity);
            this.mix.engines(mounted.count() == 0 ? 1.0F : Math.max(0.35F, ActionPoses.burning(this.entity).loudness()), mounted.count() == 0 || mounted.back());
            double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float turn = Mth.wrapDegrees(this.entity.yBodyRot - this.entity.yBodyRotO);
            if (this.own && this.entity instanceof LocalPlayer pilot) {
                this.mix.tick(state, speed, turn, LocalFlightController.throttle(pilot));
            } else {
                this.mix.tick(state, speed, turn);
            }

            this.events(level, state);
            this.gate = Mth.approach(this.gate, heard && !this.entity.isRemoved() ? 1.0F : 0.0F, 1.0F / VIEW_FADE_TICKS);
            this.inside = Mth.approach(this.inside, this.own && mc.options.getCameraType().isFirstPerson() ? 1.0F : 0.0F, 1.0F / VIEW_FADE_TICKS);
            this.shut = Mth.approach(this.shut, helmetShut(this.entity) ? 1.0F : 0.0F, 1.0F / VIEW_FADE_TICKS);
            float master = this.gate * ClientConfig.FLIGHT_VOLUME.get().floatValue() * (this.entity instanceof SuitShellEntity ? 0.45F : 1.0F);
            for (int i = 0; i < this.layers.length; i++) {
                int layer = i % FlightMix.LAYERS;
                boolean muffled = i >= FlightMix.LAYERS;
                // Equal power on both sides of the fade: no hole in the middle of it.
                float side = Mth.sqrt(muffled ? this.inside : 1.0F - this.inside) * (muffled ? Mth.lerp(this.shut, 0.7F, 0.42F) : 1.0F);
                if (this.layers[i] == null || this.age % RETRY_TICKS == RETRY_TICKS - 1 && !mc.getSoundManager().isActive(this.layers[i])) {
                    // Only at the start, or when the engine itself dropped the layer (device change, resource reload).
                    this.layers[i] = new Layer(this.entity, sound(layer, muffled), this.own);
                    this.layers[i].set(0.0F, this.mix.pitch(layer));
                    mc.getSoundManager().play(this.layers[i]);
                    started++;
                }

                this.layers[i].set(this.mix.volume(layer) * master * side, this.mix.pitch(layer));
            }

            this.age++;
            return this.gate > 0.0F && !(this.mix.silent() && !state.thrusting() && this.offTicks > 10);
        }

        /** Ignition, launch and shutdown, once each: a state that flickers for a moment is not an event. */
        private void events(ClientLevel level, FlightState state) {
            boolean on = state.thrusting();
            if (on && this.offTicks > 10) {
                this.once(level, ModSounds.FLIGHT_IGNITE.get(), 0.5F);
            }

            if (state == FlightState.BOOST && this.last != FlightState.BOOST && this.sinceBoost > 30) {
                this.once(level, ModSounds.BOOST_LAUNCH.get(), 0.7F);
            }

            if (!on && this.offTicks == 3) {
                this.once(level, ModSounds.FLIGHT_SHUTDOWN.get(), 0.45F);
            }

            this.offTicks = on ? 0 : this.offTicks + 1;
            this.sinceBoost = state == FlightState.BOOST ? 0 : this.sinceBoost + 1;
            this.last = state;
        }

        private void once(ClientLevel level, SoundEvent sound, float volume) {
            float soft = this.entity instanceof SuitShellEntity ? 0.4F : Mth.lerp(this.inside, 1.0F, Mth.lerp(this.shut, 0.7F, 0.5F));
            level.playLocalSound(
                this.entity.getX(), this.entity.getY() + 0.6, this.entity.getZ(), sound, SoundSource.PLAYERS,
                volume * soft * ClientConfig.FLIGHT_VOLUME.get().floatValue(), 1.0F, false
            );
        }

        void end() {
            for (Layer layer : this.layers) {
                if (layer != null) {
                    layer.end();
                }
            }
        }

        private static boolean helmetShut(LivingEntity entity) {
            return SuitCapabilities.of(entity).helmet() && !SuitArmorItem.isFaceplateOpen(entity.getItemBySlot(EquipmentSlot.HEAD));
        }

        private static SoundEvent sound(int layer, boolean inside) {
            return switch (layer) {
                case FlightMix.THRUST -> (inside ? ModSounds.THRUSTER_LOOP_INSIDE : ModSounds.THRUSTER_LOOP).get();
                case FlightMix.TURBINE -> (inside ? ModSounds.FLIGHT_TURBINE_INSIDE : ModSounds.FLIGHT_TURBINE).get();
                default -> (inside ? ModSounds.FLIGHT_WIND_INSIDE : ModSounds.FLIGHT_WIND).get();
            };
        }
    }

    private static final class Layer extends AbstractTickableSoundInstance {
        private final LivingEntity entity;
        private final boolean own;

        Layer(LivingEntity entity, SoundEvent sound, boolean own) {
            super(sound, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.entity = entity;
            this.own = own;
            this.looping = true;
            this.delay = 0;
            if (own) {
                // Fixed on the listener: a source a step behind the camera swung from ear to ear in every turn.
                this.relative = true;
                this.attenuation = SoundInstance.Attenuation.NONE;
            } else {
                this.follow();
            }
        }

        void set(float volume, float pitch) {
            this.volume = volume;
            this.pitch = pitch;
        }

        void end() {
            this.stop();
        }

        private void follow() {
            this.x = this.entity.getX();
            // From where the nozzles are: the feet, as long as the boots are alone.
            Thrusters mounted = Thrusters.of(this.entity);
            this.y = this.entity.getY() + (mounted.leftHand() || mounted.rightHand() || mounted.back() ? 0.6 : 0.1);
            this.z = this.entity.getZ();
        }

        @Override
        public void tick() {
            if (!this.own) {
                this.follow();
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}

package com.starkarmory.client.flight;

import com.starkarmory.config.ClientConfig;
import com.starkarmory.flight.FlightState;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModParticles;
import com.starkarmory.suit.SuitIntegrity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ThrusterEffects {
    private static final double EFFECT_RANGE_SQR = 9216.0;
    private static final double SPARK_RANGE_SQR = 1024.0;
    private static final float PIVOT = 0.9F;
    private static final Map<Integer, ThrusterSound> SOUNDS = new HashMap<>();
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final double[] SLOT_HEIGHT = new double[]{1.6, 1.1, 0.6, 0.15};

    private ThrusterEffects() {
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        Player viewer = mc.player;
        if (level != null && viewer != null) {
            boolean reduced = ClientConfig.REDUCED_PARTICLES.get();
            FlightVisuals.forEach(level, (playerx, entry) -> {
                if (entry.state().thrusting() && !(playerx.distanceToSqr(viewer) > 9216.0)) {
                    if (!playerx.isInvisible()) {
                        spawnThrust(level, playerx, entry, reduced);
                    }

                    ThrusterSound sound = SOUNDS.get(playerx.getId());
                    if (sound == null || sound.isStopped() || !sound.follows(playerx)) {
                        ThrusterSound fresh = new ThrusterSound(playerx);
                        SOUNDS.put(playerx.getId(), fresh);
                        mc.getSoundManager().play(fresh);
                    }
                }
            });
            SOUNDS.values().removeIf(AbstractTickableSoundInstance::isStopped);

            for (Player player : level.players()) {
                if (player.distanceToSqr(viewer) <= 1024.0 && !player.isInvisible()) {
                    spawnDamageSparks(level, player, reduced);
                }
            }
        }
    }

    public static void clear() {
        SOUNDS.clear();
    }

    private static void spawnThrust(ClientLevel level, Player player, FlightVisuals.Entry entry, boolean reduced) {
        if (!reduced || player.tickCount % 2 == 0) {
            RandomSource random = level.random;
            FlightState state = entry.state();
            float tilt = entry.tilt(1.0F);
            float stretch = entry.stretch(1.0F);
            boolean boost = state == FlightState.BOOST;
            Vec3 previous = new Vec3(player.xo, player.yo, player.zo);
            Vec3 motion = player.position().subtract(previous);
            int steps = boost ? 3 : (motion.lengthSqr() > 0.25 ? 2 : 1);

            for (int side = -1; side <= 1; side += 2) {
                Vec3 foot = new Vec3(side * 0.12, 0.02, -0.05);
                Vec3 footDir = new Vec3(0.0, -1.0, 0.0);
                emit(level, player, tilt, foot, footDir, motion, steps, ModParticles.THRUSTER.get(), random);
                if (!reduced && random.nextInt(3) == 0) {
                    emit(level, player, tilt, foot, footDir, motion, 1, ParticleTypes.SMALL_FLAME, random);
                }

                if (!reduced) {
                    Vec3 hand = new Vec3(side * Mth.lerp(stretch, 0.62, 0.39), Mth.lerp(stretch, 0.69, 0.65), Mth.lerp(stretch, 0.0, -0.18));
                    Vec3 handDir = new Vec3(side * Mth.lerp(stretch, 0.35, 0.05), -1.0, Mth.lerp(stretch, 0.0, -0.2));
                    if (stretch < 0.5F || random.nextBoolean()) {
                        emit(level, player, tilt, hand, handDir, motion, 1, ModParticles.THRUSTER.get(), random);
                    }
                }
            }

            if (boost && !reduced) {
                Vec3 trail = bodyPoint(player, tilt, new Vec3(0.0, 0.1, 0.0));
                level.addParticle(ParticleTypes.FIREWORK, trail.x, trail.y, trail.z, 0.0, 0.0, 0.0);
            }
        }
    }

    private static void emit(
        ClientLevel level, Player player, float tilt, Vec3 localPoint, Vec3 localDir, Vec3 motion, int steps, ParticleOptions particle, RandomSource random
    ) {
        Vec3 origin = bodyPoint(player, tilt, localPoint);
        Vec3 velocity = bodyDirection(player, tilt, localDir.normalize()).scale(0.14);

        for (int i = 0; i < steps; i++) {
            Vec3 point = origin.subtract(motion.scale((double)i / steps));
            level.addParticle(
                particle,
                point.x + random.nextGaussian() * 0.02,
                point.y + random.nextGaussian() * 0.02,
                point.z + random.nextGaussian() * 0.02,
                velocity.x + random.nextGaussian() * 0.015,
                velocity.y + random.nextGaussian() * 0.015,
                velocity.z + random.nextGaussian() * 0.015
            );
        }
    }

    private static void spawnDamageSparks(ClientLevel level, Player player, boolean reduced) {
        RandomSource random = level.random;
        int chance = reduced ? 30 : 10;

        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            ItemStack stack = player.getItemBySlot(ARMOR_SLOTS[i]);
            if (stack.getItem() instanceof SuitArmorItem && !(SuitIntegrity.ratio(stack) >= 0.2F) && random.nextInt(chance) == 0) {
                double x = player.getX() + (random.nextDouble() - 0.5) * 0.6;
                double y = player.getY() + SLOT_HEIGHT[i] + (random.nextDouble() - 0.5) * 0.3;
                double z = player.getZ() + (random.nextDouble() - 0.5) * 0.6;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, random.nextGaussian() * 0.1, random.nextDouble() * 0.1, random.nextGaussian() * 0.1);
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.02, 0.0);
                }
            }
        }
    }

    private static Vec3 bodyPoint(Player player, float tiltDegrees, Vec3 local) {
        Vec3 tilted = tilt(new Vec3(local.x, local.y - 0.9F, local.z), tiltDegrees).add(0.0, 0.9F, 0.0);
        return toWorld(player, tilted).add(player.position());
    }

    private static Vec3 bodyDirection(Player player, float tiltDegrees, Vec3 local) {
        return toWorld(player, tilt(local, tiltDegrees));
    }

    private static Vec3 tilt(Vec3 v, float degrees) {
        double t = Math.toRadians(degrees);
        double cos = Math.cos(t);
        double sin = Math.sin(t);
        return new Vec3(v.x, v.y * cos - v.z * sin, v.y * sin + v.z * cos);
    }

    private static Vec3 toWorld(Player player, Vec3 v) {
        double yaw = Math.toRadians(player.yBodyRot);
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        return new Vec3(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
    }
}

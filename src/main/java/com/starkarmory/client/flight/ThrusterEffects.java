package com.starkarmory.client.flight;

import com.starkarmory.flight.Thrusters;
import com.starkarmory.flight.FlightModifiers;
import com.starkarmory.flight.BodyLean;
import com.starkarmory.suit.SuitPoints;
import com.starkarmory.entity.SuitShellEntity;
import net.minecraft.world.entity.LivingEntity;
import com.starkarmory.config.ClientConfig;
import com.starkarmory.flight.FlightState;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModParticles;
import com.starkarmory.suit.SuitIntegrity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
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
    private static final double SHOULDER = 1.29;
    private static final Vec3 HIP = new Vec3(0.0, 0.7, 0.0);
    private static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);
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
                        boolean far = playerx instanceof SuitShellEntity && playerx.distanceToSqr(viewer) > 256.0;
                        spawnThrust(level, playerx, entry, reduced || far);
                    }
                }
            });
            FlightSoundController.tick(mc, level, viewer);

            for (Player player : level.players()) {
                if (player.distanceToSqr(viewer) <= 1024.0 && !player.isInvisible()) {
                    spawnDamageSparks(level, player, reduced);
                }
            }
        }
    }

    public static void clear() {
        FlightSoundController.clear();
    }

    private static void spawnThrust(ClientLevel level, LivingEntity player, FlightVisuals.Entry entry, boolean reduced) {
        if (!reduced || player.tickCount % 2 == 0) {
            RandomSource random = level.random;
            FlightState state = entry.state();
            BodyLean tilt = FlightVisuals.lean(player, 1.0F);
            float stretch = entry.stretch(1.0F);
            boolean boost = state == FlightState.BOOST;
            Vec3 previous = new Vec3(player.xo, player.yo, player.zo);
            Vec3 motion = player.position().subtract(previous);
            int steps = (boost ? 4 : (motion.lengthSqr() > 0.25 ? 2 : 1)) + (boost ? 0 : Math.round(entry.charge(1.0F) * 4.0F));

            // Fire at the nozzle, white sparks behind it as a trail.
            SuitPoints points = SuitPoints.of(player);
            // The brake burns harder than anything else.
            float push = state == FlightState.BRAKE ? 1.5F : boost ? 1.0F : 0.35F + 0.65F * entry.charge(1.0F);
            Thrusters mounted = Thrusters.of(player);
            boolean single = FlightModifiers.megaThruster(player);
            float brake = entry.brake(1.0F);
            if (state == FlightState.BRAKE) {
                BrakeEffects.dust(level, player, random);
            }

            for (Vec3 boot : points.boots()) {
                if (!mounted.foot(boot.x > 0.0)) {
                    continue;
                }

                Vec3 at = local(single ? new Vec3(0.0, boot.y - 1.5, boot.z) : boot);
                at = swung(at, HIP, brake * FlightPoses.BRAKE_LEG);
                Vec3 down = swung(DOWN, Vec3.ZERO, brake * FlightPoses.BRAKE_LEG);
                jet(level, player, tilt, at, down, motion, reduced ? 1 : Math.round(2.0F + 3.0F * push), (0.13 + 0.17 * push) * (single ? 1.5 : 1.0), random);
                emit(level, player, tilt, at.add(down.scale(0.45 + 0.6 * push)), down, motion, steps, ModParticles.THRUSTER.get(), random);
            }

            if (!reduced) {
                Vec3 behind = new Vec3(0.0, -1.0, -0.25);
                for (Vec3 at : mounted.back() ? points.back() : java.util.List.<Vec3>of()) {
                    jet(level, player, tilt, local(at), behind, motion, boost ? 2 : 1, 0.1 + 0.14 * push, random);
                    emit(level, player, tilt, local(at).add(behind.scale(0.4 + 0.4 * push)), behind, motion, boost ? 2 : 1, ModParticles.THRUSTER.get(), random);
                }

                for (int side = -1; side <= 1; side += 2) {
                    if (!mounted.hand(side > 0)) {
                        continue;
                    }

                    Vec3 hand = new Vec3(side * Mth.lerp(stretch, 0.62, 0.39), Mth.lerp(stretch, 0.69, 0.65), Mth.lerp(stretch, 0.0, -0.18));
                    Vec3 handDir = new Vec3(side * Mth.lerp(stretch, 0.35, 0.05), -1.0, Mth.lerp(stretch, 0.0, -0.2)).normalize();
                    if (brake > 0.01F) {
                        hand = hand.lerp(swung(new Vec3(side * 0.42, 0.62, 0.0), new Vec3(0.0, SHOULDER, 0.0), FlightPoses.BRAKE_ARM), brake);
                        handDir = handDir.lerp(swung(DOWN, Vec3.ZERO, FlightPoses.BRAKE_ARM), brake).normalize();
                    }

                    jet(level, player, tilt, hand, handDir, motion, state == FlightState.BRAKE ? 4 : 1, 0.1 + 0.08 * push * (1.0F + brake), random);
                    if (random.nextBoolean()) {
                        emit(level, player, tilt, hand.add(handDir.scale(0.4)), handDir, motion, 1, ModParticles.THRUSTER.get(), random);
                    }
                }
            }

            if (boost && !reduced) {
                Vec3 trail = bodyPoint(player, tilt, new Vec3(0.0, 0.1, 0.0));
                level.addParticle(ParticleTypes.FIREWORK, trail.x, trail.y, trail.z, 0.0, 0.0, 0.0);
            }
        }
    }

    /** A limb thrown forward around its joint; front is +z here. */
    private static Vec3 swung(Vec3 point, Vec3 joint, float angle) {
        if (angle < 0.001F) {
            return point;
        }

        Vec3 arm = point.subtract(joint);
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        return joint.add(arm.x, arm.y * cos + arm.z * sin, -arm.y * sin + arm.z * cos);
    }

    /** From model units to blocks, front = +z as the rest of this class wants it. */
    private static Vec3 local(Vec3 model) {
        return new Vec3(model.x * SuitPoints.UNIT, model.y * SuitPoints.UNIT, -model.z * SuitPoints.UNIT);
    }

    private static void emit(
        ClientLevel level, LivingEntity player, BodyLean tilt, Vec3 localPoint, Vec3 localDir, Vec3 motion, int steps, ParticleOptions particle, RandomSource random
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

    /** Flames travel with the suit, a little slower than the push: they stretch out behind the nozzle instead of staying in the air. */
    private static void jet(
        ClientLevel level, LivingEntity player, BodyLean tilt, Vec3 localPoint, Vec3 localDir, Vec3 motion, int count, double force, RandomSource random
    ) {
        // The engine shows a new particle one tick later: by then the nozzle has moved on.
        Vec3 origin = bodyPoint(player, tilt, localPoint).add(motion);
        Vec3 out = bodyDirection(player, tilt, localDir.normalize());
        for (int i = 0; i < count; i++) {
            Vec3 at = origin.add(out.scale(force * (i + random.nextDouble()) / count));
            Vec3 velocity = motion.add(out.scale(force * (0.8 + random.nextDouble() * 0.4)));
            level.addParticle(
                ModParticles.THRUSTER_FLAME.get(), at.x + random.nextGaussian() * 0.015, at.y + random.nextGaussian() * 0.015, at.z + random.nextGaussian() * 0.015,
                velocity.x + random.nextGaussian() * 0.012, velocity.y + random.nextGaussian() * 0.012, velocity.z + random.nextGaussian() * 0.012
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

    private static Vec3 bodyPoint(LivingEntity player, BodyLean tiltDegrees, Vec3 local) {
        return bodyDirection(player, tiltDegrees, local.subtract(0.0, 0.9F, 0.0)).add(player.position()).add(0.0, 0.9F, 0.0);
    }

    private static Vec3 bodyDirection(LivingEntity player, BodyLean tiltDegrees, Vec3 local) {
        return new Vec3(tiltDegrees.world(player.yBodyRot).transform(local.toVector3f()));
    }
}

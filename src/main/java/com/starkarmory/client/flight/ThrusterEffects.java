package com.starkarmory.client.flight;

import com.starkarmory.flight.Thrusters;
import com.starkarmory.flight.FlightModifiers;
import com.starkarmory.client.particle.ThrusterFlame;
import com.starkarmory.client.particle.ThrusterWake;
import com.starkarmory.flight.BodyFrame;
import com.starkarmory.flight.Jet;
import net.minecraft.client.ParticleStatus;
import com.starkarmory.suit.SuitPoints;
import com.starkarmory.entity.SuitShellEntity;
import net.minecraft.world.entity.LivingEntity;
import com.starkarmory.config.ClientConfig;
import com.starkarmory.flight.FlightState;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.suit.SuitIntegrity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ThrusterEffects {
    private static final double EFFECT_RANGE_SQR = 9216.0;
    private static final double SPARK_RANGE_SQR = 1024.0;
    private static final int TRAIL_TICKS = 40;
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
        if (reduced && player.tickCount % 2 != 0) {
            return;
        }

        RandomSource random = level.random;
        FlightState state = entry.state();
        boolean boost = state == FlightState.BOOST;
        boolean braking = state == FlightState.BRAKE;
        Vec3 motion = player.position().subtract(player.xo, player.yo, player.zo);
        int steps = (boost ? 4 : (motion.lengthSqr() > 0.25 ? 2 : 1)) + (boost ? 0 : Math.round(entry.charge(1.0F) * 4.0F));
        // The brake burns harder than anything else.
        float push = braking ? 1.5F : boost ? 1.0F : 0.35F + 0.65F * entry.charge(1.0F);
        boolean single = FlightModifiers.megaThruster(player);
        float brake = entry.brake(1.0F);
        if (braking) {
            BrakeEffects.dust(level, player, random);
        }

        BodyFrame body = FlightVisuals.frame(player, 1.0F);
        // Fire at the nozzle, white sparks behind it as a trail.
        for (Jet jet : Jet.of(SuitPoints.of(player), Thrusters.of(player), single, entry.stretch(1.0F), brake)) {
            if (jet.nozzle() == Jet.Nozzle.BOOT) {
                flames(level, player, jet, reduced ? 1 : Math.round(2.0F + 3.0F * push), (0.13 + 0.17 * push) * (single ? 1.5 : 1.0), random);
                wake(level, player, body, jet, 0.45 + 0.6 * push, motion, steps, random);
            } else if (reduced) {
                continue;
            } else if (jet.nozzle() == Jet.Nozzle.BACK) {
                flames(level, player, jet, boost ? 2 : 1, 0.1 + 0.14 * push, random);
                wake(level, player, body, jet, 0.4 + 0.4 * push, motion, boost ? 2 : 1, random);
            } else {
                flames(level, player, jet, braking ? 4 : 1, 0.1 + 0.08 * push * (1.0F + brake), random);
                if (random.nextBoolean()) {
                    wake(level, player, body, jet, 0.4, motion, 1, random);
                }
            }
        }

        if (boost && !reduced) {
            Vec3 trail = body.point(new Vec3(0.0, 0.1, 0.0));
            if (FlightVisuals.inside(player)) {
                // The sparks of a firework do not know whose they are.
                if (allowed(random, trail)) {
                    Minecraft.getInstance().particleEngine.add(new ThrusterWake(level, player, trail, Vec3.ZERO, TRAIL_TICKS));
                }
            } else {
                level.addParticle(ParticleTypes.FIREWORK, trail.x, trail.y, trail.z, 0.0, 0.0, 0.0);
            }
        }
    }

    /** What the game asks before showing a particle: the settings, and the distance. */
    private static boolean allowed(RandomSource random, Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        ParticleStatus wanted = mc.options.particles().get();
        return wanted != ParticleStatus.MINIMAL
            && (wanted != ParticleStatus.DECREASED || random.nextInt(3) != 0)
            && mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(at) <= 1024.0;
    }

    /** Sparks along the way of the last tick, that stay in the air. distance: blocks behind the nozzle. */
    private static void wake(ClientLevel level, LivingEntity player, BodyFrame body, Jet jet, double distance, Vec3 motion, int steps, RandomSource random) {
        Vec3 origin = body.point(jet.at().add(jet.out().scale(distance)));
        Vec3 velocity = body.direction(jet.out()).scale(0.14);
        for (int i = 0; i < steps; i++) {
            Vec3 at = origin.subtract(motion.scale((double)i / steps)).add(random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            if (allowed(random, at)) {
                Vec3 speed = velocity.add(random.nextGaussian() * 0.015, random.nextGaussian() * 0.015, random.nextGaussian() * 0.015);
                Minecraft.getInstance().particleEngine.add(new ThrusterWake(level, player, at, speed, 6));
            }
        }
    }

    private static void flames(ClientLevel level, LivingEntity player, Jet jet, int count, double force, RandomSource random) {
        for (int i = 0; i < count; i++) {
            if (allowed(random, player.position())) {
                Minecraft.getInstance().particleEngine.add(new ThrusterFlame(
                    level, player, jet.at(), jet.out(), force * (i + random.nextDouble()) / count, force * (0.8 + random.nextDouble() * 0.4)));
            }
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
}

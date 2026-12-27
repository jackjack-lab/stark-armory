package com.starksolution.client.flight;

import com.starksolution.client.particle.FoamRing;
import com.starksolution.client.particle.Vapor;
import com.starksolution.config.ClientConfig;
import com.starksolution.flight.Wash;
import com.starksolution.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The jets on the water: like a helicopter for whoever stands over it, like a low jet for whoever goes by. Only looks. */
final class WaterWash {
    private static final int EVERY = 4;
    /** Blocks between one burst of the trail and the next. */
    private static final double STEP = 0.7;
    private static final int MOST = 8;
    /** Below this height the jets boil the water. */
    private static final double STEAM_HEIGHT = 2.5;
    /** How much of the speed of the jets the spray can take along: without it whoever flies would never see it. */
    private static final double DRAG = 0.85;

    private WaterWash() {
    }

    static void tick(ClientLevel level, LivingEntity entity, boolean reduced, boolean boost) {
        Vec3 at = Wash.water(level, entity);
        if (at == null) {
            return;
        }

        boolean details = ClientConfig.WATER_DETAILS.get();
        Vec3 motion = new Vec3(entity.getX() - entity.xo, 0.0, entity.getZ() - entity.zo);
        double height = entity.getY() - at.y;
        Wash wash = Wash.of(height, motion.length());
        if (wash.rings() > 0.04F) {
            rings(level, entity, at, wash.rings(), reduced, details);
        }

        if (wash.spray() > 0.04F) {
            trail(level, at, motion, wash.spray(), reduced, details);
            if (details && boost) {
                rooster(level, at, motion, wash.spray(), reduced);
            }
        }

        if (details && height < STEAM_HEIGHT) {
            steam(level, at, (float)(1.0 - height / STEAM_HEIGHT), reduced);
        }
    }

    /** Where the jets touch the water it boils. */
    private static void steam(ClientLevel level, Vec3 at, float near, boolean reduced) {
        RandomSource random = level.random;
        float wanted = (reduced ? 0.6F : 2.0F) * near;
        int count = Mth.floor(wanted) + (random.nextFloat() < Mth.frac(wanted) ? 1 : 0);
        for (int i = 0; i < count; i++) {
            double x = at.x + (random.nextDouble() - 0.5) * 0.8;
            double z = at.z + (random.nextDouble() - 0.5) * 0.8;
            Minecraft.getInstance().particleEngine.add(Vapor.hotSteam(level, x, at.y + 0.1, z, (random.nextDouble() - 0.5) * 0.08, 0.06 + 0.04 * near, (random.nextDouble() - 0.5) * 0.08, 0.35F));
        }
    }

    /** In turbo two tall sheets of spray open at the sides, far higher than the normal wake. */
    private static void rooster(ClientLevel level, Vec3 at, Vec3 motion, float strength, boolean reduced) {
        RandomSource random = level.random;
        Vec3 way = motion.normalize();
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        int count = reduced ? 2 : 6;
        for (int i = 0; i < count; i++) {
            int wall = i % 2 == 0 ? 1 : -1;
            Vec3 from = at.subtract(motion.scale(random.nextDouble())).add(side.scale(wall * 0.6));
            Vec3 speed = side.scale(wall * (0.25 + random.nextDouble() * 0.2)).add(motion.scale(0.6 * random.nextDouble())).add(0.0, (0.7 + random.nextDouble() * 0.5) * strength, 0.0);
            level.addParticle(ModParticles.WATER_MIST.get(), from.x, from.y + 0.05, from.z, speed.x, speed.y, speed.z);
            level.addParticle(ModParticles.WATER_DROP.get(), from.x, from.y + 0.05, from.z, speed.x * 1.1, speed.y * 1.2, speed.z * 1.1);
        }
    }

    private static void rings(ClientLevel level, LivingEntity entity, Vec3 at, float strength, boolean reduced, boolean details) {
        RandomSource random = level.random;
        if (entity.tickCount % (reduced ? EVERY * 2 : EVERY) == 0) {
            // With the details on the rings go further and last longer.
            Minecraft.getInstance().particleEngine.add(
                details ? new FoamRing(level, at, 0.5F, 3.5F + 5.0F * strength, 0.9F, 0.9F * strength, 44) : new FoamRing(level, at, 0.5F, 3.0F + 3.0F * strength, 0.7F, 0.85F * strength, 26)
            );
        }

        // Flattened water in the middle, blown outwards at its edge.
        int count = count(random, (reduced ? 3.0F : 9.0F) * strength);
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double far = 0.9 + random.nextDouble() * 1.3;
            double out = 0.14 + random.nextDouble() * 0.16;
            boolean mist = i % 2 == 0;
            level.addParticle(
                mist ? ModParticles.WATER_MIST.get() : ModParticles.WATER_DROP.get(), at.x + Mth.cos(angle) * far, at.y + 0.05, at.z + Mth.sin(angle) * far,
                Mth.cos(angle) * out, mist ? 0.05 : 0.12 + random.nextDouble() * 0.14, Mth.sin(angle) * out
            );
        }
    }

    /** Two walls of spray that open behind, a plume between them, and the foam they leave on the water. */
    private static void trail(ClientLevel level, Vec3 at, Vec3 motion, float strength, boolean reduced, boolean details) {
        RandomSource random = level.random;
        Vec3 way = motion.normalize();
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        int steps = Mth.clamp(Mth.ceil(motion.length() / (reduced ? STEP * 2.5 : STEP)), 1, MOST);
        for (int i = 0; i < steps; i++) {
            Vec3 point = at.subtract(motion.scale((i + random.nextDouble()) / steps));
            for (int wall = -1; wall <= 1; wall++) {
                Vec3 from = point.add(side.scale(wall * 0.45));
                double up = (wall == 0 ? 0.5 : 0.32) + random.nextDouble() * 0.25;
                Vec3 speed = side.scale(wall * (0.14 + random.nextDouble() * 0.12)).add(motion.scale(DRAG * random.nextDouble())).add(0.0, up * (0.45 + 0.55 * strength), 0.0);
                level.addParticle(ModParticles.WATER_MIST.get(), from.x, from.y + 0.05, from.z, speed.x, speed.y, speed.z);
                level.addParticle(ModParticles.WATER_DROP.get(), from.x, from.y + 0.05, from.z, speed.x * 1.1, speed.y * 1.15, speed.z * 1.1);
            }

            if (details) {
                // Low over the water the wake is thicker and stays longer.
                Minecraft.getInstance().particleEngine.add(new FoamRing(level, point, 0.4F, 2.6F + strength, 2.2F, 0.6F * strength, 34 + Mth.floor(46.0F * strength)));
            } else if (i % 2 == 0) {
                Minecraft.getInstance().particleEngine.add(new FoamRing(level, point, 0.4F, 2.4F, 2.0F, 0.5F * strength, 34));
            }
        }
    }

    /** The part after the point is a chance. */
    private static int count(RandomSource random, float wanted) {
        return Mth.floor(wanted) + (random.nextFloat() < Mth.frac(wanted) ? 1 : 0);
    }
}

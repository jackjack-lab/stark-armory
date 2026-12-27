package com.starksolution.client.flight;

import com.starksolution.client.fx.Fx;
import com.starksolution.client.particle.Flash;
import com.starksolution.client.particle.Scorch;
import com.starksolution.client.particle.Vapor;
import com.starksolution.config.ClientConfig;
import com.starksolution.flight.FlightState;
import com.starksolution.registry.ModParticles;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What the jets do around them besides the flame: a flash when they light up, dust and melting snow under them,
 * marks on the ground that fade, rain turned to steam on the plates, and the boots steaming a while after landing. Only looks.
 */
final class ThrusterDetails {
    private static final double DUST_HEIGHT = 5.0;
    private static final double SCORCH_HEIGHT = 2.2;
    private static final int LANDING_STEAM = 40;
    private static final Map<Integer, Track> TRACKS = new HashMap<>();

    private ThrusterDetails() {
    }

    /** Every tick, for every suit with an entry: notices when the jets light up and go out. */
    static void watch(ClientLevel level, LivingEntity entity, FlightVisuals.Entry entry) {
        Track track = TRACKS.computeIfAbsent(entity.getId(), id -> new Track());
        boolean thrusting = entry.state().thrusting();
        if (thrusting && !track.thrusting && Fx.on(ClientConfig.THRUSTER_DETAILS, entity.position())) {
            BlockHitResult ground = ground(level, entity, 3.0);
            ignite(level, entity, ground);
        }

        if (!thrusting && track.thrusting && ground(level, entity, 1.5) != null) {
            track.steamUntil = entity.tickCount + LANDING_STEAM;
        }

        track.thrusting = thrusting;
        track.seen = level.getGameTime();
    }

    /** The suits that landed a moment ago: the boots still steam. */
    static void tick(ClientLevel level) {
        long now = level.getGameTime();
        Iterator<Map.Entry<Integer, Track>> it = TRACKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Track> pair = it.next();
            Track track = pair.getValue();
            Entity entity = level.getEntity(pair.getKey());
            if (!(entity instanceof LivingEntity living) || now - track.seen > 200L) {
                it.remove();
                continue;
            }

            int left = track.steamUntil - living.tickCount;
            if (left > 0 && !track.thrusting && Fx.on(ClientConfig.THRUSTER_DETAILS, living.position())) {
                steamFromBoots(level, living, (float)left / LANDING_STEAM);
            }
        }
    }

    /** Every tick of thrust, close enough to be seen. */
    static void thrust(ClientLevel level, LivingEntity entity, FlightState state, float push) {
        RandomSource random = level.random;
        Vec3 at = entity.position();
        if (ClientConfig.WEATHER_DETAILS.get() && level.isRainingAt(entity.blockPosition().above(2)) && random.nextInt(Fx.reduced() ? 4 : 1) == 0) {
            // Rain on hot plates; in first person only below the camera, or it would cover the view.
            boolean own = entity == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            double x = at.x + (random.nextDouble() - 0.5) * 0.7;
            double y = at.y + 0.2 + random.nextDouble() * (own ? 0.6 : 1.6);
            double z = at.z + (random.nextDouble() - 0.5) * 0.7;
            Minecraft.getInstance().particleEngine.add(Vapor.steam(level, x, y, z, 0.0, 0.03, 0.0, 0.22F));
        }

        BlockHitResult hit = ground(level, entity, DUST_HEIGHT);
        if (hit == null) {
            return;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState block = level.getBlockState(pos);
        if (!block.getFluidState().isEmpty()) {
            return;
        }

        Vec3 ground = hit.getLocation();
        double height = at.y - ground.y;
        float near = (float)Mth.clamp(1.0 - height / DUST_HEIGHT, 0.0, 1.0) * Math.min(1.0F, push + 0.3F);
        boolean snow = block.is(BlockTags.SNOW) || block.is(Blocks.SNOW) || block.is(Blocks.POWDER_SNOW);
        if (snow && ClientConfig.WEATHER_DETAILS.get()) {
            melt(level, ground, near);
        } else if (ClientConfig.THRUSTER_DETAILS.get()) {
            dust(level, ground, block, pos, near, state == FlightState.BOOST);
        }

        if (!snow && height < SCORCH_HEIGHT && ClientConfig.SCORCH_MARKS.get() && block.isFaceSturdy(level, pos, Direction.UP)) {
            Track track = TRACKS.computeIfAbsent(entity.getId(), id -> new Track());
            boolean moved = track.lastMark == null || track.lastMark.distanceToSqr(ground) > 0.36;
            if (moved || entity.tickCount - track.markedAt > 50) {
                float heat = (float)(1.0 - height / SCORCH_HEIGHT);
                Minecraft.getInstance().particleEngine.add(Scorch.on(level, ground, 0.45F + 0.35F * heat, 0.3F + 0.5F * heat));
                track.lastMark = ground;
                track.markedAt = entity.tickCount;
            }
        }
    }

    /** The jets light up: a flash at the boots, sparks, and a ring of dust if the ground is close. */
    private static void ignite(ClientLevel level, LivingEntity entity, BlockHitResult ground) {
        RandomSource random = level.random;
        Vec3 feet = entity.position().add(0.0, 0.1, 0.0);
        Minecraft.getInstance().particleEngine.add(Flash.of(level, feet.x, feet.y + 0.3, feet.z, 0xD8F6FF, 0.9F, 5));
        for (int i = 0; i < Fx.count(14); i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double out = 0.15 + random.nextDouble() * 0.25;
            level.addParticle(ModParticles.REPULSOR_SPARK.get(), feet.x, feet.y, feet.z, Mth.cos(angle) * out, random.nextDouble() * 0.15, Mth.sin(angle) * out);
        }

        if (ground != null && level.getBlockState(ground.getBlockPos()).getFluidState().isEmpty()) {
            BlockState block = level.getBlockState(ground.getBlockPos());
            Vec3 at = ground.getLocation();
            int color = color(level, block, ground.getBlockPos());
            for (int i = 0; i < Fx.count(16); i++) {
                float angle = i / 16.0F * Mth.TWO_PI;
                double out = 0.25 + random.nextDouble() * 0.15;
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, block), at.x, at.y + 0.1, at.z, Mth.cos(angle) * out, 0.1, Mth.sin(angle) * out);
                if (i % 2 == 0) {
                    Minecraft.getInstance().particleEngine.add(Vapor.dust(level, at.x, at.y + 0.15, at.z, Mth.cos(angle) * out * 0.6, 0.02, Mth.sin(angle) * out * 0.6, color));
                }
            }
        }
    }

    private static void dust(ClientLevel level, Vec3 ground, BlockState block, BlockPos pos, float near, boolean boost) {
        RandomSource random = level.random;
        float wanted = (Fx.reduced() ? 1.2F : 3.5F) * near * (boost ? 1.5F : 1.0F);
        int count = Mth.floor(wanted) + (random.nextFloat() < Mth.frac(wanted) ? 1 : 0);
        int color = color(level, block, pos);
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double far = 0.3 + random.nextDouble() * 0.9;
            double out = 0.12 + random.nextDouble() * 0.18 * (1.0 + near);
            double x = ground.x + Mth.cos(angle) * far;
            double z = ground.z + Mth.sin(angle) * far;
            Minecraft.getInstance().particleEngine.add(Vapor.dust(level, x, ground.y + 0.12, z, Mth.cos(angle) * out, 0.015 + random.nextDouble() * 0.03, Mth.sin(angle) * out, color));
            if (i % 2 == 0) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, block), x, ground.y + 0.1, z, Mth.cos(angle) * out * 1.4, 0.12, Mth.sin(angle) * out * 1.4);
            }
        }
    }

    /** Snow blown away and turned to steam under the jets. */
    private static void melt(ClientLevel level, Vec3 ground, float near) {
        RandomSource random = level.random;
        int count = Mth.ceil((Fx.reduced() ? 1.5F : 4.0F) * near);
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double far = 0.2 + random.nextDouble() * 1.0;
            double out = 0.1 + random.nextDouble() * 0.25;
            double x = ground.x + Mth.cos(angle) * far;
            double z = ground.z + Mth.sin(angle) * far;
            level.addParticle(ParticleTypes.SNOWFLAKE, x, ground.y + 0.1, z, Mth.cos(angle) * out, 0.08 + random.nextDouble() * 0.1, Mth.sin(angle) * out);
            if (i % 2 == 0) {
                Minecraft.getInstance().particleEngine.add(Vapor.steam(level, x, ground.y + 0.1, z, Mth.cos(angle) * out * 0.3, 0.05, Mth.sin(angle) * out * 0.3, 0.3F));
            }
        }
    }

    private static void steamFromBoots(ClientLevel level, LivingEntity entity, float left) {
        RandomSource random = level.random;
        if (random.nextFloat() > left * (Fx.reduced() ? 0.4F : 1.0F)) {
            return;
        }

        float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
        double sideX = Mth.cos(yaw) * 0.13;
        double sideZ = Mth.sin(yaw) * 0.13;
        double sign = random.nextBoolean() ? 1.0 : -1.0;
        Vec3 at = entity.position();
        Minecraft.getInstance().particleEngine.add(
            Vapor.hotSteam(level, at.x + sideX * sign, at.y + 0.1 + random.nextDouble() * 0.2, at.z + sideZ * sign, (random.nextDouble() - 0.5) * 0.02, 0.025, (random.nextDouble() - 0.5) * 0.02, 0.16F)
        );
    }

    private static int color(ClientLevel level, BlockState block, BlockPos pos) {
        int rgb = block.getMapColor(level, pos).col;
        return rgb == 0 ? 0x8A7F70 : rgb;
    }

    /** The ground under the suit, if it is close: water counts as ground. */
    private static BlockHitResult ground(ClientLevel level, Entity entity, double reach) {
        Vec3 from = entity.position().add(0.0, 0.2, 0.0);
        BlockHitResult hit = level.clip(new ClipContext(from, from.subtract(0.0, reach + 0.2, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
        return hit.getType() == HitResult.Type.MISS ? null : hit;
    }

    static void clear() {
        TRACKS.clear();
    }

    private static final class Track {
        private boolean thrusting;
        private int steamUntil;
        private long seen;
        private Vec3 lastMark;
        private int markedAt;
    }
}

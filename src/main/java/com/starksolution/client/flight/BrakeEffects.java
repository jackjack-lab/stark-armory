package com.starksolution.client.flight;

import com.starksolution.client.recall.CameraShake;
import com.starksolution.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

/** What an emergency brake does to the air and to the ground: only looks, no block is touched. */
final class BrakeEffects {
    private static final int RING = 36;
    private static final double DUST_HEIGHT = 6.0;
    private static final float KICK = 0.9F;

    private BrakeEffects() {
    }

    /** The wave of air thrown ahead, and a short jolt for the pilot. */
    static void start(LivingEntity entity) {
        if (entity == Minecraft.getInstance().player) {
            CameraShake.kick(KICK);
        }

        Vec3 motion = entity.position().subtract(entity.xo, entity.yo, entity.zo);
        Vec3 ahead = motion.lengthSqr() < 1.0E-4 ? entity.getLookAngle() : motion.normalize();
        Vec3 side = Math.abs(ahead.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : ahead.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 up = side.cross(ahead);
        Vec3 center = entity.position().add(0.0, 0.9, 0.0).add(motion).add(ahead.scale(1.6));
        int count = ClientConfig.REDUCED_PARTICLES.get() ? RING / 3 : RING;
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0 * i / count;
            Vec3 out = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 at = center.add(out.scale(0.5));
            Vec3 speed = out.scale(0.55).add(motion.scale(0.5));
            entity.level().addParticle(ParticleTypes.CLOUD, at.x, at.y, at.z, speed.x, speed.y, speed.z);
        }
    }

    /** Close to the ground the jets raise its dust. */
    static void dust(ClientLevel level, LivingEntity entity, RandomSource random) {
        Vec3 from = entity.position().add(0.0, 0.5, 0.0);
        BlockHitResult hit = level.clip(new ClipContext(from, from.subtract(0.0, DUST_HEIGHT, 0.0), Block.COLLIDER, Fluid.NONE, entity));
        if (hit.getType() == Type.MISS) {
            return;
        }

        Vec3 ground = hit.getLocation();
        int count = Mth.ceil(10.0 * (1.0 - from.distanceTo(ground) / (DUST_HEIGHT + 1.0)));
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(hit.getBlockPos()));
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double far = 0.4 + random.nextDouble() * 1.4;
            double x = ground.x + Math.cos(angle) * far;
            double z = ground.z + Math.sin(angle) * far;
            level.addParticle(dust, x, ground.y + 0.1, z, Math.cos(angle) * 0.3, 0.15, Math.sin(angle) * 0.3);
            if (i % 3 == 0) {
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, ground.y + 0.1, z, Math.cos(angle) * 0.06, 0.02, Math.sin(angle) * 0.06);
            }
        }
    }
}

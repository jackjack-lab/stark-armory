package com.starksolution.client.recall;

import com.starksolution.recall.SuitPiece;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class PieceLockEffects {
    private static final DustParticleOptions NANO_DARK = new DustParticleOptions(new Vector3f(0.45F, 0.04F, 0.05F), 1.0F);
    private static final DustParticleOptions NANO_RED = new DustParticleOptions(new Vector3f(0.8F, 0.1F, 0.1F), 0.7F);
    private static final DustParticleOptions NANO_GOLD = new DustParticleOptions(new Vector3f(0.95F, 0.68F, 0.18F), 0.6F);

    private PieceLockEffects() {
    }

    public static void lock(ClientLevel level, LivingEntity wearer, SuitPiece piece, float power) {
        Vec3 at = piece.anchor(wearer);
        RandomSource random = level.random;

        for (int i = 0; i < 8; i++) {
            level.addParticle(
                ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, random.nextGaussian() * 0.15, random.nextDouble() * 0.15, random.nextGaussian() * 0.15
            );
        }

        level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0.0, 0.02, 0.0);
        if (wearer == Minecraft.getInstance().player) {
            CameraShake.kick(power);
        }
    }

    public static void nanoWave(ClientLevel level, LivingEntity wearer, SuitPiece piece, boolean forming) {
        Vec3 at = piece.anchor(wearer);
        RandomSource random = level.random;
        double radius = piece == SuitPiece.CHEST ? 0.4 : 0.25;

        for (int i = 0; i < 14; i++) {
            double angle = i / 14.0 * Math.PI * 2.0;
            double x = at.x + Math.cos(angle) * radius;
            double z = at.z + Math.sin(angle) * radius;
            double y = at.y + (random.nextDouble() - 0.5) * 0.4;
            DustParticleOptions dust = i % 3 == 0 ? NANO_GOLD : (i % 3 == 1 ? NANO_RED : NANO_DARK);
            double pull = forming ? -0.04 : 0.06;
            level.addParticle(dust, x, y, z, (x - at.x) * pull, 0.0, (z - at.z) * pull);
        }
    }
}

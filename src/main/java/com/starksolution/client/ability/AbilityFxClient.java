package com.starksolution.client.ability;

import com.starksolution.ability.AbilityFx;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.client.recall.CameraShake;
import com.starksolution.client.recall.PieceLockEffects;
import com.starksolution.recall.SuitPiece;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class AbilityFxClient {
    private static final DustParticleOptions NANO_RED = new DustParticleOptions(new Vector3f(0.75F, 0.08F, 0.08F), 0.8F);
    private static final DustParticleOptions NANO_GOLD = new DustParticleOptions(new Vector3f(0.95F, 0.68F, 0.18F), 0.8F);
    private static final Map<Integer, int[]> FLARES = new HashMap<>();

    private AbilityFxClient() {
    }

    public static void play(ClientLevel level, int entityId, AbilityFx fx, int duration, float power) {
        switch (fx) {
            case UNIBEAM_BEAM:
            case LASER_BEAM:
                BeamEffects.start(entityId, fx, duration, power);
                break;
            case FLARES:
                FLARES.put(entityId, new int[]{duration, duration});
                break;
            case NANO_FORM:
                if (level.getEntity(entityId) instanceof LivingEntity entity) {
                    nanoForm(level, entity);
                }
                break;
            case PIECE_LOCK:
                if (level.getEntity(entityId) instanceof LivingEntity entity) {
                    PieceLockEffects.lock(level, entity, SuitPiece.byId(duration), power);
                }
                break;
            case NANO_WAVE:
                if (level.getEntity(entityId) instanceof LivingEntity entity) {
                    PieceLockEffects.nanoWave(level, entity, SuitPiece.byId(duration), power > 0.5F);
                }
                break;
            case SONIC_BOOM:
                com.starksolution.client.flight.VapourCone.start(level, entityId, duration);
                break;
            case SHOCKWAVE:
                Entity source = level.getEntity(entityId);
                Entity me = Minecraft.getInstance().getCameraEntity();
                if (source != null && me != null) {
                    double reach = Math.max(8, duration);
                    double distance = me.distanceTo(source);
                    if (distance < reach) {
                        CameraShake.kick((float)(power * (1.0 - distance / reach)));
                    }
                }
        }
    }

    public static void tick(ClientLevel level) {
        com.starksolution.client.flight.VapourCone.tick(level);
        Iterator<Entry<Integer, int[]>> it = FLARES.entrySet().iterator();

        while (it.hasNext()) {
            Entry<Integer, int[]> e = it.next();
            int[] ticks = e.getValue();
            Entity entity = level.getEntity(e.getKey());
            if (entity != null && ticks[0] > 0) {
                flares(level, entity, ticks[0] == ticks[1] ? 30 : 3);
                ticks[0]--;
            } else {
                it.remove();
            }
        }
    }

    public static void clear() {
        FLARES.clear();
        com.starksolution.client.flight.VapourCone.clear();
    }

    private static void flares(ClientLevel level, Entity entity, int count) {
        RandomSource random = level.random;
        float bodyYaw = entity instanceof LivingEntity living ? living.yBodyRot : entity.getYRot();
        Vec3 origin = entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0).subtract(AbilityTargets.forward(bodyYaw).scale(0.3));

        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            double speed = 0.2 + random.nextDouble() * 0.25;
            double vx = Mth.cos(angle) * speed;
            double vz = Mth.sin(angle) * speed;
            double vy = 0.05 + random.nextDouble() * 0.25;
            level.addParticle(ParticleTypes.FIREWORK, origin.x, origin.y, origin.z, vx, vy, vz);
            if (i % 3 == 0) {
                level.addParticle(ParticleTypes.FLAME, origin.x, origin.y, origin.z, vx * 0.4, vy * 0.4, vz * 0.4);
            }
        }
    }

    private static void nanoForm(ClientLevel level, LivingEntity entity) {
        RandomSource random = level.random;
        Vec3 chest = AbilityTargets.chestPos(entity);

        for (int i = 0; i < 24; i++) {
            Vec3 point = switch (i % 3) {
                case 0 -> AbilityTargets.handPos(entity, false);
                case 1 -> AbilityTargets.handPos(entity, true);
                default -> chest;
            };
            level.addParticle(
                i % 2 == 0 ? NANO_RED : NANO_GOLD,
                point.x + random.nextGaussian() * 0.2,
                point.y + random.nextGaussian() * 0.2,
                point.z + random.nextGaussian() * 0.2,
                0.0,
                0.0,
                0.0
            );
        }
    }
}

package com.starksolution.client.flight;

import com.starksolution.client.particle.Vapor;
import com.starksolution.client.recall.CameraShake;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * What the boom of the sound barrier looks like (the server decides it, see flight/SonicBoom): a ring of vapour around the suit,
 * then for a moment a cone of it trailing back from the chest, and a jolt for whoever is near.
 */
public final class VapourCone {
    /** Ticks left, and all of them, for each suit with a cone. */
    private static final Map<Integer, int[]> CONES = new HashMap<>();
    private static final double REACH = 64.0;

    private VapourCone() {
    }

    public static void start(ClientLevel level, int entityId, int ticks) {
        Entity suit = level.getEntity(entityId);
        if (suit == null) {
            return;
        }

        CONES.put(entityId, new int[]{ticks, ticks});
        ring(level, suit, 48, 0.0, 14);
        Entity me = Minecraft.getInstance().getCameraEntity();
        if (me != null) {
            double distance = me.distanceTo(suit);
            if (me == suit) {
                CameraShake.kick(0.25F);
            } else if (distance < REACH) {
                CameraShake.kick((float)(0.7 * (1.0 - distance / REACH)));
            }
        }
    }

    public static void tick(ClientLevel level) {
        Iterator<Entry<Integer, int[]>> it = CONES.entrySet().iterator();
        while (it.hasNext()) {
            Entry<Integer, int[]> cone = it.next();
            int[] ticks = cone.getValue();
            Entity suit = level.getEntity(cone.getKey());
            if (suit == null || --ticks[0] <= 0) {
                it.remove();
                continue;
            }

            float left = ticks[0] / (float)ticks[1];
            ring(level, suit, Math.round(8 + 14 * left), 0.2 + level.random.nextDouble(), 5);
        }
    }

    public static void clear() {
        CONES.clear();
    }

    /** The most ticks any cone still has: 0 when there is none. */
    public static int left() {
        return CONES.values().stream().mapToInt(ticks -> ticks[0]).max().orElse(0);
    }

    /** Puffs on a ring around the chest, square to the way the suit goes, this far behind it; further back, wider. */
    private static void ring(ClientLevel level, Entity suit, int count, double back, int lifetime) {
        Vec3 motion = suit.position().subtract(suit.xo, suit.yo, suit.zo);
        Vec3 ahead = motion.lengthSqr() > 1.0E-4 ? motion.normalize() : suit.getLookAngle();
        Vec3 side = ahead.cross(Math.abs(ahead.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 up = side.cross(ahead).normalize();
        Vec3 chest = suit.position().add(0.0, suit.getBbHeight() * 0.5, 0.0).subtract(ahead.scale(0.4 + back));
        RandomSource random = level.random;
        double wide = 0.7 + 0.3 * back;
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0 * (i + random.nextDouble() * 0.6) / count;
            Vec3 out = side.scale(Mth.cos((float)angle)).add(up.scale(Mth.sin((float)angle)));
            Vec3 at = chest.add(out.scale(wide + random.nextDouble() * 0.15));
            // Carried along with the suit, a little outwards: the cone falls behind slowly.
            Vec3 speed = motion.scale(0.95).add(out.scale(0.04));
            Minecraft.getInstance().particleEngine.add(Vapor.shock(level, at.x, at.y, at.z, speed.x, speed.y, speed.z, 0.22F, lifetime));
        }
    }
}

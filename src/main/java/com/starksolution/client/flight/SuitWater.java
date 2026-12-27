package com.starksolution.client.flight;

import com.starksolution.client.fx.Fx;
import com.starksolution.client.particle.FoamRing;
import com.starksolution.config.ClientConfig;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModParticles;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A suit and the water: a splash going in fast, drops running off it coming out, plates that stay wet a while. Only looks. */
public final class SuitWater {
    /** Ticks the plates drip after coming out. */
    public static final int DRIPPING = 80;
    /** Ticks they still look wet. */
    public static final int WET = 120;
    private static final double SPLASH_SPEED = 0.35;
    private static final Map<Integer, Track> TRACKS = new HashMap<>();

    private SuitWater() {
    }

    static void tick(ClientLevel level, Player viewer) {
        long now = level.getGameTime();
        TRACKS.values().removeIf(track -> now - track.seen > 200L);
        for (Player player : level.players()) {
            if (player.distanceToSqr(viewer) > 64.0 * 64.0 || !wearsSuit(player)) {
                continue;
            }

            Track track = TRACKS.computeIfAbsent(player.getId(), id -> new Track());
            track.seen = now;
            boolean inWater = player.isInWater();
            Vec3 motion = player.position().subtract(player.xo, player.yo, player.zo);
            if (inWater && !track.inWater && motion.length() > SPLASH_SPEED && !player.isInvisible() && Fx.on(ClientConfig.WATER_DETAILS, player.position())) {
                splash(level, player, motion);
            }

            if (player.isInWaterRainOrBubble()) {
                track.wetAt = now;
            }

            long dry = now - track.wetAt;
            if (!inWater && dry < DRIPPING && !player.isInvisible() && Fx.on(ClientConfig.WATER_DETAILS, player.position())) {
                drip(level, player, 1.0F - (float)dry / DRIPPING);
            }

            track.inWater = inWater;
        }
    }

    /** How wet the plates of that one look, from 1 just out of the water to 0 dry. */
    public static float wetness(LivingEntity entity) {
        Track track = TRACKS.get(entity.getId());
        if (track == null || entity.level() == null) {
            return 0.0F;
        }

        long dry = entity.level().getGameTime() - track.wetAt;
        return dry >= WET ? 0.0F : 1.0F - (float)dry / WET;
    }

    private static void splash(ClientLevel level, Player player, Vec3 motion) {
        RandomSource random = level.random;
        Vec3 at = surface(level, player.position());
        float strength = (float)Mth.clamp(motion.length() / 1.2, 0.3, 1.0);
        Minecraft.getInstance().particleEngine.add(new FoamRing(level, at, 0.4F, 2.5F + 3.0F * strength, 1.2F, strength, 40));
        for (int i = 0; i < Fx.count(Mth.ceil(30 * strength)); i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double out = 0.1 + random.nextDouble() * 0.25 * strength;
            double up = 0.25 + random.nextDouble() * 0.45 * strength;
            level.addParticle(ModParticles.WATER_DROP.get(), at.x, at.y + 0.1, at.z, Mth.cos(angle) * out, up, Mth.sin(angle) * out);
            if (i % 2 == 0) {
                level.addParticle(ModParticles.WATER_MIST.get(), at.x + Mth.cos(angle) * 0.5, at.y + 0.1, at.z + Mth.sin(angle) * 0.5, Mth.cos(angle) * out * 0.6, up * 0.6, Mth.sin(angle) * out * 0.6);
            }

            level.addParticle(ParticleTypes.SPLASH, at.x + (random.nextDouble() - 0.5) * 1.6, at.y + 0.1, at.z + (random.nextDouble() - 0.5) * 1.6, 0.0, 0.0, 0.0);
        }

        // The air it took down with it.
        Vec3 down = player.position();
        for (int i = 0; i < Fx.count(20); i++) {
            level.addParticle(
                ParticleTypes.BUBBLE, down.x + (random.nextDouble() - 0.5) * 0.8, down.y + random.nextDouble() * 1.6, down.z + (random.nextDouble() - 0.5) * 0.8,
                (random.nextDouble() - 0.5) * 0.1, 0.05 + random.nextDouble() * 0.1, (random.nextDouble() - 0.5) * 0.1
            );
        }
    }

    private static void drip(ClientLevel level, Player player, float left) {
        RandomSource random = level.random;
        float wanted = (Fx.reduced() ? 0.8F : 2.5F) * left;
        int count = Mth.floor(wanted) + (random.nextFloat() < Mth.frac(wanted) ? 1 : 0);
        AABB box = player.getBoundingBox();
        for (int i = 0; i < count; i++) {
            double x = Mth.lerp(random.nextDouble(), box.minX, box.maxX);
            double y = Mth.lerp(random.nextDouble(), box.minY + 0.2, box.maxY - 0.1);
            double z = Mth.lerp(random.nextDouble(), box.minZ, box.maxZ);
            level.addParticle(ParticleTypes.FALLING_WATER, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    private static Vec3 surface(ClientLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        for (int i = 0; i < 4 && level.getFluidState(pos.above()).is(FluidTags.WATER); i++) {
            pos = pos.above();
        }

        return new Vec3(at.x, pos.getY() + level.getFluidState(pos).getHeight(level, pos), at.z);
    }

    private static boolean wearsSuit(LivingEntity entity) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (entity.getItemBySlot(slot).getItem() instanceof SuitArmorItem) {
                return true;
            }
        }

        return false;
    }

    static void clear() {
        TRACKS.clear();
    }

    private static final class Track {
        private boolean inWater;
        private long wetAt = -1000L;
        private long seen;
    }
}

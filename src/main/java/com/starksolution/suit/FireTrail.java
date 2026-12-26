package com.starksolution.suit;

import com.starksolution.ability.AbilityTargets;
import com.starksolution.registry.ModEffects;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** What the boost leaves behind for two seconds: it sets creatures on fire, never blocks. */
@EventBusSubscriber(modid = "starkarmory")
public final class FireTrail {
    private static final int LIFETIME = 40;
    private static final int BURN_SECONDS = 5;
    private static final Map<UUID, Deque<Point>> TRAILS = new HashMap<>();

    private FireTrail() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase != Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }

        boolean boosting = player.isAlive() && player.hasEffect(ModEffects.BOOST_RUN.get());
        Deque<Point> trail = TRAILS.get(player.getUUID());
        if (trail == null) {
            if (!boosting) {
                return;
            }

            trail = new ArrayDeque<>();
            TRAILS.put(player.getUUID(), trail);
        }

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Vec3 at = player.position().add(0.0, 0.5, 0.0);
        if (boosting) {
            Vec3 from = trail.isEmpty() || trail.getLast().level() != level.dimension() || trail.getLast().at().distanceTo(at) > 12.0 ? at : trail.getLast().at();
            trail.addLast(new Point(from, at, level.dimension(), now));
        }

        trail.removeIf(p -> now - p.time() > LIFETIME || p.level() != level.dimension());
        for (Point point : trail) {
            if ((now + point.time()) % 4L == 0L) {
                Vec3 middle = point.from().lerp(point.at(), level.random.nextDouble());
                level.sendParticles(ParticleTypes.FLAME, middle.x, middle.y, middle.z, 2, 0.2, 0.2, 0.2, 0.01);
            }

            if ((now + point.time()) % 5L == 0L) {
                for (LivingEntity target : level.getEntitiesOfClass(
                    LivingEntity.class, new AABB(point.from(), point.at()).inflate(1.0), e -> AbilityTargets.canHarm(player, e) && !e.fireImmune()
                )) {
                    if (target.getRemainingFireTicks() < 40) {
                        target.setSecondsOnFire(BURN_SECONDS);
                    }
                }
            }
        }

        if (trail.isEmpty()) {
            TRAILS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        TRAILS.remove(event.getEntity().getUUID());
    }

    private record Point(Vec3 from, Vec3 at, net.minecraft.resources.ResourceKey<Level> level, long time) {
    }
}

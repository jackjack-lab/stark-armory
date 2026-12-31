package com.starksolution.flight;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory")
public final class FlightEvents {
    private FlightEvents() {
    }

    /**
     * With a command, or with the travels of another mod, Minecraft makes a new player on the client and does not tell it that it may fly: the suit
     * stayed on the ground until the next change of game mode.
     */
    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        event.getEntity().onUpdateAbilities();
        StarkPlayerData.get(event.getEntity()).ifPresent(StarkPlayerData::forgetFlightStateSent);
    }

    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit
            && hit.getEntity() instanceof ServerPlayer player
            && StarkPlayerData.get(player).map(data -> data.flight().deflecting()).orElse(false)) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            deflect(player, event.getProjectile());
        }
    }

    /** Thrown away from the body, never back at full strength. */
    private static void deflect(ServerPlayer player, Projectile projectile) {
        Vec3 out = projectile.position().subtract(player.position().add(0.0, player.getBbHeight() / 2.0F, 0.0));
        double speed = projectile.getDeltaMovement().length();
        if (out.lengthSqr() < 1.0E-4) {
            out = projectile.getDeltaMovement().reverse();
        }

        projectile.setDeltaMovement(out.normalize().scale(speed * 0.7));
        projectile.hurtMarked = true;
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, projectile.getX(), projectile.getY(), projectile.getZ(), 6, 0.1, 0.1, 0.1, 0.2);
            level.playSound(null, projectile.getX(), projectile.getY(), projectile.getZ(), ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 0.7F, 1.6F);
        }
    }
}

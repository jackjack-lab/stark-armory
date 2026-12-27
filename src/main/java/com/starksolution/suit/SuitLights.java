package com.starksolution.suit;

import com.starksolution.block.SuitLightBlock;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.registry.ModBlocks;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Light that moves with what shines: the thrusters on the ground below, a charging palm, the chest reactor in the dark, shots and explosions.
 * Each place is an invisible block that goes out by itself a few ticks after the last time it was asked for: seen by everybody, with or without shaders.
 */
@EventBusSubscriber(modid = "starkarmory")
public final class SuitLights {
    public static final int FLIGHT = 12;
    public static final int BOOST = 15;
    public static final int PALM = 11;
    public static final int REACTOR = 8;
    public static final int SHOT = 12;
    public static final int EXPLOSION = 15;
    /** Ticks a light lasts once nobody asks for it any more. */
    private static final int HOLD = 3;
    /** Below this light from the sky the chest reactor lights what is in front. */
    private static final int DARK = 8;
    /** Below this share of its charge the reactor blinks. */
    private static final float LOW_BATTERY = 0.1F;
    private static final Map<ResourceKey<Level>, Map<BlockPos, Long>> UNTIL = new HashMap<>();
    private static final Direction[] AROUND = {Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    private SuitLights() {
    }

    /** Lights exactly this place for the next ticks: only air, water or one of these lights can take it. */
    public static boolean light(ServerLevel level, BlockPos pos, int brightness, int ticks) {
        if (!CommonConfig.LIGHTS.get() || brightness <= 0 || !level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }

        BlockState state = level.getBlockState(pos);
        boolean ours = state.is(ModBlocks.SUIT_LIGHT.get());
        boolean water = state.is(Blocks.WATER) && state.getFluidState().isSource();
        if (!ours && !water && !state.isAir()) {
            return false;
        }

        long until = level.getGameTime() + Math.max(1, ticks);
        UNTIL.computeIfAbsent(level.dimension(), key -> new HashMap<>()).merge(pos.immutable(), until, Math::max);
        int level15 = Math.min(15, brightness);
        if (!ours) {
            level.setBlock(pos, ModBlocks.SUIT_LIGHT.get().defaultBlockState().setValue(SuitLightBlock.LEVEL, level15).setValue(SuitLightBlock.WATERLOGGED, water), 2);
        } else if (state.getValue(SuitLightBlock.LEVEL) != level15) {
            level.setBlock(pos, state.setValue(SuitLightBlock.LEVEL, level15), 2);
        }

        return true;
    }

    /** Lights the place of that point, or the first free one next to it. */
    public static boolean near(ServerLevel level, Vec3 at, int brightness, int ticks) {
        BlockPos pos = BlockPos.containing(at);
        if (light(level, pos, brightness, ticks)) {
            return true;
        }

        for (Direction side : AROUND) {
            if (light(level, pos.relative(side), brightness, ticks)) {
                return true;
            }
        }

        return false;
    }

    /** A flash that lasts a moment, for a shot or an explosion. */
    public static void flash(ServerLevel level, Vec3 at, int brightness, int ticks) {
        near(level, at, brightness, ticks);
    }

    public static boolean wanted(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Long> lit = UNTIL.get(level.dimension());
        Long until = lit == null ? null : lit.get(pos);
        if (until != null && until > level.getGameTime()) {
            return true;
        }

        if (lit != null) {
            lit.remove(pos);
        }

        return false;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase != Phase.END || !(event.player instanceof ServerPlayer player) || !CommonConfig.LIGHTS.get() || !player.isAlive() || player.isSpectator()) {
            return;
        }

        if (SuitAccess.active(player) == null) {
            return;
        }

        StarkPlayerData data = StarkPlayerData.get(player).orElse(null);
        if (data == null) {
            return;
        }

        ServerLevel level = player.serverLevel();
        boolean flying = data.motion().wasSuitFlying();
        // Fast flight needs a new place every tick, or the light stays behind.
        if (!flying && player.tickCount % 2 != 0) {
            return;
        }

        int best = 0;
        Vec3 where = null;
        if (flying && CommonConfig.LIGHTS_FLIGHT.get()) {
            best = data.flight().boosting() ? BOOST : FLIGHT;
            where = player.position().add(0.0, 0.3, 0.0);
        }

        if (data.abilities().aiming() && CommonConfig.LIGHTS_REPULSORS.get() && PALM > best) {
            best = PALM;
            where = player.getEyePosition().add(player.getLookAngle().scale(1.2)).subtract(0.0, 0.4, 0.0);
        }

        if (best == 0 && CommonConfig.LIGHTS_REACTOR.get() && reactorShines(player, data, level)) {
            Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(1.2);
            best = REACTOR;
            where = player.position().add(ahead).add(0.0, 1.1, 0.0);
        }

        if (best > 0) {
            near(level, where, best, HOLD);
        }
    }

    /** In the dark the reactor lights what is in front of the chest; almost empty, it blinks. */
    private static boolean reactorShines(ServerPlayer player, StarkPlayerData data, ServerLevel level) {
        ChestReactor reactor = data.reactor();
        if (reactor.power() == ChestReactor.Power.OFF || SuitCapabilities.of(player).energy(player) <= 0) {
            return false;
        }

        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        int sky = level.getBrightness(LightLayer.SKY, eyes) - level.getSkyDarken();
        if (sky >= DARK) {
            return false;
        }

        return !reactor.installed() || reactor.ratio() >= LOW_BATTERY || level.getGameTime() / 8L % 2L == 0L;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        UNTIL.clear();
    }
}

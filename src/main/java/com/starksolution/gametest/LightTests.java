package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.block.SuitLightBlock;
import com.starksolution.registry.ModBlocks;
import com.starksolution.suit.SuitLights;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The lights that suits, shots and explosions leave on what is around them. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class LightTests {
    private static boolean lit(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.SUIT_LIGHT.get());
    }

    /** A light nobody renews goes out by itself, and it never takes the place of a block. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void lightGoesOutAndNeverReplacesBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos air = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos stone = helper.absolutePos(new BlockPos(2, 2, 1));
        level.setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        check(SuitLights.light(level, air, 12, 3), "no light in the air");
        check(!SuitLights.light(level, stone, 12, 3), "a light took the place of stone");
        check(level.getBlockState(stone).is(Blocks.STONE), "the stone is gone");
        BlockState state = level.getBlockState(air);
        check(lit(level, air) && state.getLightEmission(level, air) == 12, "the light is " + state);
        helper.runAfterDelay(15, () -> {
            check(level.getBlockState(air).isAir(), "still lit: " + level.getBlockState(air));
            helper.succeed();
        });
    }

    /** As long as it is asked for again it stays, then it goes out. */
    @GameTest(template = "empty", timeoutTicks = 80)
    public static void renewedLightStays(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 3, 1));
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        int[] age = {0};
        helper.onEachTick(() -> {
            age[0]++;
            if (age[0] <= 25) {
                SuitLights.light(level, pos, 9, 3);
            }

            if (age[0] == 25) {
                check(lit(level, pos), "gone while it was still asked for");
            } else if (age[0] == 45) {
                check(level.getBlockState(pos).isAir(), "still lit: " + level.getBlockState(pos));
                helper.succeed();
            }
        });
    }

    /** Water is never touched: with shaders a block in the water shows as a dark hole. Over the water the air above is lit. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void lightNeverGoesIntoWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 2));
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        check(!SuitLights.light(level, pos, 12, 3), "a light went into the water");
        check(level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource(), "the water changed: " + level.getBlockState(pos));
        check(SuitLights.near(level, net.minecraft.world.phys.Vec3.atCenterOf(pos), 12, 3), "nothing lit over the water");
        check(lit(level, pos.above()) && level.getBlockState(pos).is(Blocks.WATER), "not the air above the water");
        helper.succeed();
    }

    /** A suit in flight lights what is under it; once it stops flying, the light goes out. */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void flyingSuitLightsBelow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestSuits.duelist(helper, "mark_3", 3.0);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        AbilityTests.run(helper, player, age -> {
            player.setDeltaMovement(Vec3.ZERO);
            if (age == 15) {
                check(near(level, player), "nothing lit around a suit in flight");
                player.getAbilities().flying = false;
                player.getAbilities().mayfly = false;
                player.onUpdateAbilities();
            } else if (age == 40) {
                check(!near(level, player), "still lit after the flight");
                AbilityTests.done(helper, player);
            }
        });
    }

    private static boolean near(ServerLevel level, ServerPlayer player) {
        return BlockPos.betweenClosedStream(player.blockPosition().offset(-2, -2, -2), player.blockPosition().offset(2, 3, 2)).anyMatch(pos -> lit(level, pos));
    }

    /** The glass of a case shows what stands in front of it mirrored, where the eye sees it, cut at the edges; nothing from behind. */
    @GameTest(template = "empty")
    public static void theCaseGlassMirrorsWhatStandsInFront(GameTestHelper helper) {
        net.minecraft.world.phys.Vec3 eye = new net.minecraft.world.phys.Vec3(0.0, 1.0, 2.0);
        com.starksolution.block.GlassMirror glass = new com.starksolution.block.GlassMirror(net.minecraft.world.phys.Vec3.ZERO,
            new net.minecraft.world.phys.Vec3(1.0, 0.0, 0.0), new net.minecraft.world.phys.Vec3(0.0, 1.0, 0.0), new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0),
            -1.0, 1.0, 0.0, 2.0, eye);
        helper.assertTrue(glass.seen(), "The eye is in front of the glass");
        double[] face = glass.onGlass(new net.minecraft.world.phys.Vec3(0.0, 1.0, 1.0));
        helper.assertTrue(face != null && Math.abs(face[0]) < 1.0E-9 && Math.abs(face[1] - 1.0) < 1.0E-9, "Straight ahead at eye height: " + java.util.Arrays.toString(face));
        double[] aside = glass.onGlass(new net.minecraft.world.phys.Vec3(0.5, 1.0, 2.0));
        helper.assertTrue(aside != null && Math.abs(aside[0] - 0.25) < 1.0E-9, "Half way to a point beside the eye: " + java.util.Arrays.toString(aside));
        helper.assertTrue(glass.onGlass(new net.minecraft.world.phys.Vec3(0.0, 1.0, -0.5)) == null, "Nothing behind the glass is mirrored");
        // Drawn nearer than the glass on the same line to the eye: the same place on the screen.
        net.minecraft.world.phys.Vec3 nearer = glass.towardEye(0.5, 1.0, 0.5);
        helper.assertTrue(Math.abs(nearer.z - 0.5) < 1.0E-9 && Math.abs(nearer.x - 0.375) < 1.0E-9 && Math.abs(nearer.y - 1.0) < 1.0E-9, "On the line to the eye: " + nearer);
        // A square half out on the left, carrying a value from 0 to 1 across it: cut where the glass ends, the value half way.
        java.util.List<double[]> cut = glass.clip(java.util.List.of(new double[]{-2.0, 0.5, 0.0}, new double[]{0.0, 0.5, 1.0}, new double[]{0.0, 1.5, 1.0}, new double[]{-2.0, 1.5, 0.0}));
        double left = cut.stream().mapToDouble(c -> c[0]).min().orElse(9.0);
        double carried = cut.stream().filter(c -> Math.abs(c[0] + 1.0) < 1.0E-9).mapToDouble(c -> c[2]).average().orElse(9.0);
        helper.assertTrue(cut.size() == 4 && Math.abs(left + 1.0) < 1.0E-9 && Math.abs(carried - 0.5) < 1.0E-9, "Cut at the edge: " + cut.size() + " corners, left " + left + ", value " + carried);
        helper.assertTrue(glass.clip(java.util.List.of(new double[]{3.0, 0.5}, new double[]{4.0, 0.5}, new double[]{4.0, 1.5})).isEmpty(), "Wholly beside the glass: nothing");
        // One's front faces the glass and is seen in it; one's back is not.
        net.minecraft.world.phys.Vec3 chest = new net.minecraft.world.phys.Vec3(0.0, 1.0, 1.0);
        helper.assertTrue(glass.facesEye(chest, new net.minecraft.world.phys.Vec3(0.0, 0.0, -1.0)), "The front is seen");
        helper.assertFalse(glass.facesEye(chest, new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0)), "The back is not");
        helper.assertFalse(new com.starksolution.block.GlassMirror(net.minecraft.world.phys.Vec3.ZERO, new net.minecraft.world.phys.Vec3(1.0, 0.0, 0.0),
            new net.minecraft.world.phys.Vec3(0.0, 1.0, 0.0), new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0), -1.0, 1.0, 0.0, 2.0, new net.minecraft.world.phys.Vec3(0.0, 1.0, -2.0)).seen(),
            "From inside the case there is no reflection");
        helper.succeed();
    }
}

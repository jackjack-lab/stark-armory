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
}

package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.acheron.AcheronBoss;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.config.CommonConfig;
import com.starksolution.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The heavy attacks of the four captains. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class NoteBossTests {
    private static int count(ServerLevel level, Vec3 center, int from, int to, Block block) {
        BlockPos at = BlockPos.containing(center);
        return (int)BlockPos.betweenClosedStream(at.offset(-12, from, -12), at.offset(12, to, 12)).filter(pos -> level.getBlockState(pos).is(block)).count();
    }

    /** Hurts whoever stays where it lands, breaks what is weak, never chests nor the last floor; forbidden, it breaks nothing. */
    private static void heavy(GameTestHelper helper, AcheronKind kind, int site, boolean allowed) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, site);
        ServerPlayer[] player = new ServerPlayer[1];
        AcheronBoss[] boss = new AcheronBoss[1];
        int[] before = new int[3];
        int[] age = {0};
        float[] most = new float[1];
        helper.onEachTick(() -> {
            if (!TestSuits.areaTicking(helper, center)) {
                return;
            }

            int t = ++age[0];
            BlockPos ground = BlockPos.containing(center).below();
            if (t == 1) {
                level.getServer().setDifficulty(Difficulty.NORMAL, true);
                BlockPos.betweenClosed(ground.offset(-12, -1, -12), ground.offset(12, 0, 12)).forEach(at -> level.setBlock(at, Blocks.STONE.defaultBlockState(), 2));
                for (BlockPos at : BlockPos.betweenClosed(ground.offset(-1, 1, 6), ground.offset(1, 2, 6))) {
                    level.setBlock(at, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                }

                level.setBlock(ground.offset(2, 1, 5), Blocks.CHEST.defaultBlockState(), 2);
                before[0] = count(level, center, -1, -1, Blocks.STONE);
                before[1] = count(level, center, 0, 2, Blocks.OAK_PLANKS);
                before[2] = count(level, center, -2, -2, Blocks.STONE);
                player[0] = TestSuits.rider(helper);
                player[0].setGameMode(GameType.SURVIVAL);
                player[0].setPos(center.add(0.0, 0.0, 5.0));
                boss[0] = (AcheronBoss)ModEntities.acheron(kind).create(level);
                boss[0].setPos(center.add(0.0, 0.0, -5.0));
                boss[0].guard(BlockPos.containing(center));
                level.addFreshEntity(boss[0]);
            } else if (t == 70) {
                boss[0].setNoAi(false);
                player[0].setHealth(player[0].getMaxHealth());
                most[0] = player[0].getHealth();
                boss[0].breaksBlocks(allowed);
                boss[0].heavy(level, player[0]);
            } else if (t > 70 && t < 160) {
                // It stays where it is for all of it.
                player[0].setPos(center.add(0.0, 0.0, 5.0));
                player[0].setDeltaMovement(Vec3.ZERO);
                most[0] = Math.min(most[0], player[0].getHealth());
                player[0].setHealth(player[0].getMaxHealth());
            } else if (t == 160) {
                int floor = before[0] - count(level, center, -1, -1, Blocks.STONE);
                int wall = before[1] - count(level, center, 0, 2, Blocks.OAK_PLANKS);
                int below = before[2] - count(level, center, -2, -2, Blocks.STONE);
                boolean chest = level.getBlockState(ground.offset(2, 1, 5)).is(Blocks.CHEST);
                float left = most[0];
                float full = player[0].getMaxHealth();
                level.getEntitiesOfClass(AcheronMob.class, new AABB(center, center).inflate(60.0)).forEach(AcheronMob::discard);
                player[0].discard();
                check(left < full - 3.0F, kind + " did not hurt: " + left);
                check(chest, kind + " broke the chest");
                check(below == 0, kind + " dug through the floor: " + below);
                check(allowed ? floor + wall > 4 : floor + wall == 0, kind + " broke " + floor + " of the floor, " + wall + " of the wall");
                helper.succeed();
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void theSmelterThrowsABoulder(GameTestHelper helper) {
        heavy(helper, AcheronKind.SMELTER, 126, true);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void theCastellanLeaps(GameTestHelper helper) {
        heavy(helper, AcheronKind.CASTELLAN, 127, true);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void theAuditorStamps(GameTestHelper helper) {
        heavy(helper, AcheronKind.AUDITOR, 128, true);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void flockDropsBombs(GameTestHelper helper) {
        heavy(helper, AcheronKind.FLOCK, 129, true);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void aServerCanKeepItsArenasWhole(GameTestHelper helper) {
        check(CommonConfig.ACHERON_BOSSES_BREAK.get(), "off from the start");
        heavy(helper, AcheronKind.SMELTER, 130, false);
    }
}

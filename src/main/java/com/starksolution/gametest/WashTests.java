package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.flight.Wash;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The jets over the water. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class WashTests {
    /** Standing in the air makes rings, going by makes a trail, and between the two there is no jump. */
    @GameTest(template = "empty")
    public static void ringsWhenStillTrailWhenFast(GameTestHelper helper) {
        Wash still = Wash.of(2.0, 0.0);
        check(still.rings() > 0.5F && still.spray() == 0.0F, "still: " + still);
        Wash fast = Wash.of(2.0, 1.5);
        check(fast.spray() > 0.5F && fast.rings() == 0.0F, "fast: " + fast);
        Wash before = Wash.of(2.0, 0.0);
        for (double speed = 0.0; speed < 3.0; speed += 0.02) {
            Wash now = Wash.of(2.0, speed);
            check(Math.abs(now.rings() - before.rings()) < 0.1F && Math.abs(now.spray() - before.spray()) < 0.1F, "a jump at " + speed);
            check(now.rings() + now.spray() > 0.4F, "nothing at " + speed);
            before = now;
        }

        for (double speed : new double[]{0.0, 1.5}) {
            Wash low = Wash.of(1.0, speed);
            Wash high = Wash.of(6.0, speed);
            check(low.rings() + low.spray() > high.rings() + high.spray(), "as strong from above, at " + speed);
            check(high.rings() + high.spray() > 0.0F, "too weak from six blocks");
            check(Wash.of(20.0, speed).equals(Wash.NONE), "from twenty blocks");
        }

        helper.succeed();
    }

    private static Vec3 over(GameTestHelper helper, Block below, boolean roof) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlock(at, below.defaultBlockState(), 2);
        level.setBlock(at.above(2), (roof ? Blocks.GLASS : Blocks.AIR).defaultBlockState(), 2);
        ArmorStand pilot = EntityType.ARMOR_STAND.create(level);
        pilot.setPos(Vec3.atBottomCenterOf(at.above(4)));
        Vec3 hit = Wash.water(level, pilot);
        level.setBlock(at.above(2), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        return hit;
    }

    /** Only water, and only with nothing in between. */
    @GameTest(template = "empty")
    public static void theJetsFindTheWater(GameTestHelper helper) {
        double top = helper.absolutePos(new BlockPos(1, 1, 1)).getY();
        Vec3 water = over(helper, Blocks.WATER, false);
        check(water != null && water.y > top + 0.8 && water.y < top + 1.0, "water: " + water);
        check(over(helper, Blocks.WATER, true) == null, "through the glass");
        check(over(helper, Blocks.STONE, false) == null, "stone");
        check(over(helper, Blocks.LAVA, false) == null, "lava");
        helper.succeed();
    }
}

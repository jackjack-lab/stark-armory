package com.starkarmory.gametest;

import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityTuning;
import com.starkarmory.ability.ModAbilities;
import com.starkarmory.recall.AssemblyDelivery;
import com.starkarmory.recall.DeliveryManager;
import com.starkarmory.recall.SpawnPoints;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.suit.SuitPowers;
import java.util.function.IntConsumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The numbers of docs/ABILITIES.md, measured on a target without armor. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class AbilityTests {
    /** Ticks the player and calls back with the age of the test. */
    static void run(GameTestHelper helper, ServerPlayer player, IntConsumer step) {
        int[] age = {0};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) {
                TestSuits.tick(player);
                step.accept(++age[0]);
            }
        });
    }

    static void done(GameTestHelper helper, ServerPlayer player, LivingEntity... targets) {
        player.discard();
        for (LivingEntity target : targets) {
            target.discard();
        }

        helper.succeed();
    }

    /** Fires once and compares the health the target lost. */
    static void strike(GameTestHelper helper, String suit, String ability, double height, double ahead, int wait, float expected, float tolerance) {
        ServerPlayer player = TestSuits.duelist(helper, suit, height);
        LivingEntity target = TestSuits.target(player, ahead, 0.0);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, ability, target.getId());
            } else if (age == 5 + wait) {
                float lost = TestSuits.lost(target);
                check(Math.abs(lost - expected) <= tolerance, suit + " " + ability + ": expected " + expected + ", got " + lost);
                done(helper, player, target);
            }
        });
    }

    @GameTest(template = "empty")
    public static void everyListedSuitHasAbilities(GameTestHelper helper) {
        for (int i = 1; i <= 50; i++) {
            SuitDefinition suit = TestSuits.suit("mark_" + i);
            check(suit.signature() != null && ModAbilities.of(suit).size() >= 3, suit.id() + " has too few abilities");
            for (Ability ability : ModAbilities.of(suit)) {
                boolean free = ability.energyCost(suit, 1.0F) <= 0;
                check(!free, suit.id() + " " + ability.id() + " costs nothing");
            }

            if (i > 1 && i != 38 && !suit.mech()) {
                check(suit.stats().canFly(), suit.id() + " cannot fly");
                check(ModAbilities.has(suit, ModAbilities.REPULSOR.get()), suit.id() + " has no repulsors");
            }
        }

        check(AbilityTuning.snapshot().size() >= 5, "ability values not loaded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mark1Rocket(GameTestHelper helper) {
        strike(helper, "mark_1", "cave_rocket", 400, 10, 40, 12, 0.1F);
    }

    @GameTest(template = "empty")
    public static void mark3ForearmRocket(GameTestHelper helper) {
        strike(helper, "mark_3", "forearm_rockets", 435, 12, 40, 14, 0.1F);
    }

    @GameTest(template = "empty")
    public static void mark3ShoulderShots(GameTestHelper helper) {
        strike(helper, "mark_3", "precision_strike", 470, 10, 5, 5, 0.1F);
    }

    /** Ten damage per second for two seconds. */
    @GameTest(template = "empty")
    public static void mark6Laser(GameTestHelper helper) {
        strike(helper, "mark_6", "wrist_laser", 505, 12, 42, 20, 2.1F);
    }

    /** All twelve missiles count, even on a single target. */
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void mark7Missiles(GameTestHelper helper) {
        strike(helper, "mark_7", "micro_missiles", 540, 14, 90, 48, 0.1F);
    }

    /** Above Y 220 the thrusters freeze and come back only further down. */
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void mark2Freezes(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_2", 0);
        run(helper, player, age -> {
            double x = player.getX();
            double z = player.getZ();
            if (age <= 60) {
                player.setPos(x, 230.0, z);
                if (age < 5) {
                    player.getAbilities().flying = true;
                }
            }

            if (age == 60) {
                check(SuitPowers.flightLocked(player) && !player.getAbilities().flying, "still flying at Y 230");
                player.setPos(x, 215.0, z);
            } else if (age == 75) {
                check(!SuitPowers.flightLocked(player), "still frozen at Y 215");
                done(helper, player);
            }
        });
    }

    /** The suitcase suit is on within three seconds. */
    @GameTest(template = "empty", timeoutTicks = 140)
    public static void mark5InThreeSeconds(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        Vec3 at = helper.absoluteVec(new Vec3(0.0, 575.0, 0.0));
        player.setPos(at);
        SuitDefinition suit = TestSuits.suit("mark_5");
        AssemblyDelivery delivery = new AssemblyDelivery(
            helper.getLevel(), null, player, player.getUUID(), suit, TestSuits.items(suit), AssemblyDelivery.Style.FLY,
            SpawnPoints.scatter(at.add(3.0, 0.0, 0.0), helper.getLevel().random), true
        );
        DeliveryManager.start(delivery);
        run(helper, player, age -> {
            if (SuitCapabilities.fullSuit(player) == suit) {
                check(age >= 30 && age <= 64, "dressed in " + age + " ticks");
                done(helper, player);
            }
        });
    }
}

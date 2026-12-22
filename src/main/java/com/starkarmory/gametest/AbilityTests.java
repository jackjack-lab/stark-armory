package com.starkarmory.gametest;

import com.starkarmory.ability.AbilityToggles;
import com.starkarmory.ability.AbilityManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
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

    /** Holds the key for the given ticks, then lets go. */
    static void charged(GameTestHelper helper, String suit, String ability, double height, double ahead, int hold, float expected, float tolerance) {
        ServerPlayer player = TestSuits.duelist(helper, suit, height);
        LivingEntity target = TestSuits.target(player, ahead, 0.0);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, ability);
            } else if (age == 5 + hold) {
                AbilityManager.onInput(player, new ResourceLocation("starkarmory", ability), false, new int[0]);
            } else if (age == 12 + hold) {
                float lost = TestSuits.lost(target);
                check(Math.abs(lost - expected) <= tolerance, suit + " " + ability + ": expected " + expected + ", got " + lost);
                done(helper, player, target);
            }
        });
    }

    static boolean on(ServerPlayer player, String ability) {
        return AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.get(new ResourceLocation("starkarmory", ability)));
    }

    /** The cloak drops at the first blow, which hits half as hard again, and stays off while it recharges. */
    @GameTest(template = "empty")
    public static void mark15Cloak(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_15", 610);
        LivingEntity target = TestSuits.target(player, 2.5, 0.0);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "camouflage");
                check(on(player, "camouflage"), "the cloak did not start");
            } else if (age == 20) {
                target.hurt(player.damageSources().indirectMagic(player, player), 10.0F);
                TestSuits.near(15.0, TestSuits.lost(target), "first hit");
                check(!on(player, "camouflage"), "still cloaked after the attack");
            } else if (age == 45) {
                TestSuits.use(player, "camouflage");
                check(!on(player, "camouflage"), "cloaked again without recharging");
                done(helper, player, target);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void mark17Cone(GameTestHelper helper) {
        charged(helper, "mark_17", "heart_beam", 645, 14, 62, 30, 0.1F);
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void mark18Missiles(GameTestHelper helper) {
        strike(helper, "mark_18", "missile_barrage", 680, 14, 90, 48, 0.1F);
    }

    @GameTest(template = "empty")
    public static void mark19Claws(GameTestHelper helper) {
        strike(helper, "mark_19", "claw_dash", 715, 2.5, 12, 12, 0.1F);
    }

    /** Diamond ore gives more than one gem on average, and exactly one without the golden suit. */
    @GameTest(template = "empty")
    public static void mark21Fortune(GameTestHelper helper) {
        ServerPlayer lucky = TestSuits.duelist(helper, "mark_21", 750);
        ServerPlayer plain = TestSuits.duelist(helper, "mark_20", 750);
        int[] gems = new int[2];
        for (int i = 0; i < 300; i++) {
            for (int k = 0; k < 2; k++) {
                ServerPlayer digger = k == 0 ? lucky : plain;
                for (ItemStack drop : Block.getDrops(
                    Blocks.DIAMOND_ORE.defaultBlockState(), helper.getLevel(), digger.blockPosition(), null, digger, new ItemStack(Items.IRON_PICKAXE)
                )) {
                    gems[k] += drop.getCount();
                }
            }
        }

        check(gems[1] == 300 && gems[0] > 340 && gems[0] < 460, "gems with and without Fortune I: " + gems[0] + ", " + gems[1]);
        lucky.discard();
        plain.discard();
        helper.succeed();
    }

    /** The trail burns what is near it. */
    @GameTest(template = "empty")
    public static void mark22Trail(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_22", 785);
        LivingEntity target = TestSuits.target(player, 1.6, 0.0);
        run(helper, player, age -> {
            if (age == 5) {
                check(!target.isOnFire(), "burning too early");
                TestSuits.use(player, "boost");
            } else if (age == 25) {
                check(target.getRemainingFireTicks() > 0, "the trail does not burn");
                done(helper, player, target);
            }
        });
    }

    @GameTest(template = "empty")
    public static void mark24Charge(GameTestHelper helper) {
        strike(helper, "mark_24", "bull_charge", 820, 2.5, 16, 14, 0.1F);
    }

    @GameTest(template = "empty")
    public static void mark25Punches(GameTestHelper helper) {
        strike(helper, "mark_25", "rapid_punches", 855, 3, 22, 30, 0.1F);
    }

    /** One broken block takes the wall around it along, bare-handed. */
    @GameTest(template = "empty")
    public static void mark25Digs(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_25", 890);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos middle = BlockPos.containing(player.getEyePosition()).south(2);
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                helper.getLevel().setBlockAndUpdate(middle.offset(a, b, 0), Blocks.STONE.defaultBlockState());
            }
        }

        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "wide_dig");
                check(player.gameMode.destroyBlock(middle), "the block did not break");
                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) {
                        check(helper.getLevel().isEmptyBlock(middle.offset(a, b, 0)), "a block is left at " + a + " " + b);
                    }
                }

                done(helper, player);
            }
        });
    }

    @GameTest(template = "empty")
    public static void mark26Punch(GameTestHelper helper) {
        strike(helper, "mark_26", "pulse_punch", 925, 3, 3, 15, 0.1F);
    }

    /** Mobs notice the chameleon from 40% of the distance. */
    @GameTest(template = "empty")
    public static void mark27Chameleon(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_27", 960);
        run(helper, player, age -> {
            if (age == 5) {
                double before = player.getVisibilityPercent(null);
                TestSuits.use(player, "chameleon");
                TestSuits.near(0.4 * before, player.getVisibilityPercent(null), "visibility");
                done(helper, player);
            }
        });
    }
}

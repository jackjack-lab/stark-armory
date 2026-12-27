package com.starksolution.gametest;

import com.starksolution.config.CommonConfig;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitPiece;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.SectionPos;
import com.starksolution.suit.SuitIntegrity;
import com.starksolution.suit.NaniteReserve;
import com.starksolution.protocol.RemotePilot;
import com.starksolution.flight.FlightModifiers;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.entity.MechEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.starksolution.registry.ModEffects;
import net.minecraft.world.entity.item.FallingBlockEntity;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.AbilityManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.ability.ModAbilities;
import com.starksolution.recall.AssemblyDelivery;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.SpawnPoints;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitPowers;
import java.util.function.IntConsumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The numbers of docs/ABILITIES.md, measured on a target without armor. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class AbilityTests {
    /** Ticks the player and calls back with the age of the test. */
    static void run(GameTestHelper helper, ServerPlayer player, IntConsumer step) {
        int[] age = {0};
        helper.onEachTick(() -> {
            if (!player.isRemoved() && (player.getY() > 300.0 || player.getY() < 0.0 || TestSuits.areaTicking(helper, player.position()))) {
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

    /** One breath with the head in the water: the air goes up by four or down by one. */
    private static void breathe(ServerPlayer player, boolean dry, String what) {
        player.setAirSupply(100);
        player.baseTick();
        check(player.getAirSupply() == (dry ? 104 : 99), what + ": air " + player.getAirSupply());
    }

    @GameTest(template = "empty")
    public static void closedSuitsAreWatertightFromMark6(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos feet = new BlockPos(2, 1, 2);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        helper.setBlock(feet, Blocks.WATER);
        helper.setBlock(feet.above(), Blocks.WATER);
        java.util.Set<String> open = java.util.Set.of(
            "mark_1", "mark_2", "mark_3", "mark_4", "mark_5", "war_machine_mk1", "iron_monger"
        );
        breathe(player, false, "no suit");
        for (SuitDefinition suit : com.starksolution.suit.ModSuits.all()) {
            boolean dry = !open.contains(suit.id());
            TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
            breathe(player, dry, suit.id() + " closed");
            com.starksolution.item.SuitArmorItem.setFaceplateOpen(player.getItemBySlot(EquipmentSlot.HEAD), true);
            breathe(player, false, suit.id() + " open");
            com.starksolution.item.SuitArmorItem.setFaceplateOpen(player.getItemBySlot(EquipmentSlot.HEAD), false);
            breathe(player, dry, suit.id() + " closed again");
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.FEET}) {
                ItemStack piece = player.getItemBySlot(slot);
                player.setItemSlot(slot, ItemStack.EMPTY);
                breathe(player, false, suit.id() + " without " + slot.getName());
                player.setItemSlot(slot, piece);
            }
        }

        helper.setBlock(feet, Blocks.AIR);
        helper.setBlock(feet.above(), Blocks.AIR);
        done(helper, player);
    }

    /** Mark 1 and Mark 2 on the first row, an empty column between them, and so on in order. */
    @GameTest(template = "empty")
    public static void creativeTabKeepsSuitsInRows(GameTestHelper helper) {
        java.util.List<SuitDefinition> suits = com.starksolution.suit.ModSuits.all();
        java.util.List<ItemStack> flat = new java.util.ArrayList<>();
        suits.forEach(suit -> flat.addAll(TestSuits.items(suit)));
        flat.add(new ItemStack(Items.STICK));
        java.util.List<ItemStack> rows = com.starksolution.registry.ModCreativeTabs.suitRows(flat);
        for (int i = 0; i < suits.size(); i++) {
            int start = i / 2 * 9 + i % 2 * 5;
            for (int k = 0; k < 4; k++) {
                check(
                    rows.get(start + k).getItem() instanceof com.starksolution.item.SuitArmorItem armor && armor.definition() == suits.get(i),
                    suits.get(i).id() + " is not at slot " + (start + k)
                );
            }

            check(i % 2 == 1 || rows.get(start + 4).isEmpty(), "no gap after " + suits.get(i).id());
        }

        check(suits.get(0).id().equals("mark_1") && suits.get(1).id().equals("mark_2"), "wrong order");
        check(rows.size() % 9 == 1 && rows.get(rows.size() - 1).is(Items.STICK), "the rest does not start a new row");
        helper.succeed();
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
        TestSuits.keepLoaded(helper, player.position());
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
        // Low enough for the thrusters not to ice.
        player.setPos(TestSuits.remote(helper, 122));
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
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

    static Husk husk(ServerPlayer player, double ahead) {
        Husk husk = EntityType.HUSK.create(player.level());
        husk.setNoGravity(true);
        husk.setSilent(true);
        husk.setPos(player.getX(), player.getY(), player.getZ() + ahead);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0);
        husk.setHealth(500.0F);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        player.level().addFreshEntity(husk);
        return husk;
    }

    /** A blade replaces the bare fist and does what it says; the energy one ignores 30% of the armor. */
    static void blade(GameTestHelper helper, String suit, String ability, double height, double armor, float damage, float ignored) {
        ServerPlayer player = TestSuits.duelist(helper, suit, height);
        LivingEntity target = TestSuits.target(player, 2.5, 0.0);
        target.getAttribute(Attributes.ARMOR).setBaseValue(armor);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, ability);
                target.hurt(player.damageSources().playerAttack(player), 1.0F);
                float expected = CombatRules.getDamageAfterAbsorb(damage, (float)armor * (1.0F - ignored), 0.0F);
                check(Math.abs(TestSuits.lost(target) - expected) < 0.1F, suit + " blade: expected " + expected + ", got " + TestSuits.lost(target));
                done(helper, player, target);
            }
        });
    }

    @GameTest(template = "empty")
    public static void mark30Blade(GameTestHelper helper) {
        blade(helper, "mark_30", "hidden_blades", 995, 0.0, 9.0F, 0.0F);
    }

    @GameTest(template = "empty")
    public static void mark33Blades(GameTestHelper helper) {
        blade(helper, "mark_33", "energy_blades", 1030, 16.0, 12.0F, 0.3F);
    }

    /** It stays up as long as it holds. */
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void mark33Shield(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_33", 1065);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "energy_shield");
            } else if (age == 70) {
                check(on(player, "energy_shield"), "the shield fell too early");
            } else if (age == 120) {
                check(on(player, "energy_shield"), "the shield fell by itself");
                TestSuits.use(player, "energy_shield");
                check(!on(player, "energy_shield"), "the shield is still up");
                done(helper, player);
            }
        });
    }

    /** Three dashes in a row, a fourth only after the recharge. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mark31ThreeDashes(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_31", 1100);
        int[] dashes = new int[1];
        run(helper, player, age -> {
            if (age >= 5 && age % 10 == 5) {
                player.setDeltaMovement(Vec3.ZERO);
                TestSuits.use(player, "dash");
            } else if (age % 10 == 7 && player.getDeltaMovement().length() > 1.0) {
                dashes[0]++;
            }

            if (age == 78) {
                check(dashes[0] == 3, "dashes in 4 seconds: " + dashes[0]);
            } else if (age == 100) {
                check(dashes[0] == 4, "dashes after one recharge: " + dashes[0]);
                done(helper, player);
            }
        });
    }

    /** The wave throws a mob outwards and swallows the first fifteen points of damage. */
    @GameTest(template = "empty")
    public static void mark32Wave(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_32", 1135);
        LivingEntity target = TestSuits.target(player, 3.0, 0.0);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "repulse_wave");
                check(target.getDeltaMovement().z > 0.5, "not pushed: " + target.getDeltaMovement());
                net.minecraftforge.event.entity.living.LivingHurtEvent hurt = new net.minecraftforge.event.entity.living.LivingHurtEvent(
                    player, player.damageSources().generic(), 20.0F
                );
                SuitPowers.onHurt(hurt);
                TestSuits.near(5.0, hurt.getAmount(), "damage past the cushion");
                done(helper, player, target);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void mark34Left(GameTestHelper helper) {
        charged(helper, "mark_34", "southpaw_punch", 1170, 3, 32, 22, 0.1F);
    }

    /** Held for two seconds in front of the suit, free again afterwards. */
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void mark34Grip(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_34", 1205);
        LivingEntity target = husk(player, 2.5);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "hold_grip");
            } else if (age == 40) {
                check(target.hasEffect(ModEffects.STUNNED.get()) && target.distanceTo(player) < 2.0F, "not held: " + target.distanceTo(player));
            } else if (age == 60) {
                check(!target.hasEffect(ModEffects.STUNNED.get()), "still held");
                done(helper, player, target);
            }
        });
    }

    /** The claws bring a creature closer, or the suit to a wall. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mark35Claws(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_35", 1240);
        player.setPos(TestSuits.remote(helper, 7));
        LivingEntity target = TestSuits.target(player, 10.0, 0.0);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "grapple_claws");
                check(target.getDeltaMovement().z < -1.0, "not pulled: " + target.getDeltaMovement());
                target.discard();
                helper.getLevel().setBlockAndUpdate(BlockPos.containing(player.getEyePosition()).south(9), Blocks.STONE.defaultBlockState());
            } else if (age == 70) {
                check(player.getDeltaMovement().z < 0.1, "moving already");
            } else if (age == 107) {
                TestSuits.use(player, "grapple_claws");
                check(player.getDeltaMovement().z > 1.0, "the wall does not pull: " + player.getDeltaMovement());
                helper.getLevel().removeBlock(BlockPos.containing(player.getEyePosition()).south(9), false);
                done(helper, player);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mark36Stun(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_36", 1275);
        LivingEntity target = husk(player, 6.0);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "sonic_cannon");
            } else if (age == 60) {
                check(target.hasEffect(ModEffects.STUNNED.get()), "not stunned");
            } else if (age == 75) {
                check(!target.hasEffect(ModEffects.STUNNED.get()) && target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "after the stun it should only be slow");
                done(helper, player, target);
            }
        });
    }

    @GameTest(template = "empty")
    public static void mark37Torpedoes(GameTestHelper helper) {
        strike(helper, "mark_37", "torpedoes", 1310, 14, 80, 24, 0.1F);
    }

    /** Nothing hurts the wearer for three seconds, and the pieces are back on afterwards. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mark41Split(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_41", 1345);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "evade_split");
            } else if (age == 50) {
                net.minecraftforge.event.entity.living.LivingAttackEvent hit = new net.minecraftforge.event.entity.living.LivingAttackEvent(
                    player, player.damageSources().generic(), 10.0F
                );
                SuitPowers.onAttack(hit);
                check(hit.isCanceled(), "hurt while split");
            } else if (age == 130) {
                int launched = player.getItemBySlot(EquipmentSlot.CHEST).getOrCreateTagElement("Assembly").getInt("Launched");
                check(launched == 0, "arms not back: " + launched);
                done(helper, player);
            }
        });
    }

    /** A pilot sitting in a mech that hangs in the air on a small platform. */
    static MechEntity mech(GameTestHelper helper, ServerPlayer pilot, String suit) {
        BlockPos under = pilot.blockPosition().below();
        for (BlockPos pos : BlockPos.betweenClosed(under.offset(-3, 0, -3), under.offset(3, 0, 8))) {
            helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }

        MechEntity mech = MechEntity.create(helper.getLevel(), TestSuits.suit(suit), TestSuits.items(TestSuits.suit(suit)), pilot.position(), 0.0F, null, pilot.getUUID());
        helper.getLevel().addFreshEntity(mech);
        mech.enter(pilot);
        check(mech.pilot() == pilot, "nobody at the controls");
        return mech;
    }

    static void clear(GameTestHelper helper, BlockPos feet) {
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-8, -3, -8), feet.offset(8, 8, 24))) {
            helper.getLevel().removeBlock(pos, false);
        }
    }

    static ServerPlayer pilot(GameTestHelper helper, int place) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(TestSuits.remote(helper, place));
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        player.setXRot(0.0F);
        return player;
    }

    private static java.util.List<SuitDefinition> mechs() {
        java.util.List<SuitDefinition> mechs = com.starksolution.suit.ModSuits.all().stream().filter(SuitDefinition::mech).toList();
        check(mechs.size() == 4, mechs.size() + " mechs");
        return mechs;
    }

    /** Whatever the pilot does, their own machine takes no harm from it; everybody else still hurts it. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void pilotsNeverHurtTheirMech(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 21);
        BlockPos feet = player.blockPosition();
        ServerPlayer other = TestSuits.rider(helper);
        for (SuitDefinition suit : mechs()) {
            MechEntity mech = mech(helper, player, suit.id());
            float full = mech.getHealth();
            player.attack(mech);
            check(mech.getHealth() == full, suit.id() + " hit by its own pilot: " + mech.getHealth() + " of " + full);
            mech.hurt(player.damageSources().explosion(player, player), 20.0F);
            check(mech.getHealth() == full, suit.id() + " hurt by an explosion of its own pilot");
            mech.invulnerableTime = 0;
            mech.hurt(player.damageSources().playerAttack(other), 20.0F);
            check(mech.getHealth() < full, suit.id() + " cannot be hurt by anybody");
            player.stopRiding();
            mech.discard();
            player.setPos(Vec3.atBottomCenterOf(feet));
        }

        clear(helper, feet);
        other.discard();
        player.discard();
        helper.succeed();
    }

    private static int stones(GameTestHelper helper, BlockPos feet) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-8, -4, -8), feet.offset(8, 7, 14))) {
            count += helper.getLevel().getBlockState(pos).is(Blocks.STONE) ? 1 : 0;
        }

        return count;
    }

    /** Every special attack of every mech opens the ground or the wall in front; chests and obsidian stay, and so does everything with the setting off. */
    @GameTest(template = "empty", batch = "terrain", timeoutTicks = 3000)
    public static void mechAttacksBreakTheGround(GameTestHelper helper) {
        String[][] attacks = {
            // The slams far enough from each other for the pause of the pilot.
            {"mark_38", "ground_slam"}, {"mark_44", "rapid_punches"}, {"mark_44", "ground_slam"}, {"mark_48", "arm_rocket"},
            {"iron_monger", "ground_slam"}, {"mark_48", "repulsor_nova"}, {"mark_48", "micro_missiles"}
        };
        ServerPlayer player = pilot(helper, 25);
        BlockPos feet = player.blockPosition();
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos chest = feet.offset(1, -1, 0);
        BlockPos hard = feet.offset(-1, -1, 0);
        MechEntity[] mech = new MechEntity[1];
        int[] before = new int[1];
        int each = 66;
        run(helper, player, age -> {
            int turn = (age - 1) / each;
            int step = (age - 1) % each;
            boolean on = turn < attacks.length;
            if (age < 1 || turn > attacks.length) {
                return;
            }

            // The last turn is the first attack again, with the setting off.
            String[] attack = attacks[on ? turn : 0];
            if (step == 0) {
                if (!on) {
                    com.starksolution.config.CommonConfig.MECHS_BREAK_TERRAIN.set(false);
                }

                player.setPos(Vec3.atBottomCenterOf(feet));
                mech[0] = mech(helper, player, attack[0]);
                for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-6, -4, -6), feet.offset(6, -1, 6))) {
                    level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                }

                for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-6, 0, 5), feet.offset(6, 6, 7))) {
                    level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                }

                level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
                level.setBlockAndUpdate(hard, Blocks.OBSIDIAN.defaultBlockState());
                before[0] = stones(helper, feet);
            } else if (step == 5) {
                mech[0].setOnGround(true);
                TestSuits.use(player, attack[1]);
            } else if (step == each - 1) {
                int gone = before[0] - stones(helper, feet);
                com.starksolution.StarkSolution.LOGGER.info("RUBBLE {} {} {}: {} blocks", on ? "on" : "off", attack[0], attack[1], gone);
                boolean kept = level.getBlockState(chest).is(Blocks.CHEST) && level.getBlockState(hard).is(Blocks.OBSIDIAN);
                player.stopRiding();
                mech[0].discard();
                if (!on) {
                    com.starksolution.config.CommonConfig.MECHS_BREAK_TERRAIN.set(true);
                }

                check(on ? gone >= 5 && gone <= 90 : gone == 0, attack[0] + " " + attack[1] + " broke " + gone + " blocks");
                check(kept, attack[0] + " " + attack[1] + " broke the chest or the obsidian");
                if (!on) {
                    level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(feet).inflate(20.0)).forEach(net.minecraft.world.entity.Entity::discard);
                    clear(helper, feet);
                    done(helper, player);
                }
            }
        });
    }

    /** Hunger and poison are in the pilot, not in the plating; blows are for the plating. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void hungerStaysInThePilot(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 24);
        BlockPos feet = player.blockPosition();
        MechEntity mech = mech(helper, player, "mark_44");
        run(helper, player, age -> {
            // Whoever has just joined cannot be hurt for three seconds.
            if (age == 80) {
                float machine = mech.getHealth();
                float health = player.getHealth();
                player.hurt(player.damageSources().starve(), 1.0F);
                check(player.getHealth() < health, "the pilot does not starve: " + player.getHealth());
                check(mech.getHealth() == machine, "the hunger of the pilot wore out the machine");
                health = player.getHealth();
                player.invulnerableTime = 0;
                player.hurt(player.damageSources().cactus(), 8.0F);
                check(player.getHealth() == health && mech.getHealth() < machine, "the blow went to the pilot");
                clear(helper, feet);
                mech.discard();
                done(helper, player);
            }
        });
    }

    /** Big hands: a mech digs at least like an iron tool, although its pilot does not touch the ground. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mechsDigWithTheirHands(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 22);
        BlockPos feet = player.blockPosition();
        for (SuitDefinition suit : mechs()) {
            MechEntity mech = mech(helper, player, suit.id());
            net.minecraft.world.level.block.state.BlockState stone = Blocks.STONE.defaultBlockState();
            float speed = player.getDigSpeed(stone, null);
            check(speed >= 6.0F, suit.id() + " digs at " + speed);
            check(player.hasCorrectToolForDrops(stone) && !player.hasCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), suit.id() + ": wrong drops");
            player.stopRiding();
            check(!player.hasCorrectToolForDrops(stone), "bare hands should not be enough outside the mech");
            mech.discard();
            player.setPos(Vec3.atBottomCenterOf(feet));
        }

        clear(helper, feet);
        player.discard();
        helper.succeed();
    }

    /** The left button hits with the arm of the machine, not with the hand of whoever sits inside. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mechsHitWithTheirArms(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 23);
        BlockPos feet = player.blockPosition();
        MechEntity mech = mech(helper, player, "mark_38");
        LivingEntity target = TestSuits.target(player, 3.0, 0.0);
        run(helper, player, age -> {
            if (age == 10) {
                player.attack(target);
                check(TestSuits.lost(target) >= 14.0F, "only " + TestSuits.lost(target) + " of damage");
                clear(helper, feet);
                mech.discard();
                done(helper, player, target);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mark38Slam(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 5);
        BlockPos feet = player.blockPosition();
        MechEntity mech = mech(helper, player, "mark_38");
        LivingEntity target = TestSuits.target(player, 4.0, 0.0);
        run(helper, player, age -> {
            if (age == 10) {
                // Nobody drives here: the client would tell that it stands.
                mech.setOnGround(true);
                TestSuits.use(player, "ground_slam");
                TestSuits.near(18.0, TestSuits.lost(target), "slam");
                clear(helper, feet);
                mech.discard();
                done(helper, player, target);
            }
        });
    }

    /** Tears a block out of a wall and throws it at somebody. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mark38ThrowsBlocks(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 6);
        BlockPos feet = player.blockPosition();
        MechEntity mech = mech(helper, player, "mark_38");
        BlockPos stone = BlockPos.containing(player.getEyePosition()).south(4);
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        LivingEntity[] target = new LivingEntity[1];
        run(helper, player, age -> {
            if (age == 10) {
                TestSuits.use(player, "mech_grab");
                check(mech.held() instanceof FallingBlockEntity && helper.getLevel().isEmptyBlock(stone), "no block in the hands");
            } else if (age == 40) {
                check(mech.held() instanceof FallingBlockEntity, "the block slipped away");
                target[0] = TestSuits.target(player, 7.0, 0.0);
                TestSuits.use(player, "mech_grab");
            } else if (age == 70) {
                check(TestSuits.lost(target[0]) > 10.0F, "the block did not hit: " + TestSuits.lost(target[0]));
                clear(helper, feet);
                mech.discard();
                done(helper, player, target[0]);
            }
        });
    }

    /** The first fall into the void is caught, the next one within five minutes is not. */
    @GameTest(template = "empty")
    public static void mark39VoidRescue(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_39", 1450);
        run(helper, player, age -> {
            if (age == 5) {
                player.setPos(player.getX(), -90.0, player.getZ());
            } else if (age == 6) {
                // Fake players ignore teleports: the parachute tells.
                check(player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "not rescued");
                player.removeAllEffects();
            } else if (age == 9) {
                check(!player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "rescued twice in a row");
                done(helper, player);
            }
        });
    }

    /** What is left of a hit once the suits have had their say. */
    static float hurt(LivingEntity victim, DamageSource source, float amount) {
        LivingHurtEvent event = new LivingHurtEvent(victim, source, amount);
        MinecraftForge.EVENT_BUS.post(event);
        return event.isCanceled() ? 0.0F : event.getAmount();
    }

    static int launched(ServerPlayer player) {
        int launched = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            for (SuitPiece piece : SuitPiece.BODY) {
                launched += piece.covers(slot) && SuitAssembly.isLaunched(player.getItemBySlot(slot), piece) ? 1 : 0;
            }
        }

        return launched;
    }

    /** Two pieces in a row, 8 each, and everything back on the body. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mark42ThrowsPieces(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_42", 1480);
        LivingEntity target = TestSuits.target(player, 7.0, 0.0);
        check(SuitIntegrity.max(player.getItemBySlot(EquipmentSlot.CHEST)) == 800, "integrity");
        run(helper, player, age -> {
            if (age == 5 || age == 60) {
                TestSuits.use(player, "piece_throw");
                check(launched(player) > 0, "nothing left the body");
            } else if (age == 40) {
                TestSuits.near(8.0, TestSuits.lost(target), "first piece");
            } else if (age == 130) {
                TestSuits.near(16.0, TestSuits.lost(target), "second piece");
                check(launched(player) == 0, "pieces not back: " + launched(player));
                done(helper, player, target);
            }
        });
    }

    @GameTest(template = "empty")
    public static void mark47TwinPulse(GameTestHelper helper) {
        strike(helper, "mark_47", "twin_pulse", 1500, 8.0, 25, 20.0F, 0.01F);
    }

    @GameTest(template = "empty")
    public static void mark49DroneCannon(GameTestHelper helper) {
        strike(helper, "mark_49", "drone_cannon", 1520, 10.0, 50, 24.0F, 0.01F);
    }

    /** Eight missiles of six; the mech has to be driven to fire them. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mark48MissilesAndArm(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 8);
        BlockPos feet = player.blockPosition();
        MechEntity mech = mech(helper, player, "mark_48");
        LivingEntity target = TestSuits.target(player, 9.0, 0.0);
        run(helper, player, age -> {
            if (age == 10) {
                TestSuits.use(player, "arm_rocket");
                check(mech.armGone(0) && !mech.armGone(1), "the arm is still there");
            } else if (age == 90) {
                TestSuits.near(25.0, TestSuits.lost(target), "arm");
                check(!mech.armGone(0), "the arm is not back");
                TestSuits.use(player, "micro_missiles", target.getId());
            } else if (age == 200) {
                TestSuits.near(73.0, TestSuits.lost(target), "arm and missiles");
                clear(helper, feet);
                mech.discard();
                done(helper, player, target);
            }
        });
    }

    /** 200 points of health; an arm breaks on the side that is hit, cannot be used, and is replaced. Then up in the air. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mark44ArmsAndFlight(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 9);
        BlockPos feet = player.blockPosition();
        MechEntity mech = mech(helper, player, "mark_44");
        LivingEntity[] foe = new LivingEntity[1];
        run(helper, player, age -> {
            if (age == 10) {
                TestSuits.near(200.0, mech.getMaxHealth(), "health");
                foe[0] = TestSuits.target(player, 0.0, -3.0);
            } else if (age >= 20 && age < 90 && !mech.armGone(0)) {
                mech.invulnerableTime = 0;
                mech.hurt(player.damageSources().mobAttack(foe[0]), 12.0F);
            } else if (age == 90) {
                check(mech.armGone(0) && !mech.armGone(1), "right arm: " + mech.armGone(0) + ", left arm: " + mech.armGone(1) + ", health " + mech.getHealth());
                check(mech.freeArm(true) == 1, "the other arm should do");
                TestSuits.use(player, "spare_arm");
            } else if (age == 130) {
                check(!mech.armGone(0), "no new arm");
                TestSuits.use(player, "mech_flight");
            } else if (age == 150) {
                check(mech.flying() && mech.isNoGravity(), "not flying");
                TestSuits.use(player, "mech_flight");
            } else if (age == 155) {
                check(!mech.flying() && !mech.isNoGravity(), "still flying");
                clear(helper, feet);
                mech.discard();
                done(helper, player, foe[0]);
            }
        });
    }

    /** The bars stand for five seconds. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mark44Cage(GameTestHelper helper) {
        ServerPlayer player = pilot(helper, 10);
        BlockPos feet = player.blockPosition();
        MechEntity mech = mech(helper, player, "mark_44");
        LivingEntity target = husk(player, 6.0);
        run(helper, player, age -> {
            if (age == 10) {
                TestSuits.use(player, "containment_cage", target.getId());
            } else if (age == 105) {
                check(bars(helper, target) > 8, "no cage: " + bars(helper, target));
            } else if (age == 125) {
                check(bars(helper, target) == 0, "the cage is still there");
                clear(helper, feet);
                mech.discard();
                done(helper, player, target);
            }
        });
    }

    static long bars(GameTestHelper helper, LivingEntity target) {
        return BlockPos.betweenClosedStream(target.getBoundingBox().inflate(3.0))
            .filter(pos -> helper.getLevel().getBlockState(pos).getBlock() instanceof com.starksolution.block.ContainmentBarsBlock)
            .count();
    }

    @GameTest(template = "empty")
    public static void mark45MarkedTakeMore(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_45", 1540);
        LivingEntity near = husk(player, 30.0);
        LivingEntity far = husk(player, 45.0);
        run(helper, player, age -> {
            if (age == 5) {
                DamageSource source = player.damageSources().indirectMagic(player, player);
                float plain = hurt(near, source, 10.0F);
                TestSuits.use(player, "threat_scan");
                check(Math.abs(hurt(near, source, 10.0F) / plain - 1.15F) < 0.001F, "marked: " + hurt(near, source, 10.0F) + " instead of " + plain);
                TestSuits.near(plain, hurt(far, source, 10.0F), "too far to be marked");
                done(helper, player, near, far);
            }
        });
    }

    /** Nothing is parried before the fifth hit, then about 40% for eight seconds. */
    @GameTest(template = "empty", timeoutTicks = 260)
    public static void mark46Parries(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_46", 1560);
        LivingEntity foe = husk(player, 2.0);
        DamageSource source = player.damageSources().mobAttack(foe);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "combat_analysis");
                for (int i = 0; i < 4; i++) {
                    check(hurt(player, source, 10.0F) > 0.0F, "parried hit " + i);
                }

                hurt(player, source, 10.0F);
                int parried = 0;
                for (int i = 0; i < 1000; i++) {
                    for (ItemStack piece : player.getArmorSlots()) {
                        SuitIntegrity.set(piece, SuitIntegrity.max(piece));
                    }

                    parried += hurt(player, source, 10.0F) == 0.0F ? 1 : 0;
                }

                check(parried > 330 && parried < 470, "parried " + parried + " of 1000");
            } else if (age == 175) {
                check(hurt(player, source, 10.0F) > 0.0F, "still reading the enemy");
                done(helper, player, foe);
            }
        });
    }

    /** Far beyond the loaded world: its place loads, and the chunks around the suit are the ones the pilot gets. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mark47PilotedFromFar(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(TestSuits.remote(helper, 11));
        SuitDefinition suit = TestSuits.suit("mark_47");
        ArmorySavedData armory = ArmorySavedData.get(player.server);
        java.util.UUID id = java.util.UUID.randomUUID();
        ArmoryRecord record = armory.create(id, player.getUUID(), suit);
        net.minecraft.core.NonNullList<ItemStack> items = TestSuits.items(suit);
        net.minecraft.world.phys.Vec3 there = player.position().add(2000.0, 0.0, 0.0);
        SuitShellEntity shell = SuitShellEntity.forSuit(helper.getLevel(), suit, items, there, 0.0F, id, player.getUUID());
        shell.setNoGravity(true);
        helper.getLevel().getChunk(BlockPos.containing(there));
        helper.getLevel().addFreshEntity(shell);
        record.setShell(shell.getUUID(), helper.getLevel().dimension(), shell.blockPosition(), items);
        SectionPos home = SectionPos.of(player);
        boolean[] linked = new boolean[1];
        run(helper, player, age -> {
            if (age == 5) {
                RemotePilot.start(player, id);
            }

            if (age >= 5 && !linked[0]) {
                RemotePilot.check(player);
                if (RemotePilot.isPiloting(player)) {
                    linked[0] = true;
                    check(player.getLastSectionPos().chunk().equals(new net.minecraft.world.level.ChunkPos(shell.blockPosition())), "the world around the suit is not sent");
                    RemotePilot.stop(player, false);
                    check(player.getLastSectionPos().chunk().equals(home.chunk()), "the world around the body is not back");
                    shell.discard();
                    done(helper, player);
                }

                check(age < 230, "never linked");
            }
        });
    }

    /** Blocks that an explosion turned into items come back only by using those items: welding never makes new ones. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void weldingMakesNoNewBlocks(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos corner = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos.betweenClosed(corner, corner.offset(2, 2, 2)).forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState()));
        player.setPos(Vec3.atCenterOf(corner.offset(1, 4, 1)));
        int[] dropped = {0};
        int[] broken = {0};
        run(helper, player, age -> {
            if (age == 2) {
                Vec3 middle = Vec3.atCenterOf(corner.offset(1, 1, 1));
                helper.getLevel().explode(null, middle.x, middle.y, middle.z, 2.5F, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            } else if (age == 4) {
                broken[0] = 27 - (int)BlockPos.betweenClosedStream(corner, corner.offset(2, 2, 2)).filter(pos -> helper.getLevel().getBlockState(pos).is(Blocks.OAK_PLANKS)).count();
                dropped[0] = planksAround(helper, corner);
                check(broken[0] > 0, "the explosion broke nothing");
            } else if (age == 6) {
                int rebuilt = com.starksolution.ability.ExplosionMemory.rebuild(player, 8.0, 512);
                int left = planksAround(helper, corner) + player.getInventory().countItem(Items.OAK_PLANKS);
                check(rebuilt + left == dropped[0], "broken " + broken[0] + ", dropped " + dropped[0] + ", rebuilt " + rebuilt + ", items left " + left);
                done(helper, player);
            }
        });
    }

    private static int planksAround(GameTestHelper helper, BlockPos corner) {
        return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(corner).inflate(12.0))
            .stream().filter(item -> item.getItem().is(Items.OAK_PLANKS)).mapToInt(item -> item.getItem().getCount()).sum();
    }

    @GameTest(template = "empty")
    public static void mark49Heals(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_49", 1580);
        player.setHealth(5.0F);
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "regen_field");
            } else if (age == 90) {
                float healed = player.getHealth() - 5.0F;
                check(Math.abs(healed - 4.0F) < 0.01F, "healed " + healed + " in four seconds");
                done(helper, player);
            }
        });
    }

    /** 100 nanites: shapes borrow them, blows and repairs use them up, peace brings them back. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mark50Nanites(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_50", 1600);
        LivingEntity target = TestSuits.target(player, 2.5, 0.0);
        SuitDefinition suit = TestSuits.suit("mark_50");
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        float[] speed = new float[1];
        run(helper, player, age -> {
            if (age == 5) {
                TestSuits.near(100, NaniteReserve.free(suit, chest), "full");
                speed[0] = FlightModifiers.speed(player);
                TestSuits.use(player, "nano_blades");
                TestSuits.near(90, NaniteReserve.free(suit, chest), "blades");
                TestSuits.use(player, "nano_shield");
                TestSuits.near(75, NaniteReserve.free(suit, chest), "shield");
                TestSuits.use(player, "nano_thruster");
                TestSuits.near(50, NaniteReserve.free(suit, chest), "thruster");
                TestSuits.near(CommonConfig.MEGA_THRUSTER_SPEED.get(), FlightModifiers.speed(player) / speed[0], "speed");
                TestSuits.use(player, "nano_hammer");
                TestSuits.near(35, NaniteReserve.free(suit, chest), "hammer");
            } else if (age == 25) {
                TestSuits.near(18.0, TestSuits.lost(target), "hammer");
                TestSuits.use(player, "nano_blades");
                TestSuits.use(player, "nano_shield");
                TestSuits.use(player, "nano_thruster");
                check(NaniteReserve.free(suit, chest) >= 85, "not given back: " + NaniteReserve.free(suit, chest));
                NaniteReserve.use(suit, chest, NaniteReserve.free(suit, chest) - 5);
                TestSuits.use(player, "nano_blades");
                check(!on(player, "nano_blades"), "blades out of nothing");
            } else if (age == 240) {
                check(NaniteReserve.free(suit, chest) > 10, "nothing grew back: " + NaniteReserve.free(suit, chest));
                SuitIntegrity.set(chest, SuitIntegrity.max(chest) - 100);
            } else if (age == 300) {
                check(SuitIntegrity.get(chest) > SuitIntegrity.max(chest) - 100, "not repaired");
                done(helper, player, target);
            }
        });
    }
}

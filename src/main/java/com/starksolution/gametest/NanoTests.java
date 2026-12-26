package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;
import static com.starksolution.gametest.TestSuits.near;

import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.impl.NanoConductorAbility;
import com.starksolution.ability.impl.NanoShieldAbility;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.registry.ModEffects;
import com.starksolution.suit.NaniteReserve;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class NanoTests {
    private static boolean on(ServerPlayer player, String ability) {
        return AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.get(com.starksolution.StarkSolution.id(ability)));
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void shieldTakesFortyThenBreaks(GameTestHelper helper) {
        // Forge's fake players cannot be hurt.
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(0.5, 1700.0, 0.5)));
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        TestSuits.wear(player, TestSuits.suit("mark_85"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
        LivingEntity enemy = TestSuits.target(player, 3.0, 0.0);
        SuitDefinition suit = TestSuits.suit("mark_85");
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        NanoShieldAbility shield = (NanoShieldAbility)ModAbilities.NANO_SHIELD.get();
        AbilityTests.run(helper, player, age -> {
            DamageSource blow = helper.getLevel().damageSources().mobAttack(enemy);
            long now = helper.getLevel().getGameTime();
            // A player who just joined cannot be hurt for three seconds.
            if (age == 70) {
                TestSuits.use(player, "nano_shield");
                float before = player.getHealth();
                player.hurt(blow, 15.0F);
                near(before, player.getHealth(), "health behind the field");
                near(25.0, shield.left(suit, chest, now), "left");
                check(shield.cracks(suit, chest, now) == 1, "no cracks after 15 damage");
            } else if (age == 85) {
                player.hurt(blow, 20.0F);
                check(on(player, "nano_shield") && shield.cracks(suit, chest, now) == 3, "about to give way, but " + shield.cracks(suit, chest, now));
                player.hurt(blow, 30.0F);
                check(!on(player, "nano_shield"), "still up after 65 damage");
                TestSuits.use(player, "nano_shield");
                check(!on(player, "nano_shield"), "up again without a recharge");
            } else if (age == 330) {
                TestSuits.use(player, "nano_shield");
                check(on(player, "nano_shield"), "not back after twelve seconds");
                near(40.0, shield.left(suit, chest, now), "recharged");
                AbilityTests.done(helper, player, enemy);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void lightningIsFood(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_50", 1800);
        AbilityTests.run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "nano_conductor");
                SuitEnergy.setRatio(player, 0.3F);
                int before = SuitEnergy.get(player);
                float health = player.getHealth();
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
                bolt.moveTo(player.position());
                check(ForgeEventFactory.onEntityStruckByLightning(player, bolt), "the bolt was not stopped");
                ForgeEventFactory.onEntityStruckByLightning(player, bolt);
                near(health, player.getHealth(), "health");
                check(SuitEnergy.get(player) > before, "no charge");
                check(player.hasEffect(ModEffects.SUPERCHARGED.get()) && player.getEffect(ModEffects.SUPERCHARGED.get()).getDuration() <= 200, "no bonus");
                LivingEntity enemy = TestSuits.target(player, 3.0, 0.0);
                float full = enemy.getHealth();
                enemy.hurt(helper.getLevel().damageSources().indirectMagic(player, player), 20.0F);
                near(30.0, full - enemy.getHealth(), "half again as much");
                enemy.discard();
                player.removeEffect(ModEffects.SUPERCHARGED.get());
                NanoConductorAbility.attract(player);
                check(player.hasEffect(ModEffects.SUPERCHARGED.get()), "a drawn bolt gives nothing");
                near(health, player.getHealth(), "health after a drawn bolt");
                AbilityTests.done(helper, player);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void panelsSplitOrFocus(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "bleeding_edge", 1900);
        LivingEntity ahead = TestSuits.target(player, 8.0, 0.0);
        LivingEntity aside = TestSuits.target(player, 8.0, 5.0);
        float[] before = new float[1];
        AbilityTests.run(helper, player, age -> {
            if (age == 5) {
                TestSuits.use(player, "nano_panels", ahead.getId(), aside.getId());
            } else if (age == 30) {
                near(18.0, TestSuits.lost(ahead), "three beams ahead");
                near(18.0, TestSuits.lost(aside), "three beams aside");
                before[0] = TestSuits.lost(ahead);
            } else if (age == 215) {
                TestSuits.use(player, "nano_panels");
            } else if (age == 240) {
                near(30.0, TestSuits.lost(ahead) - before[0], "one beam");
                near(18.0, TestSuits.lost(aside), "aside of the beam");
                AbilityTests.done(helper, player, ahead, aside);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void clampRamsAndDrones(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_85", 2000);
        LivingEntity enemy = TestSuits.target(player, 2.2, 0.0);
        SuitDefinition suit = TestSuits.suit("mark_85");
        double[] thrown = new double[1];
        float[] cut = new float[1];
        AbilityTests.run(helper, player, age -> {
            thrown[0] = age > 112 ? Math.max(thrown[0], enemy.getDeltaMovement().length()) : 0.0;
            if (age == 5) {
                TestSuits.use(player, "nano_clamp");
                check(enemy.hasEffect(ModEffects.STUNNED.get()), "not held");
                near(130, NaniteReserve.free(suit, player.getItemBySlot(EquipmentSlot.CHEST)), "nanites after the clamp");
            } else if (age == 80) {
                check(enemy.hasEffect(ModEffects.STUNNED.get()) && enemy.distanceTo(player) < 4.0F, "let go too early");
            } else if (age == 90) {
                check(!enemy.hasEffect(ModEffects.STUNNED.get()), "held for more than four seconds");
                TestSuits.use(player, "nano_drones");
                check(on(player, "nano_drones"), "no drones");
            } else if (age == 111) {
                cut[0] = TestSuits.lost(enemy);
                check(cut[0] == 8.0F || cut[0] == 12.0F, "a cut every half second, but lost " + cut[0]);
                TestSuits.use(player, "nano_drones");
                TestSuits.use(player, "nano_rams");
            } else if (age == 135) {
                near(14.0, TestSuits.lost(enemy) - cut[0], "rams");
                check(thrown[0] > 0.5, "not thrown: " + thrown[0]);
                AbilityTests.done(helper, player, enemy);
            }
        });
    }
}

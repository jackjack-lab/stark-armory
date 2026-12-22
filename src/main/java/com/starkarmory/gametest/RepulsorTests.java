package com.starkarmory.gametest;

import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilityManager;
import com.starkarmory.ability.ModAbilities;
import com.starkarmory.ability.impl.RepulsorAbility;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.entity.RepulsorBlastEntity;
import com.starkarmory.recall.SuitPiece;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class RepulsorTests {
    private static ServerPlayer shooter(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        TestSuits.wear(player, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        return player;
    }

    private static void key(ServerPlayer player, boolean down) {
        ResourceLocation id = ModAbilities.REPULSOR.get().id();
        AbilityManager.onInput(player, id, down, AbilityContext.NO_TARGETS);
    }

    private static int energy(ServerPlayer player) {
        return SuitEnergy.get(player.getItemBySlot(EquipmentSlot.CHEST));
    }

    private static int shots(ServerPlayer player) {
        return player.level().getEntitiesOfClass(RepulsorBlastEntity.class, player.getBoundingBox().inflate(4.0)).size();
    }

    /** Letting go without a click: no shot, no energy spent, and a later click does nothing. */
    @GameTest(template = "empty")
    public static void releasingCancels(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        int before = energy(player);
        key(player, true);
        helper.runAfterDelay(15, () -> {
            key(player, false);
            check(shots(player) == 0, "fired on release");
            check(energy(player) == before, "energy spent on release");
            check(!AbilityManager.fireAimed(player), "fired without aiming");
            player.discard();
            helper.succeed();
        });
    }

    /** Full charge after 24 ticks costs the full price; the next shot starts again from the minimum. */
    @GameTest(template = "empty")
    public static void clickFiresAndChargeRestarts(GameTestHelper helper) {
        ServerPlayer player = shooter(helper);
        RepulsorAbility repulsor = (RepulsorAbility)ModAbilities.REPULSOR.get();
        int before = energy(player);
        key(player, true);
        helper.runAfterDelay(30, () -> {
            check(AbilityManager.fireAimed(player), "click did not fire");
            check(shots(player) == 1, "expected one blast");
            int first = before - energy(player);
            check(first == repulsor.energyCost(1.0F), "full shot cost " + first);
            check(!AbilityManager.fireAimed(player), "no pause between shots");
            helper.runAfterDelay(6, () -> {
                int middle = energy(player);
                check(AbilityManager.fireAimed(player), "the arm did not stay in aim");
                int second = middle - energy(player);
                check(second < first && second == repulsor.energyCost(6.0F / 24.0F), "second shot cost " + second);
                player.discard();
                helper.succeed();
            });
        });
    }
}

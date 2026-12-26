package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.block.ArcReactorBlock;
import com.starksolution.block.ReactorTier;
import com.starksolution.block.RepeaterBlock;
import com.starksolution.block.entity.ArcReactorBlockEntity;
import com.starksolution.block.entity.PrototypeBenchBlockEntity;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.WirelessGrid;
import com.starksolution.entity.HelperDroneEntity;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.GadgetTrials;
import com.starksolution.item.GadgetItem;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModEntities;
import com.starksolution.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Energy through the air, the prototype bench and what it builds. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class GadgetTests {
    private GadgetTests() {
    }

    private static void master(ServerPlayer player) {
        java.util.Arrays.fill(StarkPlayerData.get(player).orElseThrow().trials(), CommonConfig.GADGET_TRIALS.get());
    }

    private static int bench(ServerLevel level, BlockPos pos) {
        return ((PrototypeBenchBlockEntity)level.getBlockEntity(pos)).energy().getEnergyStored();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void energyReachesThroughTheAir(GameTestHelper helper) {
        check(Math.round(WirelessGrid.radius(1)) == 8 && Math.round(WirelessGrid.radius(125)) == 48, "radius " + WirelessGrid.radius(1) + " to " + WirelessGrid.radius(125));
        ServerLevel level = helper.getLevel();
        BlockPos base = BlockPos.containing(TestSuits.remote(helper, 11)).atY(150);
        BlockPos near = base.offset(6, 0, 0);
        BlockPos far = base.offset(20, 0, 0);
        BlockPos mast = base.offset(8, 0, 0);
        helper.startSequence()
            .thenWaitUntil(() -> check(TestSuits.areaTicking(helper, Vec3.atCenterOf(base)), "chunks not ready"))
            .thenExecute(() -> {
                level.setBlockAndUpdate(base, ModBlocks.ARC_REACTOR.get().defaultBlockState().setValue(ArcReactorBlock.TIER, ReactorTier.NANITE));
                level.setBlockAndUpdate(near, ModBlocks.PROTOTYPE_BENCH.get().defaultBlockState());
                level.setBlockAndUpdate(far, ModBlocks.PROTOTYPE_BENCH.get().defaultBlockState());
                ((ArcReactorBlockEntity)level.getBlockEntity(base)).group().energy().set(1000000);
            })
            .thenExecuteAfter(25, () -> {
                check(bench(level, near) > 0, "the near bench got nothing");
                check(bench(level, far) == 0, "energy went too far");
                level.setBlockAndUpdate(mast, ModBlocks.ENERGY_REPEATER.get().defaultBlockState());
            })
            .thenExecuteAfter(35, () -> {
                check(level.getBlockState(mast).getValue(RepeaterBlock.LIT), "the repeater is dark");
                check(bench(level, far) > 0, "the repeater does not carry the energy on");
                for (BlockPos pos : new BlockPos[]{base, near, far, mast}) {
                    level.removeBlock(pos, false);
                }
            })
            .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void prototypesSettleAfterThreeTrials(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gadget.PORTABLE_BATTERY.item()));
        int failures = 0;
        for (Gadget gadget : Gadget.values()) {
            int good = 0;
            check(!GadgetTrials.definitive(player, gadget), gadget + " is born definitive");
            for (int i = 0; i < 200 && good < 3; i++) {
                if (GadgetTrials.attempt(player, gadget)) {
                    good++;
                } else {
                    failures++;
                }
            }

            check(good == 3 && GadgetTrials.definitive(player, gadget), gadget + " never settles");
            for (int i = 0; i < 30; i++) {
                check(GadgetTrials.attempt(player, gadget), gadget + " still fails once definitive");
            }
        }

        check(failures > 0, "no prototype ever failed");
        check(player.getHealth() == player.getMaxHealth(), "a mishap hurt somebody");
        StarkPlayerData again = new StarkPlayerData();
        again.load(StarkPlayerData.get(player).orElseThrow().save());
        check(again.trials()[Gadget.HELPER_DRONE.ordinal()] == 3, "trials are not saved");

        BlockPos bench = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlockAndUpdate(bench, ModBlocks.PROTOTYPE_BENCH.get().defaultBlockState());
        player.setPos(Vec3.atCenterOf(bench));
        player.getInventory().clearContent();
        check(!GadgetTrials.build(player, bench, Gadget.PULSE_GRENADE), "built out of nothing");
        player.getInventory().add(new ItemStack(ModItems.PALLADIUM_INGOT.get(), 3));
        player.getInventory().add(new ItemStack(Items.REDSTONE, 6));
        player.getInventory().add(new ItemStack(Items.IRON_INGOT, 5));
        check(!GadgetTrials.build(player, bench, Gadget.PULSE_GRENADE), "built without energy");
        ((PrototypeBenchBlockEntity)helper.getLevel().getBlockEntity(bench)).energy().set(Gadget.BUILD_ENERGY);
        check(GadgetTrials.build(player, bench, Gadget.PULSE_GRENADE), "the bench refuses");
        check(player.getInventory().countItem(Gadget.PULSE_GRENADE.item()) == 4, "grenades: " + player.getInventory().countItem(Gadget.PULSE_GRENADE.item()));
        check(player.getInventory().countItem(Items.REDSTONE) == 2 && player.getInventory().countItem(Items.IRON_INGOT) == 3, "wrong materials taken");
        check(bench(helper.getLevel(), bench) == 0, "the bench keeps its energy");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void droneFetchesAndGoesDarkUnderAPulse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = TestSuits.remote(helper, 13).add(0.0, 40.0, 0.0);
        ServerPlayer player = TestSuits.player(helper);
        master(player);
        HelperDroneEntity[] drone = new HelperDroneEntity[1];
        helper.startSequence()
            .thenWaitUntil(() -> check(TestSuits.areaTicking(helper, at), "chunks not ready"))
            .thenExecute(() -> {
                player.setPos(at);
                drone[0] = HelperDroneEntity.launch(player, 20000, false);
                ItemEntity item = new ItemEntity(level, at.x + 5.0, at.y + 0.5, at.z, new ItemStack(Items.DIAMOND, 7));
                item.setNoGravity(true);
                item.setDeltaMovement(Vec3.ZERO);
                level.addFreshEntity(item);
            })
            .thenWaitUntil(() -> check(player.getInventory().countItem(Items.DIAMOND) == 7, "the drone brought " + player.getInventory().countItem(Items.DIAMOND)))
            .thenExecuteAfter(12, () -> {
                check(drone[0].lamp() != null && level.getBlockState(drone[0].lamp()).is(ModBlocks.DRONE_LIGHT.get()), "the drone gives no light");
                com.starksolution.entity.PulseGrenadeEntity grenade = new com.starksolution.entity.PulseGrenadeEntity(level, player);
                grenade.setPos(at.add(1.0, 0.0, 0.0));
                level.addFreshEntity(grenade);
                level.setBlockAndUpdate(BlockPos.containing(at.add(1.0, -3.0, 0.0)), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            })
            .thenWaitUntil(() -> check(drone[0].state() == HelperDroneEntity.DISRUPTED, "the pulse did nothing"))
            .thenExecuteAfter(14, () -> {
                check(level.getBlockStates(new net.minecraft.world.phys.AABB(BlockPos.containing(at)).inflate(6.0)).noneMatch(s -> s.is(ModBlocks.DRONE_LIGHT.get())), "a light stayed behind");
                drone[0].fold(player);
                ItemStack back = player.getInventory().items.stream().filter(s -> s.is(Gadget.HELPER_DRONE.item())).findFirst().orElse(ItemStack.EMPTY);
                check(!back.isEmpty() && GadgetItem.energy(back) < 20000 && GadgetItem.energy(back) > 10000, "the drone came back as " + back + " with " + GadgetItem.energy(back));
                check(level.getEntities(ModEntities.HELPER_DRONE.get(), d -> d.isAlive() && d == drone[0]).isEmpty(), "two of it");
                level.removeBlock(BlockPos.containing(at.add(1.0, -3.0, 0.0)), false);
                player.discard();
            })
            .thenSucceed();
    }
}

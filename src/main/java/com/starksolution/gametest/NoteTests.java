package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityManager;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.impl.RepulsorAbility;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.ArmorySync;
import com.starksolution.armory.LostPieces;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.AcheronDoorBlock;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.flight.FlightState;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModSounds;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The list of faults and wishes written down while playing. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class NoteTests {
    private static void unibeam(ServerPlayer player, boolean down) {
        AbilityManager.onInput(player, ModAbilities.UNIBEAM.get().id(), down, AbilityContext.NO_TARGETS);
    }

    private static StarkPlayerData data(ServerPlayer player) {
        return StarkPlayerData.get(player).orElseThrow();
    }

    /** Length of a sound file: the last page of an ogg says how many samples came before. */
    private static double seconds(String sound) {
        try (InputStream in = NoteTests.class.getResourceAsStream("/assets/starkarmory/sounds/" + sound + ".ogg")) {
            byte[] all = in.readAllBytes();
            ByteBuffer data = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
            int rate = 0;
            long samples = 0L;
            for (int i = 0; i + 16 < all.length; i++) {
                if (all[i] == 'O' && all[i + 1] == 'g' && all[i + 2] == 'g' && all[i + 3] == 'S') {
                    samples = Math.max(samples, data.getLong(i + 6));
                } else if (rate == 0 && all[i] == 1 && all[i + 1] == 'v' && all[i + 2] == 'o' && all[i + 3] == 'r' && all[i + 4] == 'b') {
                    rate = data.getInt(i + 12);
                }
            }

            return (double)samples / rate;
        } catch (Exception e) {
            throw new IllegalStateException(sound, e);
        }
    }

    /** The sound of the beam goes with whoever fires it and is over when the light is. */
    @GameTest(template = "empty")
    public static void theBeamSoundsAsLongAsItShines(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_3", 1.0);
        data(player).setLastFlightState(FlightState.HOVER);
        List<PlayLevelSoundEvent> heard = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtEntity> on = event -> {
            if (event.getEntity() == player) {
                heard.add(event);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, PlayLevelSoundEvent.AtEntity.class, on);
        unibeam(player, true);
        helper.runAfterDelay(30, () -> {
            unibeam(player, false);
            MinecraftForge.EVENT_BUS.unregister(on);
            PlayLevelSoundEvent beam = heard.stream().filter(event -> event.getSound().value() == ModSounds.UNIBEAM.get()).findFirst().orElse(null);
            check(beam != null, "the sound stays behind: " + heard.size() + " sounds go with the wearer");
            double length = seconds("unibeam") / beam.getNewPitch();
            check(length <= 0.75 && length > 0.5, "a light of 0.7 seconds, a sound of " + length);
            player.discard();
            helper.succeed();
        });
    }

    /** On foot or hovering: not at speed, nor falling; leaving either calls off a charge. */
    @GameTest(template = "empty")
    public static void theBeamNeedsASteadyBody(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_3", 1.0);
        for (FlightState state : new FlightState[]{FlightState.FLY, FlightState.BOOST, FlightState.BRAKE, FlightState.SLAM, FlightState.FALL}) {
            data(player).setLastFlightState(state);
            unibeam(player, true);
            check(data(player).abilities().charging() == null, "charging in " + state);
        }

        for (FlightState state : new FlightState[]{FlightState.HOVER, FlightState.LANDING, FlightState.NONE, FlightState.TOUCHDOWN}) {
            data(player).setLastFlightState(state);
            unibeam(player, true);
            check(data(player).abilities().charging() == ModAbilities.UNIBEAM.get(), "it does not charge in " + state);
            data(player).setLastFlightState(FlightState.BOOST);
            AbilityManager.tick(player, data(player));
            check(data(player).abilities().charging() == null, "the charge goes on at full speed after " + state);
        }

        player.discard();
        helper.succeed();
    }

    /** What the same full charge does to somebody a little off the line. */
    private static void beside(GameTestHelper helper, FlightState state, Consumer<Float> then) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_3", 1.0);
        data(player).setLastFlightState(state);
        Ravager target = TestSuits.target(player, 5.0, 2.5);
        unibeam(player, true);
        helper.runAfterDelay(45, () -> {
            data(player).setLastFlightState(state);
            unibeam(player, false);
            for (int i = 0; i < 16; i++) {
                AbilityManager.tick(player, data(player));
            }

            float lost = TestSuits.lost(target);
            target.discard();
            player.discard();
            then.accept(lost);
        });
    }

    /** With both feet down all the power goes into the beam: twice as thick as in the air. */
    @GameTest(template = "empty")
    public static void onTheGroundTheBeamIsThick(GameTestHelper helper) {
        beside(helper, FlightState.HOVER, thin -> beside(helper, FlightState.NONE, thick -> {
            check(thin == 0.0F, "in the air it is thick too: " + thin);
            check(thick > 0.0F, "on the ground it passes by");
            helper.succeed();
        }));
    }

    private static String hands(ServerPlayer player) {
        return (RepulsorAbility.armed(player, true) ? "left" : "") + (RepulsorAbility.armed(player, false) ? "right" : "");
    }

    /** A hand that has flown off fires nothing, nor does the arm that has. */
    @GameTest(template = "empty")
    public static void handsInTheAirDoNotFire(GameTestHelper helper) {
        ServerPlayer player = TestSuits.duelist(helper, "mark_42", 1.0);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        check(hands(player).equals("leftright"), "at rest: " + hands(player));
        SuitAssembly.setLaunched(chest, SuitPiece.RIGHT_GLOVE, true);
        check(hands(player).equals("left"), "right glove away: " + hands(player));
        SuitAssembly.setLaunched(chest, SuitPiece.LEFT_ARM, true);
        check(hands(player).isEmpty(), "both away: " + hands(player));
        check(ModAbilities.REPULSOR.get().obstacle(player) != null, "it aims with no hands");
        TestSuits.use(player, "repulsor");
        check(data(player).abilities().charging() == null, "it charges with no hands");
        SuitAssembly.setLaunched(chest, SuitPiece.RIGHT_GLOVE, false);
        TestSuits.use(player, "repulsor");
        check(data(player).abilities().charging() != null, "one hand is enough");
        player.discard();
        helper.succeed();
    }

    /** The blade takes the right hand, the shield the left one. */
    @GameTest(template = "empty")
    public static void aHandWithABladeDoesNotFire(GameTestHelper helper) {
        for (String[] each : new String[][]{{"bleeding_edge", "nano_blades"}, {"bleeding_edge", "nano_shield"}}) {
            ServerPlayer player = TestSuits.duelist(helper, each[0], 1.0);
            TestSuits.use(player, each[1]);
            check(AbilityToggles.anyOn(player.getItemBySlot(EquipmentSlot.CHEST)), each[1] + " is not on");
            String free = each[1].equals("nano_shield") ? "right" : "left";
            check(hands(player).equals(free), each[1] + ": " + hands(player));
            player.discard();
        }

        helper.succeed();
    }

    /** Nothing is left of a door that was blown open. */
    @GameTest(template = "empty")
    public static void aDoorBlownOpenIsGone(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(2, 1, 2));
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                helper.getLevel().setBlock(at.offset(x, y, 0), ModBlocks.ACHERON_DOOR.get().defaultBlockState(), 2);
            }
        }

        AcheronDoorBlock.blast(helper.getLevel(), Vec3.atCenterOf(at), 0.8);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                check(helper.getLevel().getBlockState(at.offset(x, y, 0)).isAir(), "something is left at " + x + " " + y);
            }
        }

        helper.succeed();
    }

    private static List<UUID> listed(ServerPlayer player) {
        return ArmorySync.listed(ArmorySavedData.get(player.server), player.getUUID()).stream().map(ArmoryRecord::id).toList();
    }

    /** A destroyed suit is in no list any more. */
    @GameTest(template = "empty")
    public static void destroyedSuitsLeaveTheLists(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        ArmoryRecord gone = AssistantTests.stored(helper, player, "mark_7", new BlockPos(1, 1, 1));
        ArmoryRecord kept = AssistantTests.stored(helper, player, "mark_3", new BlockPos(3, 1, 1));
        check(listed(player).size() == 2, "at first: " + listed(player).size());
        gone.setDestroyed(gone.dimension(), gone.pos(), List.of());
        check(listed(player).equals(List.of(kept.id())), "still listed: " + listed(player).size());
        AssistantTests.end(helper, player);
    }

    /** Thrown away in the creative inventory: gone from the lists, and back if the pieces turn up again. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void suitsDeletedInCreativeLeaveTheLists(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        ArmorySavedData data = ArmorySavedData.get(player.server);
        ArmoryRecord record = data.create(UUID.randomUUID(), player.getUUID(), TestSuits.suit("mark_7"));
        record.setLoose(player.level().dimension(), player.blockPosition());
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_7"));
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = items.get(SuitRack.index(slot));
            SuitIds.stamp(stack, record.id());
            player.getInventory().setItem(SuitRack.index(slot), stack);
        }

        LostPieces.scan(player);
        ItemStack helmet = player.getInventory().getItem(SuitRack.index(EquipmentSlot.HEAD)).copy();
        for (int i = 0; i < 4; i++) {
            LostPieces.deleted(player, player.getInventory().getItem(i));
            player.getInventory().setItem(i, ItemStack.EMPTY);
        }

        LostPieces.scan(player);
        check(listed(player).contains(record.id()), "gone at once: it may only be on the cursor");
        helper.runAfterDelay(110, () -> {
            LostPieces.scan(player);
            check(record.state() == ArmoryState.DESTROYED && !listed(player).contains(record.id()), "still listed: " + record.state());
            player.getInventory().setItem(0, helmet);
            LostPieces.scan(player);
            check(record.state() == ArmoryState.LOOSE && listed(player).contains(record.id()), "a piece turned up and the suit did not: " + record.state());
            player.getInventory().clearContent();
            AssistantTests.end(helper, player);
        });
    }
}

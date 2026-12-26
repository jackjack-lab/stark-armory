package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.StarkSolution;
import com.starksolution.acheron.Feat;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.Glasses;
import com.starksolution.progress.GlassesLesson;
import com.starksolution.progress.Milestone;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModItems;
import com.starksolution.suit.ModSuits;
import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The advancements, one after the other, and what the assistant teaches. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class ProgressTests {
    private static final String FOLDER = "armory/";

    private ProgressTests() {
    }

    private static List<Advancement> ours(MinecraftServer server) {
        return server.getAdvancements().getAllAdvancements().stream()
            .filter(a -> a.getId().getNamespace().equals("starkarmory") && a.getId().getPath().startsWith(FOLDER)).toList();
    }

    private static boolean done(ServerPlayer player, String id) {
        Advancement advancement = player.server.getAdvancements().getAdvancement(StarkSolution.id(FOLDER + id));
        check(advancement != null, "there is no advancement " + id);
        return player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private static void second(ServerPlayer player) {
        for (int i = 0; i < 20; i++) {
            player.tickCount++;
            TestSuits.tick(player);
        }
    }

    private static ServerPlayer owner(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        return player;
    }

    /** One tree with one root, and along it the order in which the mod is played. */
    @GameTest(template = "empty")
    public static void theAdvancementsFollowOneAnother(GameTestHelper helper) {
        List<Advancement> all = ours(helper.getLevel().getServer());
        check(all.stream().filter(a -> a.getParent() == null).count() == 1, "roots among " + all.size());
        check(all.stream().allMatch(a -> a.getDisplay() != null), "one is not shown");
        List<String> way = new ArrayList<>();
        Advancement last = helper.getLevel().getServer().getAdvancements().getAdvancement(StarkSolution.id(FOLDER + "every_suit"));
        for (Advancement a = last; a != null; a = a.getParent()) {
            way.add(0, a.getId().getPath().substring(FOLDER.length()));
        }

        int at = -1;
        for (String step : List.of("root", "titanium", "reactor", "first_suit", "flight", "glasses", "hall", "call", "carousel", "new_element", "nanotech", "house_party", "every_suit")) {
            check(way.indexOf(step) > at, step + " is out of place in " + way);
            at = way.indexOf(step);
        }

        helper.succeed();
    }

    /** The first scan and the first mech that waits in orbit. */
    @GameTest(template = "empty")
    public static void scanAndOrbitAreRewarded(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        check(!done(player, "scan") && !done(player, "orbit"), "rewarded for nothing");
        TestSuits.wear(player, TestSuits.suit("mark_3"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
        com.starksolution.assistant.AssistantChat.order(player, "scan the area");
        check(done(player, "scan"), "no reward for the scan");
        var record = com.starksolution.armory.ArmorySavedData.get(player.server).create(java.util.UUID.randomUUID(), player.getUUID(), TestSuits.suit("mark_44"));
        record.setOrbit(TestSuits.items(TestSuits.suit("mark_44")));
        second(player);
        check(done(player, "orbit"), "no reward for the mech in orbit");
        com.starksolution.armory.ArmorySavedData.get(player.server).forget(record.id());
        player.discard();
        helper.succeed();
    }

    /** Neither one that can never be had, nor one nobody notices. */
    @GameTest(template = "empty")
    public static void everyMilestoneHasItsAdvancement(GameTestHelper helper) {
        Set<String> used = new HashSet<>();
        for (Advancement advancement : ours(helper.getLevel().getServer())) {
            advancement.getCriteria().values().stream()
                .filter(c -> c.getTrigger().getCriterion().equals(StarkSolution.id("milestone")))
                .forEach(c -> check(used.add(c.getTrigger().serializeToJson(net.minecraft.advancements.critereon.SerializationContext.INSTANCE).get("milestone").getAsString()), "twice"));
        }

        check(used.equals(new HashSet<>(Arrays.stream(Milestone.values()).map(Milestone::id).toList())), "used: " + used);
        helper.succeed();
    }

    /** Worlds from before the advancements have them too: what is true now counts, however it came about. */
    @GameTest(template = "empty")
    public static void whatIsTrueCounts(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        second(player);
        check(!done(player, "first_suit") && !done(player, "glasses") && !done(player, "hall") && !done(player, "outpost"), "given for nothing");
        TestSuits.wear(player, ModSuits.byId("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        AssistantTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        Feat.record(player, Feat.OUTPOST);
        second(player);
        check(done(player, "first_suit") && done(player, "hall") && done(player, "outpost"), "not noticed");
        check(!done(player, "glasses") && !done(player, "house_party") && !done(player, "every_suit") && !done(player, "mech"), "too many");
        AssistantTests.end(helper, player);
    }

    @GameTest(template = "empty")
    public static void aCalledSuitCounts(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        ArmoryRecord record = AssistantTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        AssistantOrders.give(player, Order.CALL, List.of(record.id()), null);
        check(!done(player, "call"), "counts although nothing came");
        player.getInventory().add(new ItemStack(ModItems.ARMORY_TABLET.get()));
        AssistantOrders.give(player, Order.CALL, List.of(record.id()), null);
        check(done(player, "call"), "does not count");
        AssistantTests.end(helper, player);
    }

    /** Lit for the first time, and whenever one asks; not every time. */
    @GameTest(template = "empty")
    public static void theAssistantExplainsTheGlasses(GameTestHelper helper) {
        ChatTests.Listener player = ChatTests.listener(helper, "Glasses1");
        ItemStack glasses = Gadget.SCAN_GLASSES.result();
        check(Glasses.wear(player, glasses), "cannot wear them");
        Glasses.toggle(player);
        for (int i = 0; i < GlassesLesson.LINES * 100; i++) {
            GlassesLesson.tick(player);
        }

        for (int line = 1; line <= GlassesLesson.LINES; line++) {
            check(player.count("assistant.starkarmory.glasses." + line + "'") == 1, "line " + line + ": " + player.count("assistant.starkarmory.glasses." + line + "'"));
        }

        Glasses.toggle(player);
        Glasses.toggle(player);
        for (int i = 0; i < GlassesLesson.LINES * 100; i++) {
            GlassesLesson.tick(player);
        }

        check(player.count("assistant.starkarmory.glasses.1'") == 1, "says it again");
        CompoundTag saved = new CompoundTag();
        com.starksolution.data.StarkPlayerData.get(player).ifPresent(data -> saved.merge(data.save()));
        check(saved.getBoolean("GlassesTaught"), "forgets that it said it");
        check(ChatTests.write(player, "jarvis spiegami gli occhiali"), "does not answer");
        GlassesLesson.tick(player);
        check(player.count("assistant.starkarmory.glasses.1'") == 1, "does not explain when asked");
        player.discard();
        helper.succeed();
    }

    /** Whoever leaves halfway through has had it all the same. */
    @GameTest(template = "empty")
    public static void theGlassesAreExplainedOnlyOnce(GameTestHelper helper) {
        ChatTests.Listener player = ChatTests.listener(helper, "Glasses2");
        check(Glasses.wear(player, Gadget.SCAN_GLASSES.result()), "cannot wear them");
        Glasses.toggle(player);
        check(player.count("assistant.starkarmory.glasses.1'") == 1, "does not explain them at all");
        GlassesLesson.onLogout(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
        Glasses.toggle(player);
        Glasses.toggle(player);
        check(player.count("assistant.starkarmory.glasses.1'") == 1, "starts all over again");
        player.discard();
        helper.succeed();
    }

    /** Ironheart is gone: who had it finds a Mark 2 in its place, with its research. */
    @GameTest(template = "empty")
    public static void theSuitThatIsGoneBecomesAnother(GameTestHelper helper) {
        check(ModSuits.all().stream().noneMatch(suit -> suit.id().equals("ironheart")), "still there");
        ArmoryRecord old = new ArmoryRecord(java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), "ironheart");
        ArmoryRecord read = ArmoryRecord.load(old.save());
        check(read != null && read.suitId().equals("mark_2") && read.suit() == ModSuits.byId("mark_2"), "read as " + (read == null ? null : read.suitId()));
        check(ModSuits.byId("ironheart") == ModSuits.byId("mark_2"), "a suit standing around is lost");
        check(com.starksolution.registry.RetiredItems.now("ironheart_helmet") == ModItems.piece(ModSuits.byId("mark_2"), net.minecraft.world.item.ArmorItem.Type.HELMET), "the helmet is lost");
        check(com.starksolution.registry.RetiredItems.now("mark_3_helmet") == null, "touches another");
        helper.succeed();
    }
}

package com.starkarmory.gametest;

import com.starkarmory.client.voice.Voices;
import static com.starkarmory.gametest.ChatTests.listener;
import static com.starkarmory.gametest.ChatTests.write;
import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.block.entity.RepairStationBlockEntity;
import com.starkarmory.block.entity.StarkWorkbenchBlockEntity;
import com.starkarmory.recall.SuitPiece;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModItems;
import com.starkarmory.research.Fabrication;
import com.starkarmory.research.MaterialCost;
import com.starkarmory.research.Materials;
import com.starkarmory.research.Research;
import com.starkarmory.research.ResearchProject;
import com.starkarmory.research.ResearchProjects;
import com.starkarmory.suit.SuitIntegrity;
import com.starkarmory.vesper.AreaScan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The workbench that takes its materials by itself, the station that says what it wants, nicknames and new orders. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class NoteBenchTests {
    private static int all(StarkWorkbenchBlockEntity bench, ServerPlayer player, MaterialCost cost) {
        List<ItemStack> stacks = new ArrayList<>(player.getInventory().items);
        for (int i = 0; i < StarkWorkbenchBlockEntity.INPUTS; i++) {
            stacks.add(bench.items().getStackInSlot(i));
        }

        return Materials.available(stacks, cost);
    }

    /** One click brings the materials from the bag to the bench, the next one builds; without all of them nothing moves and nothing is made. */
    @GameTest(template = "empty")
    public static void theBenchTakesItsMaterials(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlock(pos, ModBlocks.STARK_WORKBENCH.get().defaultBlockState(), 3);
        StarkWorkbenchBlockEntity bench = (StarkWorkbenchBlockEntity)helper.getLevel().getBlockEntity(pos);
        ServerPlayer player = TestSuits.rider(helper);
        player.setGameMode(GameType.SURVIVAL);
        ResearchProject project = ResearchProjects.all().stream().filter(p -> !p.fabrications().isEmpty() && p.fabrications().get(0).cost().get().size() > 1).findFirst().orElseThrow();
        Research.unlock(player.server, player.getUUID(), project);
        Fabrication made = project.fabrications().get(0);
        List<MaterialCost> costs = made.cost().get();
        for (MaterialCost cost : costs) {
            ItemStack stack = cost.display(0L);
            stack.setCount(cost.count() - (cost == costs.get(0) ? 1 : 0));
            player.getInventory().add(stack);
        }

        bench.items().setStackInSlot(4, new ItemStack(Items.DIRT, 3));
        bench.handleButton(player, project, StarkWorkbenchBlockEntity.ACTION_FABRICATE);
        bench.handleButton(player, project, StarkWorkbenchBlockEntity.ACTION_FABRICATE);
        check(bench.items().getStackInSlot(StarkWorkbenchBlockEntity.OUTPUT).isEmpty(), "made without all the materials");
        check(all(bench, player, costs.get(1)) == costs.get(1).count(), "took some although one is missing");
        ItemStack last = costs.get(0).display(0L);
        last.setCount(1);
        player.getInventory().add(last);
        bench.handleButton(player, project, StarkWorkbenchBlockEntity.ACTION_FABRICATE);
        List<ItemStack> inside = new ArrayList<>();
        for (int i = 0; i < StarkWorkbenchBlockEntity.INPUTS; i++) {
            inside.add(bench.items().getStackInSlot(i));
        }

        check(Materials.has(inside, costs), "the materials are not on the bench");
        check(bench.items().getStackInSlot(StarkWorkbenchBlockEntity.OUTPUT).isEmpty(), "made before showing the materials");
        bench.handleButton(player, project, StarkWorkbenchBlockEntity.ACTION_FABRICATE);
        check(ItemStack.isSameItem(bench.items().getStackInSlot(StarkWorkbenchBlockEntity.OUTPUT), made.create()), "not made with all the materials");
        check(all(bench, player, costs.get(0)) == 0 && all(bench, player, costs.get(1)) == 0, "materials left over");
        int dirt = player.getInventory().countItem(Items.DIRT) + bench.items().getStackInSlot(4).getCount();
        check(dirt == 3, "what was on the bench is gone: " + dirt);
        player.discard();
        helper.succeed();
    }

    /** What the screen says is enough, is enough. */
    @GameTest(template = "empty", timeoutTicks = 800)
    public static void theStationSaysWhatItNeeds(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlock(pos, ModBlocks.REPAIR_STATION.get().defaultBlockState(), 3);
        RepairStationBlockEntity station = (RepairStationBlockEntity)helper.getLevel().getBlockEntity(pos);
        ItemStack piece = TestSuits.items(TestSuits.suit("mark_3")).get(1);
        check(RepairStationBlockEntity.needed(piece, new ItemStack(Items.IRON_INGOT)) == 0, "a whole piece needs something");
        SuitIntegrity.set(piece, SuitIntegrity.max(piece) / 5);
        int iron = RepairStationBlockEntity.needed(piece, new ItemStack(Items.IRON_INGOT));
        int nanites = RepairStationBlockEntity.needed(piece, new ItemStack(ModItems.NANITES.get()));
        check(iron == 10 && nanites == 2, "iron " + iron + ", nanites " + nanites);
        station.items().setStackInSlot(0, piece);
        station.items().setStackInSlot(1, new ItemStack(Items.IRON_INGOT, iron));
        helper.onEachTick(() -> station.receiveWireless(4000));
        helper.succeedWhen(() -> {
            ItemStack now = station.items().getStackInSlot(0);
            check(SuitIntegrity.stored(now) == SuitIntegrity.max(now), "at " + SuitIntegrity.stored(now) + " of " + SuitIntegrity.max(now) + ", iron left " + station.items().getStackInSlot(1).getCount());
        });
    }

    /** By the name the player gave it, and by its own with a slip of the finger. */
    @GameTest(template = "empty")
    public static void suitsAnswerToNicknames(GameTestHelper helper) {
        ChatTests.Listener player = listener(helper, "nick");
        ArmoryRecord first = VesperTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        ArmoryRecord second = VesperTests.stored(helper, player, "mark_42", new BlockPos(4, 1, 0));
        com.starkarmory.data.StarkPlayerData.get(player).ifPresent(data -> data.setImplant(true));
        write(player, "Jarvis, soprannomina la mark 7 Zio Pino");
        check(player.heard("nicknamed"), "no answer to the nickname");
        write(player, "jarvis chiama zio pino");
        check(first.state() != ArmoryState.HALL && second.state() == ArmoryState.HALL, "not called by its nickname: " + first.state());
        write(player, "jarvis chiama mosaicco");
        check(second.state() != ArmoryState.HALL, "a slip of the finger is too much");
        write(player, "jarvis soprannomi");
        check(player.heard("Zio Pino"), "no list of nicknames");
        VesperTests.end(helper, player);
    }

    /** The right language first, then the right sex; lists and signs are not read aloud. */
    @GameTest(template = "empty")
    public static void theVoiceFitsTheLanguage(GameTestHelper helper) {
        List<Voices.Voice> voices = List.of(new Voices.Voice("Zira", "409", true), new Voices.Voice("Elsa", "410", true), new Voices.Voice("Cosimo", "410", false), new Voices.Voice("Hazel", "809;9", true));
        check(Voices.pick(voices, "10", false) == 2 && Voices.pick(voices, "10", true) == 1, "the wrong Italian voice");
        check(Voices.pick(voices, "09", false) == 0, "a voice of another language");
        check(Voices.pick(List.of(), "10", true) == -1, "a voice out of nothing");
        check(Voices.spoken("Ecco \u00a7cqui <b>:\nuna\ndue").equals("Ecco qui b :"), Voices.spoken("Ecco \u00a7cqui <b>:\nuna\ndue"));
        helper.succeed();
    }

    /** Living things around, enemies apart from the rest; only for whoever has something to scan with. */
    @GameTest(template = "empty")
    public static void theAssistantScansTheArea(GameTestHelper helper) {
        ChatTests.Listener player = listener(helper, "scan");
        player.setPos(helper.absoluteVec(new Vec3(2.5, 900.0, 2.5)));
        List<Mob> mobs = new ArrayList<>();
        for (EntityType<? extends Mob> type : List.of(EntityType.ZOMBIE, EntityType.COW, EntityType.SKELETON)) {
            Mob mob = type.create(helper.getLevel());
            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setPos(player.position().add(mobs.size() == 2 ? 200.0 : 6.0 + mobs.size(), 0.0, 0.0));
            helper.getLevel().addFreshEntity(mob);
            mobs.add(mob);
        }

        write(player, "jarvis scan the area");
        check(player.heard("scan.no_suit") && AreaScan.last(player).isEmpty(), "scans without a suit");
        TestSuits.wear(player, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        write(player, "jarvis scan the area");
        List<Integer> found = AreaScan.last(player).stream().map(Entity::getId).toList();
        check(found.contains(mobs.get(0).getId()) && found.contains(mobs.get(1).getId()), "not everybody around: " + found);
        check(!found.contains(mobs.get(2).getId()) && !found.contains(player.getId()), "too much: " + found);
        check(player.heard("scan.found"), "no answer");
        write(player, "jarvis scansiona la zona");
        check(player.heard("scan.wait"), "twice at once");
        write(player, "jarvis diagnosi");
        check(player.heard("chat.diagnosis"), "no report on the suit");
        write(player, "jarvis che ore sono?");
        check(player.heard("chat.clock"), "does not know the time");
        mobs.forEach(Entity::discard);
        player.discard();
        helper.succeed();
    }
}

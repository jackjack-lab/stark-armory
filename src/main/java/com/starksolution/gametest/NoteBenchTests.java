package com.starksolution.gametest;

import com.starksolution.client.voice.Voices;
import static com.starksolution.gametest.ChatTests.listener;
import static com.starksolution.gametest.ChatTests.write;
import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmoryState;
import com.starksolution.block.entity.RepairStationBlockEntity;
import com.starksolution.block.entity.StarkWorkbenchBlockEntity;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import com.starksolution.research.Fabrication;
import com.starksolution.research.MaterialCost;
import com.starksolution.research.Materials;
import com.starksolution.research.Research;
import com.starksolution.research.ResearchProject;
import com.starksolution.research.ResearchProjects;
import com.starksolution.suit.SuitIntegrity;
import com.starksolution.assistant.AreaScan;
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
        station.items().setStackInSlot(RepairStationBlockEntity.MATERIAL, new ItemStack(Items.IRON_INGOT, iron));
        helper.onEachTick(() -> station.receiveWireless(4000));
        helper.succeedWhen(() -> {
            ItemStack now = station.items().getStackInSlot(0);
            check(SuitIntegrity.stored(now) == SuitIntegrity.max(now), "at " + SuitIntegrity.stored(now) + " of " + SuitIntegrity.max(now) + ", iron left " + station.items().getStackInSlot(RepairStationBlockEntity.MATERIAL).getCount());
        });
    }

    /** The whole suit goes in at once and mends together: in the time of one piece, not four. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theStationMendsFourAtOnce(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlock(pos, ModBlocks.REPAIR_STATION.get().defaultBlockState(), 3);
        RepairStationBlockEntity station = (RepairStationBlockEntity)helper.getLevel().getBlockEntity(pos);
        List<ItemStack> pieces = TestSuits.items(TestSuits.suit("mark_3"));
        int iron = 0;
        for (int i = 0; i < 4; i++) {
            ItemStack piece = pieces.get(i).copy();
            SuitIntegrity.set(piece, SuitIntegrity.max(piece) / 5);
            iron += RepairStationBlockEntity.needed(piece, new ItemStack(Items.IRON_INGOT));
            check(i < station.items().getSlots() && station.items().insertItem(i, piece, false).isEmpty(), "no place for piece " + i);
        }

        station.items().setStackInSlot(RepairStationBlockEntity.MATERIAL, new ItemStack(Items.IRON_INGOT, iron));
        helper.onEachTick(() -> station.receiveWireless(4000));
        // A piece alone takes 240 ticks from a fifth: one after the other it would be 960.
        helper.succeedWhen(() -> {
            for (int i = 0; i < 4; i++) {
                ItemStack now = station.items().getStackInSlot(i);
                check(SuitIntegrity.stored(now) == SuitIntegrity.max(now), "piece " + i + " at " + SuitIntegrity.stored(now) + " of " + SuitIntegrity.max(now));
            }
        });
    }

    /** A station saved with one piece and its material keeps both. */
    @GameTest(template = "empty")
    public static void anOldStationKeepsWhatItHeld(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlock(pos, ModBlocks.REPAIR_STATION.get().defaultBlockState(), 3);
        RepairStationBlockEntity station = (RepairStationBlockEntity)helper.getLevel().getBlockEntity(pos);
        ItemStack piece = TestSuits.items(TestSuits.suit("mark_3")).get(0).copy();
        net.minecraftforge.items.ItemStackHandler old = new net.minecraftforge.items.ItemStackHandler(2);
        old.setStackInSlot(0, piece);
        old.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 7));
        net.minecraft.nbt.CompoundTag tag = station.saveWithoutMetadata();
        tag.put("Items", old.serializeNBT());
        station.load(tag);
        check(station.items().getSlots() == 5, "slots " + station.items().getSlots());
        check(ItemStack.isSameItem(station.items().getStackInSlot(0), piece), "the piece is gone: " + station.items().getStackInSlot(0));
        ItemStack material = station.items().getStackInSlot(RepairStationBlockEntity.MATERIAL);
        check(material.is(Items.IRON_INGOT) && material.getCount() == 7, "the material is gone: " + material);
        helper.succeed();
    }

    /** A hit wears the suit less than it used to: at most 20 points of plating for each point of damage it stops. */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void aHitWearsTheSuitLess(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setGameMode(GameType.SURVIVAL);
        TestSuits.wear(player, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        // A player who just joined cannot be hurt for three seconds.
        helper.runAfterDelay(70L, () -> {
            int before = plating(player);
            // Generic damage goes through any armor: a cactus does not.
            player.hurt(player.damageSources().cactus(), 10.0F);
            int lost = before - plating(player);
            float most = 10.0F * com.starksolution.config.CommonConfig.SUIT_ABSORPTION.get().floatValue() * 20.0F + 4.0F;
            check(lost > 0 && lost <= most, "lost " + lost + ", at most " + most);
            helper.succeed();
        });
    }

    private static int plating(ServerPlayer player) {
        int total = 0;
        for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            total += SuitIntegrity.stored(player.getItemBySlot(slot));
        }

        return total;
    }

    /** By the name the player gave it, and by its own with a slip of the finger. */
    @GameTest(template = "empty")
    public static void suitsAnswerToNicknames(GameTestHelper helper) {
        ChatTests.Listener player = listener(helper, "nick");
        ArmoryRecord first = AssistantTests.stored(helper, player, "mark_7", new BlockPos(0, 1, 0));
        ArmoryRecord second = AssistantTests.stored(helper, player, "mark_42", new BlockPos(4, 1, 0));
        com.starksolution.data.StarkPlayerData.get(player).ifPresent(data -> data.setImplant(true));
        write(player, "Jarvis, soprannomina la mark 7 Zio Pino");
        check(player.heard("nicknamed"), "no answer to the nickname");
        write(player, "jarvis chiama zio pino");
        check(first.state() != ArmoryState.HALL && second.state() == ArmoryState.HALL, "not called by its nickname: " + first.state());
        write(player, "jarvis chiama mosaicco");
        check(second.state() != ArmoryState.HALL, "a slip of the finger is too much");
        write(player, "jarvis soprannomi");
        check(player.heard("Zio Pino"), "no list of nicknames");
        AssistantTests.end(helper, player);
    }

    /** Also where one voice has to do for both. */
    @GameTest(template = "empty")
    public static void maleAndFemaleSoundDifferent(GameTestHelper helper) {
        Voices.Voice zira = new Voices.Voice("Zira", "409", true);
        Voices.Voice elsa = new Voices.Voice("Elsa", "410", true);
        Voices.Voice cosimo = new Voices.Voice("Cosimo", "410", false);
        // Heights of the voices themselves, measured: 190, 250 and 158.
        for (double[] pair : new double[][]{{190.0 * Voices.manner(zira, false).height(), 190.0 * Voices.manner(zira, true).height()}, {158.0 * Voices.manner(cosimo, false).height(), 250.0 * Voices.manner(elsa, true).height()}, {158.0 * Voices.manner(cosimo, false).height(), 158.0 * Voices.manner(cosimo, true).height()}}) {
            check(pair[1] / pair[0] > 1.4, "too much alike: " + pair[0] + " and " + pair[1]);
            check(pair[0] > 90.0 && pair[0] < 150.0, "no male voice: " + pair[0]);
            check(pair[1] > 170.0 && pair[1] < 240.0, "no female voice: " + pair[1]);
        }

        // A throat of another size, not only another note: the same voice comes out longer or shorter.
        float[] tone = new float[22050];
        for (int i = 0; i < tone.length; i++) {
            tone[i] = 0.5F * (float)Math.sin(2.0 * Math.PI * 200.0 * i / 22050.0);
        }

        for (boolean female : new boolean[]{false, true}) {
            float[] said = com.starksolution.client.voice.VoiceShape.shape(tone, 22050, 0.8, female);
            int turns = 0;
            float loudest = 0.0F;
            for (int i = 2; i < said.length; i += 2) {
                loudest = Math.max(loudest, Math.abs(said[i]));
                if (i >= 10000 && i < 10000 + 2 * 11025 && said[i] >= 0.0F && said[i - 2] < 0.0F) {
                    turns++;
                }
            }

            check(Math.abs(turns - 80) <= 2, "200 became " + turns * 2);
            check(loudest > 0.5F && loudest <= 1.0F, "loudness " + loudest);
        }

        check(com.starksolution.client.voice.VoiceShape.shape(new float[0], 22050, 1.0, true).length == 0, "sound out of silence");
        helper.succeed();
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

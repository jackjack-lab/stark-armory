package com.starksolution.gametest;

import com.starksolution.item.ItemNotes;
import static com.starksolution.gametest.TestSuits.check;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.starksolution.StarkSolution;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityManager;
import com.starksolution.ability.ModAbilities;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.RecallActionPacket;
import com.starksolution.recall.SuitPiece;
import com.starksolution.block.AcheronDoorBlock;
import com.starksolution.registry.ModBlocks;
import com.starksolution.research.ResearchProjects;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Everything there is, one after the other: used, worn, placed, broken, saved, and explained to whoever has never seen it. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class EverythingTests {
    private static final String[] LANGUAGES = {"en_us", "it_it"};
    /** Blocks that are part of a machine or only remain in old worlds: nobody ever holds them. */
    private static final Set<String> PARTS = Set.of("carousel", "carousel_core", "carousel_large", "carousel_space", "carousel_space_seat", "carousel_seat", "drone_light", "suit_light", "containment_bars", "nano_housing", "gantry", "mech_case");

    private static JsonObject read(String path) {
        try (var in = new InputStreamReader(EverythingTests.class.getResourceAsStream("/assets/starkarmory/" + path + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static <T> List<Map.Entry<net.minecraft.resources.ResourceKey<T>, T>> ours(net.minecraftforge.registries.IForgeRegistry<T> registry) {
        return registry.getEntries().stream().filter(entry -> entry.getKey().location().getNamespace().equals(StarkSolution.MOD_ID)).toList();
    }

    private static String broken(Throwable e) {
        StackTraceElement at = java.util.Arrays.stream(e.getStackTrace()).filter(line -> line.getClassName().contains("starkarmory") && !line.getClassName().contains("gametest")).findFirst().orElse(e.getStackTrace()[0]);
        return e.getClass().getSimpleName() + " " + e.getMessage() + " at " + at;
    }

    /** What it is for, in one line under its name, in both languages. */
    @GameTest(template = "empty")
    public static void everyItemSaysWhatItIsFor(GameTestHelper helper) {
        Set<String> silent = new TreeSet<>();
        for (String language : LANGUAGES) {
            JsonObject words = read("lang/" + language);
            for (var entry : ours(ForgeRegistries.ITEMS)) {
                String id = entry.getKey().location().getPath();
                if (entry.getValue() instanceof SuitArmorItem || entry.getValue() instanceof ForgeSpawnEggItem) {
                    continue;
                }

                List<Component> lines = new ArrayList<>(List.of(Component.translatable("explain.starkarmory." + id)));
                entry.getValue().appendHoverText(new ItemStack(entry.getValue()), helper.getLevel(), lines, TooltipFlag.NORMAL);
                boolean said = lines.stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(line -> ((TranslatableContents) line).getKey())
                    .anyMatch(key -> words.has(key) && words.get(key).getAsString().replace("%s", "").length() >= 30);
                if (!said) {
                    silent.add(id);
                }
            }
        }

        check(silent.isEmpty(), silent.size() + " items say nothing: " + silent);
        helper.succeed();
    }

    /** Every item one can hold, every creature, every effect has its place in the guide, and every link leads somewhere. */
    @GameTest(template = "empty")
    public static void theGuideKnowsEverything(GameTestHelper helper) {
        StringBuilder wrong = new StringBuilder();
        for (String language : LANGUAGES) {
            String guide = read("guide/" + language).toString();
            JsonObject words = read("lang/" + language);
            Set<String> items = new TreeSet<>();
            for (var entry : ours(ForgeRegistries.ITEMS)) {
                String id = entry.getKey().location().getPath();
                if (!(entry.getValue() instanceof SuitArmorItem) && !(entry.getValue() instanceof ForgeSpawnEggItem) && !PARTS.contains(id) && !ItemNotes.known(entry.getValue())) {
                    items.add(id);
                }
            }

            check(guide.contains("\"auto\":\"things\""), language + ": the chapter of all the things is missing");
            Set<String> others = new TreeSet<>();
            for (var effect : ours(ForgeRegistries.MOB_EFFECTS)) {
                if (!guide.contains(words.get(effect.getValue().getDescriptionId()).getAsString()) || !words.has(effect.getValue().getDescriptionId() + ".description")) {
                    others.add(effect.getKey().location().getPath());
                }
            }
            for (var type : ours(ForgeRegistries.ENTITY_TYPES)) {
                String id = type.getKey().location().getPath();
                String name = words.has(type.getValue().getDescriptionId()) ? words.get(type.getValue().getDescriptionId()).getAsString() : "?";
                // The guide calls them by their trade, without the name of the Consortium.
                if (id.startsWith("acheron_") && !guide.toLowerCase(Locale.ROOT).contains(name.replaceAll(" ?Acheron ?", "").replaceAll("^(The|Il|La) ", "").toLowerCase(Locale.ROOT))) {
                    others.add(id);
                }
            }

            Matcher links = Pattern.compile("\\{(item|suit|ability|trait|entry):([a-z0-9_:./]+)}").matcher(guide);
            Set<String> lost = new TreeSet<>();
            while (links.find()) {
                String to = links.group(2);
                ResourceLocation id = to.contains(":") ? new ResourceLocation(to) : StarkSolution.id(to);
                boolean there = switch (links.group(1)) {
                    case "item" -> ForgeRegistries.ITEMS.containsKey(id);
                    case "suit" -> ModSuits.byId(id.getPath()) != null;
                    case "ability" -> ModAbilities.get(id) != null;
                    case "entry" -> guide.contains("\"id\":\"" + to.substring(to.lastIndexOf('/') + 1) + "\"") || to.endsWith("/intro") && guide.contains("\"auto\":\"" + to.split("/")[0] + "\"");
                    default -> true;
                };
                if (!there) {
                    lost.add(links.group());
                }
            }

            if (!items.isEmpty() || !others.isEmpty() || !lost.isEmpty()) {
                wrong.append(language).append(": items ").append(items).append(", effects ").append(others).append(", links to nothing ").append(lost).append("; ");
            }
        }

        check(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    /** Whoever plays in survival can have everything the creative tab shows. */
    @GameTest(template = "empty")
    public static void everythingCanBeHad(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Set<Item> had = new HashSet<>();
        level.getRecipeManager().getRecipes().forEach(recipe -> had.add(recipe.getResultItem(level.registryAccess()).getItem()));
        ResearchProjects.all().forEach(project -> project.fabrications().forEach(made -> had.add(made.create().getItem())));
        Set<String> missing = new TreeSet<>();
        StringBuilder loot = new StringBuilder();
        level.getServer().getResourceManager().listResources("loot_tables", id -> id.getNamespace().equals(StarkSolution.MOD_ID) || id.getPath().endsWith(".json") && id.getNamespace().equals("starkarmory")).forEach((id, resource) -> {
            try (var in = resource.openAsReader()) {
                String text = com.google.common.io.CharStreams.toString(in);
                String block = id.getPath().contains("/blocks/") ? id.getPath().replaceAll(".*/|\\.json", "") : "";
                // A block that drops itself still has to come from somewhere, except what the world has.
                loot.append(block.endsWith("_ore") || block.isEmpty() ? text + (block.isEmpty() ? "" : "\"starkarmory:" + block + "\"") : "");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        for (var entry : ours(ForgeRegistries.ITEMS)) {
            Item item = entry.getValue();
            String id = entry.getKey().location().getPath();
            boolean built = com.starksolution.gadget.Gadget.values().length > 0 && java.util.Arrays.stream(com.starksolution.gadget.Gadget.values()).anyMatch(gadget -> gadget.item() == item || gadget.result().is(item));
            if (!(item instanceof SuitArmorItem) && !(item instanceof ForgeSpawnEggItem) && !PARTS.contains(id) && !had.contains(item) && !built && !loot.toString().contains("\"starkarmory:" + id + "\"")) {
                missing.add(id);
            }
        }

        // Built at the workbench of the suits, not by a recipe; and what the console alone is.
        missing.removeIf(id -> id.startsWith("nano_reactor_") || id.equals("acheron_console") || id.equals("blueprint") || id.equals("suitcase"));
        check(missing.isEmpty(), "nowhere to be had: " + missing);
        helper.succeed();
    }

    /** In the air, on a block, on somebody, in both hands' ways: whatever it does, it does not break the game. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyItemCanBeUsed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 152);
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            StringBuilder wrong = new StringBuilder();
            BlockPos floor = BlockPos.containing(center);
            for (var entry : ours(ForgeRegistries.ITEMS)) {
                for (boolean sneaking : new boolean[]{false, true}) {
                    BlockPos.betweenClosed(floor.offset(-6, 0, -6), floor.offset(6, 0, 6)).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2));
                    BlockPos.betweenClosed(floor.offset(-6, 1, -6), floor.offset(6, 9, 6)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
                    ServerPlayer player = TestSuits.rider(helper);
                    Pig pig = EntityType.PIG.create(level);
                    try {
                        player.setGameMode(GameType.SURVIVAL);
                        player.setPos(center.add(0.0, 1.0, 3.0));
                        player.setShiftKeyDown(sneaking);
                        pig.setPos(center.add(2.0, 1.0, 0.0));
                        level.addFreshEntity(pig);
                        ItemStack stack = new ItemStack(entry.getValue(), Math.min(4, entry.getValue().getMaxStackSize()));
                        ItemStack kept = ItemStack.of(stack.save(new CompoundTag()));
                        check(ItemStack.matches(kept, stack), "not itself after a save");
                        stack.getHoverName();
                        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                        stack.inventoryTick(level, player, 0, true);
                        player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0.0, 0.5, 0.0), Direction.UP, floor, false));
                        player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
                        player.interactOn(pig, InteractionHand.MAIN_HAND);
                        player.attack(pig);
                        TestSuits.tick(player);
                        player.releaseUsingItem();
                        player.drop(true);
                        TestSuits.tick(player);
                        // What it has built is opened by an empty hand, then taken away.
                        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        BlockPos above = floor.above();
                        if (!level.getBlockState(above).isAir()) {
                            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(above), Direction.UP, above, false));
                            player.closeContainer();
                            level.destroyBlock(above, true, player);
                        }
                    } catch (Throwable e) {
                        wrong.append(entry.getKey().location().getPath()).append(sneaking ? " (sneaking)" : "").append(": ").append(broken(e)).append("; ");
                    } finally {
                        pig.discard();
                        player.discard();
                    }
                }
            }

            level.getEntitiesOfClass(Entity.class, new AABB(floor).inflate(40.0), entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
            check(wrong.isEmpty(), wrong.toString());
        }).thenSucceed();
    }

    /** Every state of every block: placed, looked at, turned, ticked, saved, washed by water, blown up and mined. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyBlockStandsAndFalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 152);
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            StringBuilder wrong = new StringBuilder();
            BlockPos at = BlockPos.containing(center);
            ServerPlayer player = TestSuits.rider(helper);
            player.setPos(center.add(0.0, 0.0, 4.0));
            for (var entry : ours(ForgeRegistries.BLOCKS)) {
                Block block = entry.getValue();
                String id = entry.getKey().location().getPath();
                try {
                    for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                        level.setBlock(at, state, 2 | 16);
                        state.getShape(level, at);
                        state.getCollisionShape(level, at);
                        state.rotate(level, at, Rotation.CLOCKWISE_90);
                        state.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK);
                        state.getLightEmission(level, at);
                        if (state.isRandomlyTicking()) {
                            state.randomTick(level, at, level.random);
                        }

                        level.setBlock(at, state, 2 | 16);
                        state.tick(level, at, level.random);
                    }

                    level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
                    level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), 2);
                    level.setBlockAndUpdate(at, block.defaultBlockState());
                    BlockEntity entity = level.getBlockEntity(at);
                    if (block instanceof net.minecraft.world.level.block.EntityBlock) {
                        if (entity != null) {
                            CompoundTag tag = entity.saveWithFullMetadata();
                            BlockEntity again = BlockEntity.loadStatic(at, block.defaultBlockState(), tag);
                            check(again != null && again.saveWithFullMetadata().equals(tag), "its contents change when saved");
                            entity.getUpdateTag();
                        }
                    }

                    if (!PARTS.contains(id) && level.getBlockState(at).is(block)) {
                        ItemStack picked = block.getCloneItemStack(level, at, level.getBlockState(at));
                        check(!picked.isEmpty(), "nothing to pick");
                        // Whoever builds near water must not lose it to the first drop.
                        boolean blocks = level.getBlockState(at).blocksMotion() || level.getBlockState(at).getBlock() instanceof net.minecraft.world.level.block.LiquidBlockContainer;
                        check(blocks, "water washes it away");
                        List<ItemStack> drops = Block.getDrops(level.getBlockState(at), level, at, entity, player, new ItemStack(Items.NETHERITE_PICKAXE));
                        check(!drops.isEmpty() || id.equals("acheron_console"), "drops nothing");
                    }

                    level.destroyBlock(at, true, player);
                    check(!level.getBlockState(at).is(block), "it can not be taken away");
                } catch (Throwable e) {
                    wrong.append(id).append(": ").append(broken(e)).append("; ");
                }

                BlockPos.betweenClosed(at.offset(-5, -2, -5), at.offset(5, 6, 5)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
            }

            player.discard();
            level.getEntitiesOfClass(Entity.class, new AABB(at).inflate(40.0), found -> !(found instanceof ServerPlayer)).forEach(Entity::discard);
            check(wrong.isEmpty(), wrong.toString());
        }).thenSucceed();
    }

    /** A piece of an open door is taken away: the rest of it still closes. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aBrokenDoorStillCloses(GameTestHelper helper) {
        BlockPos low = new BlockPos(1, 2, 1);
        BlockState door = ModBlocks.ACHERON_DOOR.get().defaultBlockState();
        helper.setBlock(low, door);
        helper.setBlock(low.above(), door);
        AcheronDoorBlock.open(helper.getLevel(), helper.absolutePos(low));
        check(helper.getBlockState(low.above()).getValue(AcheronDoorBlock.OPEN), "the door opens whole");
        helper.setBlock(low, Blocks.AIR);
        helper.runAfterDelay(130, () -> {
            check(!helper.getBlockState(low.above()).getValue(AcheronDoorBlock.OPEN), "what is left of the door stays open for ever");
            helper.succeed();
        });
    }

    /** Every creature and thing that flies lives for a second and comes back from a save as it was. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyEntityLivesAndIsSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 153);
        StringBuilder wrong = new StringBuilder();
        List<Entity> alive = new ArrayList<>();
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            for (var entry : ours(ForgeRegistries.ENTITY_TYPES)) {
                try {
                    Entity entity = entry.getValue().create(level);
                    entity.setPos(center.add(alive.size() % 6 * 6.0 - 15.0, 1.0, alive.size() / 6 * 6.0 - 12.0));
                    CompoundTag tag = new CompoundTag();
                    entity.saveAsPassenger(tag);
                    if (!tag.isEmpty()) {
                        Entity again = EntityType.loadEntityRecursive(tag, level, loaded -> loaded);
                        check(again != null && again.getType() == entity.getType(), "lost when saved");
                    }

                    level.addFreshEntity(entity);
                    alive.add(entity);
                } catch (Throwable e) {
                    wrong.append(entry.getKey().location().getPath()).append(": ").append(broken(e)).append("; ");
                }
            }
        }).thenIdle(20).thenExecute(() -> {
            for (Entity entity : alive) {
                try {
                    entity.saveWithoutId(new CompoundTag());
                    entity.hurt(level.damageSources().generic(), 1.0F);
                    entity.getAddEntityPacket();
                } catch (Throwable e) {
                    wrong.append(entity.getType()).append(": ").append(broken(e)).append("; ");
                }

                entity.discard();
            }

            level.getEntitiesOfClass(Entity.class, new AABB(BlockPos.containing(center)).inflate(60.0), found -> !(found instanceof ServerPlayer)).forEach(Entity::discard);
            check(wrong.isEmpty(), wrong.toString());
        }).thenSucceed();
    }

    /** Every ability of every suit is started, held, let go: each of them does something in at least one suit, none breaks. */
    @GameTest(template = "empty", batch = "everything", timeoutTicks = 1200)
    public static void everyAbilityOfEverySuitRuns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<SuitDefinition> suits = List.copyOf(ModSuits.all());
        Vec3[] centers = {TestSuits.remote(helper, 154), TestSuits.remote(helper, 155)};
        StringBuilder wrong = new StringBuilder();
        Set<ResourceLocation> tried = new HashSet<>();
        Set<ResourceLocation> worked = new HashSet<>();
        int longest = suits.stream().mapToInt(suit -> suit.abilities().size()).max().orElse(0);
        ServerPlayer[] players = new ServerPlayer[suits.size()];
        String[] before = new String[suits.size()];
        int[] age = {-1};
        helper.onEachTick(() -> {
            for (Vec3 center : centers) {
                if (!TestSuits.areaTicking(helper, center)) {
                    return;
                }
            }

            int now = ++age[0];
            int step = now % 30;
            int index = now / 30;
            for (int i = 0; i < suits.size(); i++) {
                SuitDefinition suit = suits.get(i);
                if (now == 0) {
                    ServerPlayer player = suit.mech() ? TestSuits.rider(helper) : TestSuits.player(helper);
                    // Machines have their own floor, far above the others.
                    player.setPos(centers[i % 2].add(i / 2 % 8 * 12.0 - 42.0, suit.mech() ? 60.0 : 0.0, i / 16 * 16.0 - 28.0));
                    if (suit.mech()) {
                        AbilityTests.mech(helper, player, suit.id());
                    } else {
                        player.getAbilities().mayfly = true;
                        player.getAbilities().flying = true;
                        TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
                    }

                    TestSuits.target(player, suit.mech() ? 4.0 : 3.0, 0.0);
                    players[i] = player;
                }

                if (index >= suit.abilities().size() || players[i] == null) {
                    continue;
                }

                ServerPlayer player = players[i];
                ResourceLocation id = suit.abilities().get(index);
                Ability ability = ModAbilities.get(id);
                try {
                    if (step == 0) {
                        check(ability != null, "there is no such ability");
                        tried.add(id);
                        if (!suit.mech()) {
                            TestSuits.wear(player, suit, SuitPiece.BODY.toArray(new SuitPiece[0]));
                        }

                        // Whatever the one before is still doing would keep this one waiting.
                        StarkPlayerData.get(player).ifPresent(data -> {
                            data.abilities().stopChannel();
                            data.abilities().stopCharging();
                        });
                        player.setDeltaMovement(Vec3.ZERO);
                        before[i] = String.valueOf(SuitAccess.reactor(player).getTag());
                        AbilityManager.onInput(player, id, true, new int[0]);
                    } else if (step == 24) {
                        AbilityManager.onInput(player, id, false, new int[0]);
                    } else if (step == 29) {
                        boolean cooling = StarkPlayerData.get(player).map(data -> data.abilities().onCooldown(ability, level.getGameTime())).orElse(false);
                        if (cooling || !String.valueOf(SuitAccess.reactor(player).getTag()).equals(before[i])) {
                            worked.add(id);
                        }
                    }

                    TestSuits.tick(player);
                } catch (Throwable e) {
                    wrong.append(suit.id()).append(' ').append(id.getPath()).append(": ").append(broken(e)).append("; ");
                    player.discard();
                    players[i] = null;
                }
            }

            if (now == longest * 30) {
                for (ServerPlayer player : players) {
                    if (player != null) {
                        if (player.getVehicle() != null) {
                            AbilityTests.clear(helper, player.blockPosition());
                            player.stopRiding();
                        }

                        player.discard();
                    }
                }

                for (Vec3 center : centers) {
                    level.getEntitiesOfClass(Entity.class, new AABB(BlockPos.containing(center)).inflate(70.0), found -> !(found instanceof ServerPlayer)).forEach(Entity::discard);
                }

                Set<ResourceLocation> idle = new TreeSet<>(tried);
                idle.removeAll(worked);
                StarkSolution.LOGGER.info("EVERY ability: {} tried on {} suits, nothing seen from {}", tried.size(), suits.size(), idle);
                check(wrong.isEmpty(), wrong.toString());
                check(idle.isEmpty(), "nothing happens with " + idle);
                helper.succeed();
            }
        });
    }

    /** Every command there is, with something sensible in every place. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyCommandAnswers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestSuits.rider(helper);
        Vec3 center = TestSuits.remote(helper, 156);
        player.setPos(center);
        var server = level.getServer();
        List<String> lines = new ArrayList<>();
        for (CommandNode<CommandSourceStack> node : server.getCommands().getDispatcher().getRoot().getChildren()) {
            if (node.getName().equals("starkarmory") || node.getName().equals("vesper") || node.getName().equals("stark")) {
                collect(node, node.getName(), lines, 0);
            }
        }

        StringBuilder wrong = new StringBuilder();
        check(lines.size() > 12, "only " + lines);
        for (String line : lines) {
            if (line.contains(" base ")) {
                // Bases are built whole by their own tests.
                continue;
            }

            try {
                CommandSourceStack source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
                server.getCommands().getDispatcher().execute(line, source);
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                if (e.getMessage().contains("nknown") || e.getMessage().contains("ncorrect")) {
                    wrong.append(line).append(": ").append(e.getMessage()).append("; ");
                }
            } catch (Throwable e) {
                wrong.append(line).append(": ").append(broken(e)).append("; ");
            }
        }

        player.discard();
        StarkSolution.LOGGER.info("EVERY command: {}", lines);
        check(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    /** Whoever is only watching has no hands. */
    @GameTest(template = "empty")
    public static void theWatchingTouchNothing(GameTestHelper helper) {
        ServerPlayer player = TestSuits.player(helper);
        TestSuits.wear(player, TestSuits.suit("mark_7"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        player.setGameMode(GameType.SPECTATOR);
        RecallActionPacket.apply(player, new RecallActionPacket(RecallActionPacket.Action.LEAVE));
        check(SuitAccess.active(player) != null, "a spectator left the suit behind");
        player.setGameMode(GameType.SURVIVAL);
        RecallActionPacket.apply(player, new RecallActionPacket(RecallActionPacket.Action.LEAVE));
        check(SuitAccess.active(player) == null, "the same player cannot leave it when back to playing");
        player.discard();
        helper.succeed();
    }

    private static void collect(CommandNode<CommandSourceStack> node, String line, List<String> lines, int deep) {
        if (node.getCommand() != null) {
            lines.add(line);
        }

        for (CommandNode<CommandSourceStack> next : node.getChildren()) {
            String word = next.getName();
            if (next instanceof ArgumentCommandNode<?, ?> argument) {
                word = switch (argument.getName()) {
                    case "targets" -> "@s";
                    case "suit" -> "mark_3";
                    case "percent" -> "50";
                    case "ticks" -> "100";
                    case "state" -> "turbo";
                    default -> "mark 3";
                };
            }

            if (deep < 6) {
                collect(next, line + " " + word, lines, deep + 1);
            }
        }
    }
}

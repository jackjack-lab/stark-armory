package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.mojang.authlib.GameProfile;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.armory.SuitIds;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.protocol.Deploy;
import com.starksolution.registry.ModBlocks;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.assistant.SuitNames;
import com.starksolution.assistant.Assistant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Orders written in the chat. Nobody here has a tablet. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class ChatTests {
    /** Remembers what it was told. */
    static final class Listener extends ServerPlayer {
        private final List<String> heard = new ArrayList<>();

        private Listener(GameTestHelper helper, GameProfile profile) {
            super(helper.getLevel().getServer(), helper.getLevel(), profile);
            this.connection = new FakePlayer(helper.getLevel(), profile).connection;
        }

        @Override
        public void sendSystemMessage(Component text, boolean overlay) {
            // On the test server texts are not translated: the keys and the names are there.
            this.heard.add(text.toString());
        }

        long count(String words) {
            return this.heard.stream().filter(line -> line.contains(words)).count();
        }

        boolean heard(String words) {
            return this.heard.stream().anyMatch(line -> line.contains(words));
        }
    }

    static Listener listener(GameTestHelper helper, String name) {
        Listener player = new Listener(helper, new GameProfile(UUID.randomUUID(), name));
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    private static ArmoryRecord stored(GameTestHelper helper, ServerPlayer owner, String suit, int x, int z) {
        BlockPos pos = helper.absolutePos(new BlockPos(x, 1, z));
        helper.getLevel().setBlock(pos, ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 3);
        HallOfArmorBlockEntity hall = (HallOfArmorBlockEntity)helper.getLevel().getBlockEntity(pos);
        ArmorySavedData data = ArmorySavedData.get(owner.server);
        data.hallOwner(GlobalPos.of(helper.getLevel().dimension(), pos), owner.getUUID(), false);
        ArmoryRecord record = data.create(UUID.randomUUID(), owner.getUUID(), TestSuits.suit(suit));
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = items.get(SuitRack.index(slot));
            SuitIds.stamp(stack, record.id());
            hall.rack().set(slot, stack);
        }

        record.setHall(helper.getLevel().dimension(), pos, hall.rack().stacks());
        return record;
    }

    /** True if the message was kept from the other players. */
    static boolean write(Listener player, String message) {
        player.heard.clear();
        return MinecraftForge.EVENT_BUS.post(new ServerChatEvent(player, message, Component.literal(message)));
    }

    private static ShellMode mode(ServerPlayer player, ArmoryRecord record) {
        SuitShellEntity shell = Deploy.find(player, record);
        return shell == null ? null : shell.mode();
    }

    private static void end(GameTestHelper helper, ServerPlayer... players) {
        for (ServerPlayer player : players) {
            for (ArmoryRecord record : ArmorySavedData.get(player.server).owned(player.getUUID())) {
                SuitShellEntity shell = Deploy.find(player, record);
                if (shell != null) {
                    shell.takeItems();
                    shell.discard();
                }
            }

            player.discard();
        }

        helper.succeed();
    }

    private static void named(String text, String... ids) {
        Set<SuitDefinition> found = SuitNames.find(SuitNames.plain(text)).suits();
        check(found.size() == ids.length, text + " gave " + found.stream().map(SuitDefinition::id).toList());
        for (String id : ids) {
            check(found.contains(TestSuits.suit(id)), text + " did not give " + id);
        }
    }

    /**
     * The Marks are shown with their number, in figures, and the name of their design: Mark 42 "Mosaico". The other suits by their design
     * only. Whoever says the number, the whole name or the design alone is understood.
     */
    @GameTest(template = "empty")
    public static void suitsAreShownWithNumberAndName(GameTestHelper helper) {
        List<String> wrong = new java.util.ArrayList<>();
        java.util.regex.Pattern numbered = java.util.regex.Pattern.compile("Mark (\\d+) \"([^\"]+)\"");
        for (String language : new String[]{"it_it", "en_us"}) {
            com.google.gson.JsonObject texts;
            try (var in = new java.io.InputStreamReader(ChatTests.class.getResourceAsStream("/assets/starkarmory/lang/" + language + ".json"), java.nio.charset.StandardCharsets.UTF_8)) {
                texts = com.google.gson.JsonParser.parseReader(in).getAsJsonObject();
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }

            Set<String> seen = new java.util.HashSet<>();
            for (SuitDefinition suit : com.starksolution.suit.ModSuits.all()) {
                String name = texts.get(suit.translationKey()).getAsString();
                String design = name;
                if (suit.id().startsWith("mark_")) {
                    java.util.regex.Matcher matcher = numbered.matcher(name);
                    if (!matcher.matches() || !matcher.group(1).equals(suit.id().substring(5))) {
                        wrong.add(language + " " + name);
                        continue;
                    }

                    design = matcher.group(2);
                    named("mark " + matcher.group(1), suit.id());
                } else if (name.contains("\"") || name.matches(".*\\b(Mark|Mk)\\b.*")) {
                    wrong.add(language + " " + name);
                    continue;
                }

                if (!seen.add(design) || design.matches(".*\\b[IVXL]+\\b.*")) {
                    wrong.add(language + " " + name);
                    continue;
                }

                named(name, suit.id());
                named(design, suit.id());
                String reactor = "item.starkarmory.nano_reactor_" + suit.id();
                if (texts.has(reactor)) {
                    String wanted = language.equals("it_it") ? "Reattore " + design : design + " Reactor";
                    if (!texts.get(reactor).getAsString().equals(wanted)) {
                        wrong.add(texts.get(reactor).getAsString() + " instead of " + wanted);
                    }
                }
            }
        }

        check(wrong.isEmpty(), wrong.size() + " names: " + wrong);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suitsAreFoundByNumberAndName(GameTestHelper helper) {
        named("chiamami la Mark 42", "mark_42");
        named("call mk42 please", "mark_42");
        named("la Mark XLII!", "mark_42");
        named("mark vii e mark l", "mark_7", "mark_50");
        named("chiama la 85", "mark_85");
        named("voglio il mosaico", "mark_42");
        named("bring me the Tuning Fork", "mark_26");
        named("War Machine Mk II", "war_machine_mk2");
        named("war machine mark 1", "war_machine_mk1");
        named("hulkbuster", "mark_44");
        named("bleeding edge", "bleeding_edge");
        named("mark 99");
        named("house party");
        for (SuitDefinition suit : com.starksolution.suit.ModSuits.all()) {
            named(suit.id().replace('_', ' '), suit.id());
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eachPlayerHasTheirOwnAssistant(GameTestHelper helper) {
        Listener one = listener(helper, "chat_one");
        Listener two = listener(helper, "chat_two");
        ArmoryRecord first = stored(helper, one, "mark_7", 0, 0);
        ArmoryRecord second = stored(helper, two, "mark_7", 4, 0);
        Assistant.rename(two, "Friday");
        two.heard.clear();
        check(!write(one, "ciao a tutti") && one.heard.isEmpty(), "an ordinary message was taken");
        check(!write(one, "jarvisone vieni qui") && !write(one, "chiedi a Jarvis"), "a message to somebody else was taken");
        check(!write(one, "Friday, seguimi con la mark 7"), "answered to the name another player chose");
        two.heard.clear();
        check(write(one, "Jarvis, la mark 7 mi segue"), "the others can read the order");
        check(one.heard("JARVIS") && one.heard("assistant.starkarmory.follow."), "no answer: " + one.heard);
        check(two.heard.isEmpty(), "the other player heard " + two.heard);
        check(mode(one, first) == ShellMode.LEGION, "does not follow: " + first.state());
        check(write(one, "Jarvis, mark 7 resta li") && mode(one, first) == ShellMode.STANDING, "does not stay: " + one.heard);
        // A name and a number, both of places and not of suits.
        GlobalPos other = HomeTests.other(helper, one);
        ArmorySavedData.get(one.server).hallMachine(other, other.pos(), "Garage al mare");
        check(write(one, "Jarvis, mark 7 torna al garage al mare") && mode(one, first) == ShellMode.RETURNING && other.equals(first.home()), "not to the garage: " + one.heard);
        check(write(one, "Jarvis, la mark 7 torna alla hall 1") && !other.equals(first.home()), "not to the hall: " + one.heard);
        write(one, "Jarvis, la mark 7 mi segue");
        ArmorySavedData.get(one.server).hallGone(other);
        check(second.state() == ArmoryState.HALL, "the suit of another player left");
        check(write(two, "friday difendi con la mark 7") && mode(two, second) == ShellMode.SENTRY, "the chosen name does not work: " + two.heard);
        check(two.heard("Friday") && !two.heard("JARVIS"), "wrong name in the answer: " + two.heard);
        check(!write(one, "vesper tutte a casa") && !write(two, "Jarvis, tutte a casa"), "answered to an old name");
        check(write(one, "jarvis tutte a casa") && mode(one, first) == ShellMode.RETURNING, "does not go home: " + one.heard);
        check(mode(two, second) == ShellMode.SENTRY, "the suit of another player went home");
        end(helper, one, two);
    }

    @GameTest(template = "empty")
    public static void aSuitComesWhenCalled(GameTestHelper helper) {
        Listener player = listener(helper, "chat_call");
        ArmoryRecord first = stored(helper, player, "mark_7", 0, 0);
        ArmoryRecord second = stored(helper, player, "mark_42", 4, 0);
        write(player, "jarvis chiamami l'armatura Mark 42");
        check(second.state() == ArmoryState.IN_FLIGHT && first.state() == ArmoryState.HALL, "not called, or not in pieces: " + player.heard);
        write(player, "jarvis chiamami l'armatura pippo");
        check(player.heard("no_such_suit") && player.heard("pippo") && first.state() == ArmoryState.HALL, "a suit that does not exist: " + player.heard);
        write(player, "jarvis chiamami la mark 85");
        check(player.heard("not_yours"), "a suit of nobody: " + player.heard);
        write(player, "jarvis manda la mark 7 a Mario");
        check(player.heard("to_whom") && first.state() == ArmoryState.HALL, "sent to somebody who is not there: " + player.heard);
        write(player, "jarvis, call the hive");
        check(first.state() == ArmoryState.SHELL, "not called by nickname: " + player.heard);
        for (String text : List.of("stato", "deposito", "pezzi", "aiuto", "", "bla bla bla", "conferma", "smetti di pilotare", "togli il reattore", "fammi uscire")) {
            check(write(player, "jarvis " + text) && player.heard.size() >= 2, "no answer to " + text);
        }

        end(helper, player);
    }

    @GameTest(template = "empty")
    public static void theHousePartyStartsFromTheChat(GameTestHelper helper) {
        Listener player = listener(helper, "chat_party");
        List<ArmoryRecord> suits = new ArrayList<>();
        int needed = CommonConfig.LEGION_MIN_FOR_HOUSE_PARTY.get();
        for (int i = 0; i < needed; i++) {
            suits.add(stored(helper, player, "mark_" + (8 + i), i % 3 * 2, i / 3 * 2));
        }

        write(player, "Jarvis house party");
        check(player.heard("house_party_no_core") && suits.get(0).state() == ArmoryState.HALL, "started without a core: " + player.heard);
        BlockPos core = helper.absolutePos(new BlockPos(1, 1, 0));
        helper.getLevel().setBlock(core, ModBlocks.ASSISTANT_CORE.get().defaultBlockState(), 3);
        ArmorySavedData.get(player.server).linkCore(player.getUUID(), GlobalPos.of(helper.getLevel().dimension(), core));
        write(player, "Jarvis house party");
        check(suits.stream().allMatch(record -> mode(player, record) == ShellMode.LEGION), "not everybody came: " + player.heard);
        end(helper, player);
    }

    @GameTest(template = "empty")
    public static void destructionHasToBeConfirmed(GameTestHelper helper) {
        Listener player = listener(helper, "chat_boom");
        ArmoryRecord record = stored(helper, player, "mark_7", 0, 0);
        write(player, "jarvis conferma");
        check(record.state() == ArmoryState.HALL, "confirmed nothing");
        write(player, "jarvis autodistruggi la mark 7");
        check(player.heard("chat.confirm") && record.state() == ArmoryState.HALL, "no question: " + player.heard);
        write(player, "jarvis no");
        write(player, "jarvis conferma");
        check(record.state() == ArmoryState.HALL, "destroyed after a no");
        write(player, "jarvis self-destruct the mark 7");
        write(player, "jarvis stato");
        write(player, "jarvis conferma");
        check(record.state() == ArmoryState.HALL, "an old question was still open");
        write(player, "jarvis autodistruggi la mark 7");
        write(player, "jarvis conferma");
        check(record.state() == ArmoryState.DESTROYED, "not destroyed: " + player.heard);
        end(helper, player);
    }

    @GameTest(template = "empty")
    public static void aFriendAnswersInTheChat(GameTestHelper helper) {
        Listener owner = listener(helper, "chat_owner");
        Listener friend = listener(helper, "chat_friend7");
        ArmoryRecord record = stored(helper, owner, "mark_42", 0, 0);
        ArmoryRecord other = stored(helper, owner, "mark_7", 4, 0);
        write(owner, "jarvis presta la mark 42 a chat_friend7");
        check(friend.heard("assistant.starkarmory.offer") && record.state() == ArmoryState.HALL, "no offer: " + owner.heard);
        write(friend, "jarvis no grazie");
        check(record.state() == ArmoryState.HALL && record.lentTo() == null, "left after a no");
        write(owner, "jarvis lend the mark 42 to chat_friend7");
        write(friend, "jarvis difendimi");
        check(friend.getUUID().equals(record.lentTo()) && record.state() == ArmoryState.SHELL, "not lent: " + friend.heard);
        check(other.state() == ArmoryState.HALL, "a suit nobody asked for left");
        end(helper, owner, friend);
    }
}

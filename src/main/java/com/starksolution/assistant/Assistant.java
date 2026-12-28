package com.starksolution.assistant;

import net.minecraft.locale.Language;
import java.util.function.Supplier;
import com.starksolution.gadget.Glasses;
import org.jetbrains.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import java.util.UUID;
import com.starksolution.armory.ArmorySync;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.recall.RecallFx;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModItems;
import java.util.Locale;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The assistant's voice: one name for each player and a handful of remarks for each occasion. */
public final class Assistant {
    public static final int NAME_LENGTH = 16;
    private static final int REACH = 6;
    private static Supplier<String> shown = Assistant::defaultName;

    /** An occasion and how many remarks there are for it: assistant.starkarmory.[line].[from 1]. */
    public enum Line {
        HELLO(4),
        CALLED(3),
        HOME(3),
        PLATFORM(3),
        FOLLOW(3),
        DEFEND(3),
        STAY(3),
        OFFERED(2),
        SENT(2),
        DECLINED(2),
        TAKEN_BACK(2),
        DESTRUCT(3),
        WRECKED(3),
        RENAMED(3);

        private final int count;

        Line(int count) {
            this.count = count;
        }
    }

    private Assistant() {
    }

    /** For whoever has not chosen a name: the one of the server, or the one in the language file. The only place that decides it. */
    public static String defaultName() {
        String chosen = CommonConfig.SPEC.isLoaded() ? trim(CommonConfig.ASSISTANT_NAME.get()) : "";
        return chosen.isEmpty() ? languageName() : chosen;
    }

    public static String languageName() {
        return trim(Language.getInstance().getOrDefault("assistant.starkarmory.default_name"));
    }

    /** What the names of things say: on a client, the assistant of whoever plays there. */
    public static String shownName() {
        return shown.get();
    }

    public static void shownAs(Supplier<String> name) {
        shown = name;
    }

    private static String trim(String name) {
        String plain = SharedConstants.filterText(name).strip().replaceAll("\\s+", " ");
        return plain.length() > NAME_LENGTH ? plain.substring(0, NAME_LENGTH).strip() : plain;
    }

    /** Fit to be shown: no formatting codes, no line breaks, never empty. */
    public static String clean(String name) {
        String plain = trim(name);
        return plain.isEmpty() ? defaultName() : plain;
    }

    public static String name(ServerPlayer player) {
        return StarkPlayerData.get(player).map(StarkPlayerData::assistant).orElseGet(Assistant::defaultName);
    }

    /** Somebody in the game right now, in any dimension. */
    @Nullable
    public static ServerPlayer online(MinecraftServer server, @Nullable UUID id) {
        if (id != null) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getPlayerByUUID(id) instanceof ServerPlayer player) {
                    return player;
                }
            }
        }

        return null;
    }

    public static void rename(ServerPlayer player, String name) {
        String clean = clean(name);
        if (!clean.equals(name(player))) {
            StarkPlayerData.get(player).ifPresent(stark -> stark.setAssistant(clean));
            ArmorySync.markDirty(player.getUUID());
            remark(player, Line.RENAMED, clean);
        }
    }

    public static java.util.List<ServerPlayer> everyone(MinecraftServer server) {
        java.util.List<ServerPlayer> players = new java.util.ArrayList<>();
        server.getAllLevels().forEach(level -> players.addAll(level.players()));
        return players;
    }

    public static void say(ServerPlayer player, Component text, boolean alert) {
        if (AssistantChat.speaking(player)) {
            AssistantChat.reply(player, text);
            return;
        }

        RecallFx.hud(player, Component.translatable("assistant.starkarmory.says", name(player), text), alert);
    }

    public static void remark(ServerPlayer player, Line line, Object... args) {
        if (CommonConfig.ASSISTANT_REMARKS.get()) {
            int pick = 1 + player.getRandom().nextInt(line.count);
            say(player, Component.translatable("assistant.starkarmory." + line.name().toLowerCase(Locale.ROOT) + "." + pick, args), false);
        }
    }

    /** Orders need a tablet in the inventory or lit glasses on the nose, or a core or holographic table close by, or to be written in the chat. */
    public static boolean linked(ServerPlayer player) {
        // A whole suit on has its assistant inside.
        if (AssistantChat.speaking(player) || Glasses.on(player) || com.starksolution.armory.SuitIds.wornWhole(player) != null) {
            return true;
        }

        if (player.getInventory().hasAnyMatching(stack -> stack.is(ModItems.ARMORY_TABLET.get()))) {
            return true;
        }

        BlockPos at = player.blockPosition();
        return BlockPos.betweenClosedStream(at.offset(-REACH, -REACH, -REACH), at.offset(REACH, REACH, REACH))
            .anyMatch(
                pos -> player.level().isLoaded(pos)
                    && (player.level().getBlockState(pos).is(ModBlocks.ASSISTANT_CORE.get()) || player.level().getBlockState(pos).is(ModBlocks.HOLO_TABLE.get()))
            );
    }
}

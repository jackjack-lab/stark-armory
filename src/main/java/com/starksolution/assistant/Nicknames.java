package com.starksolution.assistant;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** Names the players give to their suits, to call them by. */
final class Nicknames {
    private static final int LONGEST = 24;
    private static final Pattern GIVE = Pattern.compile("(?iu)\\b(?:soprannomina(?:re)?|soprannome|nickname)\\s+(.+)");
    private static final Pattern LIST = Pattern.compile("(?iu)\\b(?:soprannomi|nicknames)\\b");
    private static final Set<String> SMALL = Set.of("la", "il", "lo", "le", "l", "alla", "al", "allo", "a", "come", "in", "as", "to", "the", "di", "of", "e", "is", "suit", "armatura", "tuta");

    private Nicknames() {
    }

    private static Map<String, String> of(ServerPlayer player) {
        return StarkPlayerData.get(player).map(StarkPlayerData::nicknames).orElse(Map.of());
    }

    /** The sentence with the names of the mod in place of those of the player. */
    static String expand(ServerPlayer player, String plain) {
        List<Map.Entry<String, String>> names = new ArrayList<>(of(player).entrySet());
        names.sort((a, b) -> b.getValue().length() - a.getValue().length());
        for (Map.Entry<String, String> name : names) {
            plain = plain.replace(SuitNames.plain(name.getValue()), SuitNames.plain(name.getKey()));
        }

        return plain;
    }

    /** True if the sentence was about nicknames. */
    static boolean hear(ServerPlayer player, String order) {
        if (LIST.matcher(order).find()) {
            Map<String, String> names = of(player);
            MutableComponent lines = Component.translatable("assistant.starkarmory.chat.nicknames" + (names.isEmpty() ? ".none" : ""), Assistant.name(player));
            names.forEach((id, name) -> {
                SuitDefinition suit = ModSuits.byId(id);
                if (suit != null) {
                    lines.append("\n").append(Component.translatable(suit.translationKey())).append(" = " + name);
                }
            });
            AssistantChat.reply(player, lines);
            return true;
        }

        Matcher give = GIVE.matcher(order);
        if (!give.find()) {
            return false;
        }

        SuitNames.Found found = SuitNames.find(SuitNames.plain(give.group(1)));
        if (found.suits().size() != 1) {
            AssistantChat.reply(player, Component.translatable("assistant.starkarmory.chat.nickname_which", Assistant.name(player)));
            return true;
        }

        SuitDefinition suit = found.suits().iterator().next();
        List<String> left = new ArrayList<>(List.of(found.rest().strip().split(" ")));
        StringBuilder name = new StringBuilder();
        for (String word : give.group(1).split("\\s+")) {
            String plain = SuitNames.plain(word).strip();
            if (!plain.isEmpty() && left.remove(plain) && !(SMALL.contains(plain) && name.isEmpty())) {
                name.append(name.isEmpty() ? "" : " ").append(word.replaceAll("[\\p{Cntrl}\u00a7\"]", ""));
            }
        }

        // "dai il soprannome Igor alla mark 42" leaves a small word at the end.
        String chosen = name.toString().replaceAll("(?i)\\s+(?:alla|al|allo|a|to|the|di|la)$", "").replaceAll("(?i)\\s+(?:to|alla|al)$", "");
        chosen = chosen.length() > LONGEST ? chosen.substring(0, LONGEST).strip() : chosen;
        Component model = Component.translatable(suit.translationKey());
        String given = chosen;
        if (given.isEmpty()) {
            StarkPlayerData.get(player).ifPresent(data -> data.nicknames().remove(suit.id()));
            AssistantChat.reply(player, Component.translatable("assistant.starkarmory.chat.nickname_gone", model));
        } else if (!SuitNames.find(SuitNames.plain(given)).suits().isEmpty()) {
            AssistantChat.reply(player, Component.translatable("assistant.starkarmory.chat.nickname_taken", given));
        } else {
            StarkPlayerData.get(player).ifPresent(data -> {
                data.nicknames().values().removeIf(other -> SuitNames.plain(other).equals(SuitNames.plain(given)));
                data.nicknames().put(suit.id(), given);
            });
            AssistantChat.reply(player, Component.translatable("assistant.starkarmory.chat.nicknamed", model, given, Assistant.name(player)));
        }

        return true;
    }
}

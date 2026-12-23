package com.starkarmory.vesper;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.starkarmory.StarkArmory;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds suits in a sentence: by number, Roman or not, by name or by nickname, in both languages of the mod. */
public final class SuitNames {
    private static final Pattern MARK = Pattern.compile("\\b(?:mark|marc|mk) ?([0-9]+|[ivxl]+)\\b");
    private static final String[] ROMAN = {"l", "xl", "x", "ix", "v", "iv", "i"};
    private static final int[] VALUE = {50, 40, 10, 9, 5, 4, 1};
    private static List<Alias> aliases;

    private record Alias(String text, SuitDefinition suit) {
    }

    /** What was understood, and the sentence without it. */
    public record Found(Set<SuitDefinition> suits, String rest) {
    }

    private SuitNames() {
    }

    /** Lower case, no accents, every sign a space, one space at each end. */
    public static String plain(String text) {
        String bare = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
        return " " + bare.replaceAll("[^a-z0-9]+", " ").strip() + " ";
    }

    static String roman(int number) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < VALUE.length; i++) {
            for (; number >= VALUE[i]; number -= VALUE[i]) {
                text.append(ROMAN[i]);
            }
        }

        return text.toString();
    }

    /** "mark 42", "Mk XLII" and "mk42" all become "mk42". */
    private static String marks(String plain) {
        Matcher matcher = MARK.matcher(plain);
        StringBuilder text = new StringBuilder();
        while (matcher.find()) {
            String number = matcher.group(1);
            for (int i = 1; i < 90 && !Character.isDigit(number.charAt(0)); i++) {
                if (roman(i).equals(number)) {
                    number = Integer.toString(i);
                }
            }

            matcher.appendReplacement(text, "mk" + number);
        }

        return matcher.appendTail(text).toString();
    }

    private static synchronized List<Alias> aliases() {
        if (aliases == null) {
            List<Alias> list = new ArrayList<>();
            for (SuitDefinition suit : ModSuits.all()) {
                if (suit.id().startsWith("mark_")) {
                    String number = suit.id().substring(5);
                    list.add(new Alias("mk" + number, suit));
                    list.add(new Alias(number, suit));
                } else {
                    list.add(new Alias(marks(plain(suit.id())).strip(), suit));
                }

                if (suit.id().startsWith("war_machine")) {
                    list.add(new Alias("war machine", suit));
                }

                if (suit.id().equals("mark_44")) {
                    list.add(new Alias("hulkbuster", suit));
                }
            }

            for (String language : new String[]{"it_it", "en_us"}) {
                JsonObject texts = texts(language);
                for (SuitDefinition suit : ModSuits.all()) {
                    String name = texts.has(suit.translationKey()) ? texts.get(suit.translationKey()).getAsString() : "";
                    int quote = name.indexOf('"');
                    if (quote >= 0) {
                        list.add(new Alias(plain(name.substring(quote)).strip(), suit));
                    }
                }
            }

            list.sort(Comparator.comparingInt((Alias alias) -> -alias.text.length()));
            aliases = list;
        }

        return aliases;
    }

    /** From the jar: a dedicated server knows no language but English. */
    private static JsonObject texts(String language) {
        try (InputStream in = SuitNames.class.getResourceAsStream("/assets/starkarmory/lang/" + language + ".json")) {
            return in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            StarkArmory.LOGGER.warn("No suit names in {}", language, e);
            return new JsonObject();
        }
    }

    public static Found find(String plain) {
        String text = marks(plain);
        Set<SuitDefinition> suits = new LinkedHashSet<>();
        List<Alias> list = aliases();
        for (int i = 0; i < list.size();) {
            // The same words can mean several suits.
            String words = list.get(i).text;
            boolean here = text.contains(" " + words + " ");
            for (; i < list.size() && list.get(i).text.equals(words); i++) {
                if (here) {
                    suits.add(list.get(i).suit);
                }
            }

            if (here) {
                text = text.replace(" " + words + " ", "  ");
            }
        }

        return new Found(suits, " " + text.strip().replaceAll(" +", " ") + " ");
    }
}

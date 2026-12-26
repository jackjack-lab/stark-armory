package com.starkarmory.client.voice;

import java.util.List;

/** Which of the voices a computer has suits the assistant best. */
public final class Voices {
    /** @param language as Windows writes it, "410" for Italian */
    public record Voice(String name, String language, boolean female) {
    }

    private Voices() {
    }

    /** The right language counts more than the right sex; -1 if there is none at all. */
    public static int pick(List<Voice> voices, String language, boolean female) {
        int best = -1;
        int most = -1;
        for (int i = 0; i < voices.size(); i++) {
            Voice voice = voices.get(i);
            int points = (speaks(voice, language) ? 4 : 0) + (voice.female == female ? 2 : 0);
            if (points > most) {
                most = points;
                best = i;
            }
        }

        return best;
    }

    /** The last two digits are the language, those before the country. */
    private static boolean speaks(Voice voice, String language) {
        for (String each : voice.language.split(";")) {
            String id = each.strip();
            if (id.length() >= 2 && id.substring(id.length() - 2).equals(language)) {
                return true;
            }
        }

        return false;
    }

    /** What is worth saying aloud: no lists, no codes, no signs a voice would spell out. */
    public static String spoken(String text) {
        String first = text.split("\n", 2)[0].replaceAll("\u00a7.", "").replaceAll("[<>\"*_#|\\[\\]{}]", " ").replaceAll("\\s+", " ").strip();
        return first.length() > 220 ? first.substring(0, 220) : first;
    }
}

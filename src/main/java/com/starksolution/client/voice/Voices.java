package com.starksolution.client.voice;

import java.util.List;

/** Which of the voices a computer has suits the assistant best. */
public final class Voices {
    /** @param language as Windows writes it, "410" for Italian */
    public record Voice(String name, String language, boolean female) {
    }

    /**
     * How a voice has to speak to be the assistant.
     *
     * @param pitch steps for Windows, 24 of them double the note
     * @param size of the throat, see {@link VoiceShape}
     * @param rate for Windows, 10 of them speak three times as fast
     */
    public record Manner(int pitch, double size, int rate) {
        /** How many times higher than the voice itself. */
        public double height() {
            return Math.pow(2.0, this.pitch / 24.0) * this.size;
        }
    }

    private static final Manner MALE = new Manner(-2, 0.94, 1);
    private static final Manner FEMALE = new Manner(-1, 0.97, 1);
    /** Many computers have one voice for a language: the other sex is made out of it. */
    private static final Manner MADE_MALE = new Manner(-9, 0.8, 3);
    private static final Manner MADE_FEMALE = new Manner(6, 1.16, 0);

    private Voices() {
    }

    public static Manner manner(Voice voice, boolean female) {
        return voice.female == female ? female ? FEMALE : MALE : female ? MADE_FEMALE : MADE_MALE;
    }

    /** The right language counts more than the right sex, and that more than a natural sound; -1 if there is none at all. */
    public static int pick(List<Voice> voices, String language, boolean female) {
        int best = -1;
        int most = -1;
        for (int i = 0; i < voices.size(); i++) {
            Voice voice = voices.get(i);
            int points = (speaks(voice, language) ? 4 : 0) + (voice.female == female ? 2 : 0) + (voice.name.contains("Natural") ? 1 : 0);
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

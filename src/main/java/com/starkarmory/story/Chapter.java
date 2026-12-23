package com.starkarmory.story;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The six jobs VESPER gives, in order. What a player has done early counts when its chapter comes. */
public enum Chapter {
    REACTOR,
    THEFT,
    OUTPOST,
    FACTORY,
    DUEL,
    AUDIT;

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public int bit() {
        return 1 << this.ordinal();
    }

    public int number() {
        return this.ordinal() + 1;
    }

    public Component text(String what) {
        return Component.translatable("story.starkarmory." + this.id() + "." + what);
    }

    /** Whether VESPER can look for a trail. */
    public boolean traceable() {
        return this != REACTOR;
    }
}

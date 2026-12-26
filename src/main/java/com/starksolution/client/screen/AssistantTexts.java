package com.starksolution.client.screen;

import javax.annotation.Nullable;
import com.starksolution.armory.ArmoryEntry;
import com.starksolution.client.armory.ClientArmory;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Words shared by the tablet, the table and the hologram above it. */
public final class AssistantTexts {
    private static final int IDLE = 10;

    private AssistantTexts() {
    }

    public static Component state(ArmoryEntry entry) {
        Component state = Component.translatable("armory.starkarmory.state." + entry.state().name().toLowerCase(Locale.ROOT));
        return entry.friend().isEmpty() ? state : Component.translatable("screen.starkarmory.assistant.lent", state, entry.friend());
    }

    /** Something to read while the screen is open. */
    public static Component idle(int pick) {
        return Component.translatable("assistant.starkarmory.says", ClientArmory.assistant(), Component.translatable("assistant.starkarmory.idle." + (1 + Math.floorMod(pick, IDLE))));
    }

    public static String amount(long energy) {
        return energy >= 1_000_000L
            ? String.format(Locale.ROOT, "%.1fM", energy / 1_000_000.0)
            : energy >= 10_000L ? String.format(Locale.ROOT, "%.1fk", energy / 1000.0) : Long.toString(energy);
    }
}

package com.starksolution.client.armory;

import com.starksolution.assistant.Assistant;
import com.starksolution.armory.ArmoryEntry;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

public final class ClientArmory {
    private static boolean implant;
    @Nullable
    private static UUID last;
    @Nullable
    private static String assistant;
    private static List<ArmoryEntry> suits = List.of();

    private ClientArmory() {
    }

    public static void set(boolean hasImplant, @Nullable UUID lastSuit, String name, List<ArmoryEntry> entries) {
        implant = hasImplant;
        last = lastSuit;
        assistant = name;
        suits = List.copyOf(entries);
    }

    public static boolean implant() {
        return implant;
    }

    /** What the player calls the assistant. */
    public static String assistant() {
        return assistant == null ? Assistant.defaultName() : assistant;
    }

    @Nullable
    public static UUID last() {
        return last;
    }

    public static List<ArmoryEntry> suits() {
        return suits;
    }

    @Nullable
    public static ArmoryEntry find(UUID id) {
        for (ArmoryEntry entry : suits) {
            if (entry.id().equals(id)) {
                return entry;
            }
        }

        return null;
    }

    public static void clear() {
        implant = false;
        last = null;
        assistant = null;
        suits = List.of();
    }
}

package com.starkarmory.client.research;

import com.starkarmory.research.Research;
import com.starkarmory.research.ResearchProject;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public final class ClientResearch {
    private static final Set<ResourceLocation> UNLOCKED = new HashSet<>();

    private ClientResearch() {
    }

    public static void set(Collection<ResourceLocation> unlocked) {
        UNLOCKED.clear();
        UNLOCKED.addAll(unlocked);
    }

    public static boolean isUnlocked(ResearchProject project) {
        return UNLOCKED.contains(project.id());
    }

    public static boolean canResearch(ResearchProject project) {
        return Research.canResearch(UNLOCKED, project);
    }

    public static void clear() {
        UNLOCKED.clear();
    }
}

package com.starksolution.client.ability;

import com.starksolution.ability.Ability;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class AbilityCooldowns {
    private static final Map<ResourceLocation, long[]> COOLDOWNS = new HashMap<>();

    private AbilityCooldowns() {
    }

    public static void set(ResourceLocation ability, int ticks) {
        COOLDOWNS.put(ability, new long[]{now() + ticks, Math.max(1, ticks)});
    }

    public static int ticksLeft(Ability ability) {
        long[] entry = COOLDOWNS.get(ability.id());
        return entry == null ? 0 : (int)Math.max(0L, entry[0] - now());
    }

    public static float fraction(Ability ability, float partialTick) {
        long[] entry = COOLDOWNS.get(ability.id());
        if (entry == null) {
            return 0.0F;
        }

        float left = (float)(entry[0] - now()) - partialTick;
        return left <= 0.0F ? 0.0F : Math.min(1.0F, left / (float)entry[1]);
    }

    public static void clear() {
        COOLDOWNS.clear();
    }

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0L : mc.level.getGameTime();
    }
}

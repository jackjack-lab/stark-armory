package com.starksolution.client.hud;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.energy.SuitPowerHandler;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** The lights of a suit that loses power or finds it again: a few uneven flickers, then dark or steady. */
public final class SuitBlackout {
    private static final int FADE_TICKS = 18;
    private static final Map<Player, Integer> SINCE = new WeakHashMap<>();

    private SuitBlackout() {
    }

    public static void changed(Player player, ChestReactor.Power before, ChestReactor.Power now) {
        if (before != now) {
            SINCE.put(player, player.tickCount);
        }
    }

    /** Whether visor and glowing parts can be seen this instant. */
    public static boolean lit(Entity entity) {
        if (!(entity instanceof Player player)) {
            return true;
        }

        ChestReactor.Power power = StarkPlayerData.get(player).map(data -> data.reactor().power()).orElse(ChestReactor.Power.ON);
        int age = player.tickCount - SINCE.getOrDefault(player, -1000);
        return switch (power) {
            case ON -> true;
            case OFF -> age < FADE_TICKS && flicker(age, 0.75F - (float)age / FADE_TICKS * 0.6F);
            case BOOTING -> age > 8 && flicker(age, (float)age / SuitPowerHandler.BOOT_TICKS);
        };
    }

    private static boolean flicker(int age, float chance) {
        int noise = age * 1103515245 + 12345;
        return ((noise >>> 12) & 255) / 255.0F < chance;
    }
}

package com.starksolution.data;

import com.starksolution.StarkSolution;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;

public final class PlayerDataEvents {
    private PlayerDataEvents() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(StarkPlayerData.class);
    }

    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            StarkPlayerData.Provider provider = new StarkPlayerData.Provider();
            event.addCapability(StarkSolution.id("player_data"), provider);
            event.addListener(provider::invalidate);
        }
    }

    public static void clone(Clone event) {
        Player original = event.getOriginal();
        original.reviveCaps();
        StarkPlayerData.get(original).ifPresent(old -> StarkPlayerData.get(event.getEntity()).ifPresent(copy -> copy.copyFrom(old, event.isWasDeath())));
        original.invalidateCaps();
    }
}

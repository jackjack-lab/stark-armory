package com.starksolution.gametest;

import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** The world of the tests is thrown away: writing all of it down at the end only takes time. */
@EventBusSubscriber(modid = "starkarmory")
public final class TestWorld {
    private TestWorld() {
    }

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        if (event.getServer() instanceof net.minecraft.gametest.framework.GameTestServer) {
            event.getServer().getAllLevels().forEach(level -> level.noSave = true);
        }
    }
}

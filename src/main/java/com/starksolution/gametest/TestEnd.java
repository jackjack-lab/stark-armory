package com.starksolution.gametest;

import java.lang.reflect.Field;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.MultipleTestTracker;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.apache.logging.log4j.LogManager;

/** The world of the tests is thrown away: writing it to disk took longer than the tests, and more memory than there is. */
@EventBusSubscriber(modid = "starkarmory")
public final class TestEnd {
    private TestEnd() {
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) throws ReflectiveOperationException {
        if (event.getServer() instanceof GameTestServer) {
            Field field = GameTestServer.class.getDeclaredField("testTracker");
            field.setAccessible(true);
            MultipleTestTracker tracker = (MultipleTestTracker) field.get(event.getServer());
            int failed = tracker == null ? 1 : tracker.getFailedRequiredCount();
            LogManager.shutdown();
            Runtime.getRuntime().halt(Math.min(failed, 100));
        }
    }
}

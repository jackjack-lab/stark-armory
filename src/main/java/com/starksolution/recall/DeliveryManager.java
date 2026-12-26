package com.starksolution.recall;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class DeliveryManager {
    private static final List<Delivery> ACTIVE = new ArrayList<>();

    private DeliveryManager() {
    }

    public static void start(Delivery delivery) {
        ACTIVE.add(delivery);
    }

    public static void tick() {
        for (Delivery delivery : List.copyOf(ACTIVE)) {
            delivery.tick();
        }

        ACTIVE.removeIf(Delivery::isDone);
    }

    public static boolean isBusy(@Nullable UUID recordId) {
        return find(d -> recordId != null && recordId.equals(d.recordId())) != null;
    }

    @Nullable
    public static Delivery find(Predicate<Delivery> filter) {
        for (Delivery delivery : ACTIVE) {
            if (!delivery.isDone() && filter.test(delivery)) {
                return delivery;
            }
        }

        return null;
    }

    public static void entityGone(Entity entity) {
        for (Delivery delivery : List.copyOf(ACTIVE)) {
            if (!delivery.isDone() && delivery.involves(entity)) {
                delivery.finishNow();
            }
        }

        ACTIVE.removeIf(Delivery::isDone);
    }

    public static void finishAll() {
        for (Delivery delivery : List.copyOf(ACTIVE)) {
            if (!delivery.isDone()) {
                delivery.finishNow();
            }
        }

        ACTIVE.clear();
    }
}

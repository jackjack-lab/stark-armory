package com.starksolution.recall;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public abstract class Delivery {
    protected final ServerLevel level;
    @Nullable
    protected final UUID recordId;
    protected int age;
    private boolean done;

    protected Delivery(ServerLevel level, @Nullable UUID recordId) {
        this.level = level;
        this.recordId = recordId;
    }

    @Nullable
    public UUID recordId() {
        return this.recordId;
    }

    public boolean isDone() {
        return this.done;
    }

    protected void finish() {
        this.done = true;
    }

    public final void tick() {
        if (!this.done) {
            this.age++;
            this.update();
        }
    }

    protected abstract void update();

    public abstract void finishNow();

    public abstract boolean involves(Entity var1);
}

package com.starkarmory.ability;

import com.starkarmory.entity.SuitShellEntity;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class Allegiance {
    private Allegiance() {
    }

    @Nullable
    public static UUID side(@Nullable Entity entity) {
        if (entity instanceof Player player) {
            return player.getUUID();
        } else if (entity instanceof SuitShellEntity shell) {
            return shell.ownerId();
        } else {
            return entity instanceof OwnableEntity pet ? pet.getOwnerUUID() : null;
        }
    }

    @Nullable
    public static Player controller(@Nullable Entity entity) {
        if (entity instanceof Player player) {
            return player;
        } else {
            UUID side = side(entity);
            return side == null ? null : entity.level().getPlayerByUUID(side);
        }
    }

    public static boolean allies(@Nullable Entity a, @Nullable Entity b) {
        UUID side = side(a);
        return side != null && side.equals(side(b));
    }
}

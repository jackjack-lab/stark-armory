package com.starksolution.ability;

import com.starksolution.entity.SuitShellEntity;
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
            return shell.leaderId();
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
        return side != null && side.equals(side(b)) || lent(a, b) || lent(b, a);
    }

    /** A suit sent to a friend still knows its owner. */
    private static boolean lent(@Nullable Entity suit, @Nullable Entity other) {
        UUID owner = suit instanceof SuitShellEntity shell ? shell.ownerId() : null;
        return owner != null && (owner.equals(side(other)) || other instanceof SuitShellEntity shell && owner.equals(shell.ownerId()));
    }
}

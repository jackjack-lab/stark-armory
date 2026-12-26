package com.starksolution.protocol;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.recall.RecallFx;
import com.starksolution.suit.SuitDefinition;
import java.util.Locale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class SentryOrders {
    private static final double REACH = 160.0;

    private SentryOrders() {
    }

    public static void give(ServerPlayer player, SentryOrders.Order order) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        ServerLevel level = player.serverLevel();
        int count = 0;

        for (ArmoryRecord record : data.owned(player.getUUID())) {
            if (record.state() == ArmoryState.SHELL
                && record.lentTo() == null
                && record.holder() != null
                && record.dimension().equals(level.dimension())
                && level.getEntity(record.holder()) instanceof SuitShellEntity shell
                && shell.isAlive()) {
                SuitDefinition suit = shell.suit();
                ShellMode mode = shell.mode();
                boolean idle = mode == ShellMode.STANDING || mode == ShellMode.OPEN || mode.fights();
                if (suit != null && suit.sentry() && idle && !shell.isVehicle() && !(shell.distanceTo(player) > 160.0)) {
                    switch (order) {
                        case FOLLOW:
                            shell.follow();
                            break;
                        case GUARD:
                            shell.guard(player.position().add(ring(count + 1)));
                    }

                    count++;
                }
            }
        }

        if (count == 0) {
            RecallFx.say(player, "message.starkarmory.no_sentries");
        } else {
            RecallFx.say(player, "message.starkarmory.order_" + order.name().toLowerCase(Locale.ROOT), count);
        }
    }

    /** Around the player, never on the spot where the player stands: the first index is 1. */
    private static Vec3 ring(int index) {
double angle = index * 2.4;
        double radius = 2.0 + index * 0.4;
        return new Vec3(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
    }

    public enum Order {
        FOLLOW,
        GUARD;
    }
}

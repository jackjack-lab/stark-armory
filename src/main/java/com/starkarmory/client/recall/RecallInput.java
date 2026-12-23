package com.starkarmory.client.recall;

import com.starkarmory.energy.ChestReactor;
import com.starkarmory.suit.NanoReactors;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.armory.SuitIds;
import com.starkarmory.client.hud.HudMessages;
import com.starkarmory.client.input.SuitKeys;
import com.starkarmory.client.protocol.ProtocolScreens;
import com.starkarmory.client.protocol.RemoteView;
import com.starkarmory.client.screen.SuitWheelScreen;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.RecallActionPacket;
import com.starkarmory.suit.SuitAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class RecallInput {
    private static final int HOLD_TICKS = 5;
    private static final int CLEAN_SLATE_TICKS = 60;
    private static int recallTicks = -1;
    private static boolean shiftAtPress;

    private RecallInput() {
    }

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player != null) {
            while (SuitKeys.LEAVE_SUIT.consumeClick()) {
                if (RemoteView.active()) {
                    ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.STOP_PILOT));
                } else if (SuitCapabilities.wornSuit(player) != null || SuitAccess.drivenMech(player) != null) {
                    ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.LEAVE));
                }
            }

            boolean clicked = false;

            while (SuitKeys.RECALL.consumeClick()) {
                clicked = true;
            }

            boolean down = SuitKeys.RECALL.isDown();
            if (recallTicks < 0) {
                if (!clicked && !down) {
                    return;
                }

                recallTicks = 0;
                shiftAtPress = player.isShiftKeyDown();
            }

            if (!down) {
                if (recallTicks < 5) {
                    tap(player);
                }

                recallTicks = -1;
            } else {
                recallTicks++;
                if (shiftAtPress) {
                    if (recallTicks == 5) {
                        HudMessages.add(Component.translatable("hud.starkarmory.clean_slate_hold"), true);
                    }

                    if (recallTicks == 60 && mc.screen == null) {
                        ProtocolScreens.confirmCleanSlate(null);
                    }
                } else {
                    if (recallTicks == 5 && mc.screen == null) {
                        openWheel(mc, player);
                    }
                }
            }
        }
    }

    private static void tap(LocalPlayer player) {
        if (!shiftAtPress) {
            ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.CALL_LAST));
        } else {
            Player ally = allyInSight(player);
            ChestReactor reactor = NanoReactors.reactor(player);
            if (ally == null && reactor != null && reactor.nano() != null) {
                ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.REMOVE_REACTOR));
            } else if (ally == null) {
                HudMessages.add(Component.translatable("hud.starkarmory.no_ally_in_sight"), false);
            } else {
                ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.CALL_ALLY, null, ally.getId()));
            }
        }
    }

    private static void openWheel(Minecraft mc, LocalPlayer player) {
        SuitWheelScreen screen = SuitWheelScreen.create(SuitIds.wornWhole(player), SuitCapabilities.wornSuit(player), SuitAccess.drivenMech(player) != null);
        if (screen == null) {
            HudMessages.add(Component.translatable("hud.starkarmory.no_registered_suits"), false);
        } else {
            mc.setScreen(screen);
        }
    }

    @Nullable
    private static Player allyInSight(LocalPlayer player) {
        double range = 32.0;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        HitResult block = player.pick(range, 1.0F, false);
        if (block.getType() != Type.MISS) {
            end = block.getLocation();
        }

        AABB area = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
            player, eye, end, area, entity -> entity instanceof Player other && other != player && !other.isSpectator() && other.isAlive(), range * range
        );
        return (hit == null ? null : hit.getEntity()) instanceof Player ally ? ally : null;
    }

    public static void clear() {
        recallTicks = -1;
    }
}

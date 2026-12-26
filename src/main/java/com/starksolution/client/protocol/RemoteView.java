package com.starksolution.client.protocol;

import net.minecraft.world.phys.Vec3;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.RemoteControlPacket;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.jetbrains.annotations.Nullable;

public final class RemoteView {
    private static final int LOST_AFTER = 200;
    private static int shellId = -1;
    private static int missing;
    @Nullable
    private static Vec3 body;

    private RemoteView() {
    }

    /** Where the player looks from: the piloted suit, or the player. */
    public static Entity eyes(LocalPlayer player) {
        SuitShellEntity shell = shell(Minecraft.getInstance());
        return shell == null ? player : shell;
    }

    public static boolean active() {
        return shellId >= 0;
    }

    public static void view(int id) {
        shellId = id;
        missing = 0;
        Minecraft mc = Minecraft.getInstance();
        if (id < 0 && mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
    }

    @Nullable
    private static SuitShellEntity shell(Minecraft mc) {
        if (shellId >= 0 && mc.level != null) {
            return mc.level.getEntity(shellId) instanceof SuitShellEntity shell && shell.isAlive() ? shell : null;
        } else {
            return null;
        }
    }

    /** The body stays where it was left while the ground under it is not loaded: it would fall out of the world. */
    private static void holdBody(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            body = null;
            return;
        }

        Vec3 at = mc.player.position();
        if (body == null || body.distanceToSqr(at) > 4.0) {
            body = active() ? at : null;
        }

        if (body == null) {
            return;
        }

        if (mc.level.getChunkSource().hasChunk(Mth.floor(body.x) >> 4, Mth.floor(body.z) >> 4)) {
            body = active() ? at : null;
        } else {
            mc.player.setPos(body);
            mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.fallDistance = 0.0F;
        }
    }

    public static void tick(Minecraft mc) {
        holdBody(mc);
        if (active() && mc.player != null) {
            Entity known = mc.level == null ? null : mc.level.getEntity(shellId);
            if (known == null || known.isAlive() && !known.isRemoved()) {
                SuitShellEntity shell = shell(mc);
                if (shell == null) {
                    if (++missing > LOST_AFTER) {
                        view(-1);
                    }
                } else {
                    missing = 0;
                    if (mc.getCameraEntity() != shell) {
                        mc.setCameraEntity(shell);
                    }
                }
            } else {
                view(-1);
            }
        }
    }

    private static void send(Minecraft mc, float forward, float strafe, boolean up, boolean down) {
        boolean fire = mc.options.keyAttack.isDown() && mc.screen == null;
        ModNetwork.sendToServer(new RemoteControlPacket(forward, strafe, up, down, fire, mc.player.getYRot(), mc.player.getXRot()));
    }

    public static void steer(MovementInputUpdateEvent event) {
        if (active() && event.getEntity() instanceof LocalPlayer player) {
            Input var4 = event.getInput();
            Minecraft mc = Minecraft.getInstance();
            send(mc, var4.forwardImpulse, var4.leftImpulse, var4.jumping, var4.shiftKeyDown);
            var4.forwardImpulse = 0.0F;
            var4.leftImpulse = 0.0F;
            var4.up = var4.down = var4.left = var4.right = false;
            var4.jumping = false;
            var4.shiftKeyDown = false;
        }
    }

    public static void angles(ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (active() && player != null) {
            float partial = (float)event.getPartialTick();
            event.setYaw(player.getViewYRot(partial));
            event.setPitch(player.getViewXRot(partial));
        }
    }

    public static void blockClicks(InteractionKeyMappingTriggered event) {
        if (active()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        SuitShellEntity shell = shell(mc);
        if (shell != null && mc.player != null && !mc.options.hideGui) {
            SuitDefinition suit = shell.suit();
            Component name = suit == null ? Component.empty() : Component.translatable(suit.translationKey());
            int distance = Mth.floor(shell.distanceTo(mc.player));
            int health = Math.round(100.0F * shell.getHealth() / Math.max(1.0F, shell.getMaxHealth()));
            Component line = Component.translatable("hud.starkarmory.remote_status", name, shell.energyPercent(), health, distance);
            graphics.drawCenteredString(mc.font, Component.translatable("hud.starkarmory.remote_title"), width / 2, 6, -8395521);
            graphics.drawCenteredString(mc.font, line, width / 2, 18, -2033409);
            graphics.drawCenteredString(mc.font, Component.translatable("hud.starkarmory.remote_hint"), width / 2, 30, -1593835521);
        }
    }

    public static void reset() {
        shellId = -1;
        missing = 0;
    }
}

package com.starksolution.client.flight;

import com.starksolution.flight.FlightControl;
import com.starksolution.client.hud.HudMessages;
import com.starksolution.client.protocol.RemoteView;
import com.starksolution.flight.Attitude;
import com.starksolution.network.FlightInputPacket;
import com.starksolution.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * Flight without an up and a down. The orientation is a quaternion that only turns around the axes of the pilot;
 * the vanilla angles are read from it, so everything that follows the gaze keeps working.
 */
public final class FreeFlight {
    public static final int EXIT_TICKS = FlightControl.LEVEL_TICKS;
    /** What vanilla makes of a mouse step. */
    private static final double MOUSE = 0.15;
    private static final float YAW_RATE = 3.2F;
    /** Degrees per tick the nose turns lying on a side. */
    private static final float BANK_RATE = 1.6F;
    /** The same with A and D in assisted flight. */
    private static final float TURN_RATE = 2.4F;
    private static boolean active;
    private static Quaternionf view = new Quaternionf();
    private static float bank;
    private static float exitBank;
    private static float exitLeft;
    private static float yawing;
    private static boolean told;

    private FreeFlight() {
    }

    public static boolean active() {
        return active;
    }

    /** Free, or on the way back to level. */
    public static boolean turned() {
        return active || exitLeft > 0.0F;
    }

    public static float bank() {
        return bank;
    }

    public static void toggle(LocalPlayer player) {
        if (active) {
            leave();
        } else if (LocalFlightController.suitFlightActive(player) && !LocalFlightController.cruising()) {
            HudMessages.add(Component.translatable("hud.starkarmory.free_flight.slow"), true);
        } else if (LocalFlightController.suitFlightActive(player) && !RemoteView.active()) {
            active = true;
            exitLeft = 0.0F;
            yawing = 0.0F;
            view = new Attitude(player.getYRot(), player.getXRot(), bank).view();
            HudMessages.add(Component.translatable("hud.starkarmory.free_flight.on"), false);
        }
    }

    private static void leave() {
        active = false;
        exitBank = bank;
        exitLeft = EXIT_TICKS;
        HudMessages.add(Component.translatable("hud.starkarmory.free_flight.off"), false);
    }

    /** The mouse: up and down is pitch, left and right is roll. True when vanilla must not turn the head. */
    public static boolean steer(LocalPlayer player, double x, double y) {
        if (!active || RemoteView.active()) {
            return false;
        }

        view.rotateZ((float)(x * MOUSE) * Mth.DEG_TO_RAD).rotateX((float)(y * MOUSE) * Mth.DEG_TO_RAD).normalize();
        apply(player);
        return true;
    }

    /** Once per frame, with the ticks gone by since the last one. */
    public static void frame(Minecraft mc, float ticks) {
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) {
            return;
        }

        if (active) {
            float wanted = mc.screen == null ? player.input.leftImpulse : 0.0F;
            yawing += (wanted - yawing) * Math.min(1.0F, ticks * 0.35F);
            view.rotateY(yawing * YAW_RATE * ticks * Mth.DEG_TO_RAD).normalize();
            // Lying on a side pulls the nose that way, like a wing does.
            view.premul(new Quaternionf().rotateY(-Mth.sin(bank * Mth.DEG_TO_RAD) * BANK_RATE * ticks * Mth.DEG_TO_RAD)).normalize();
            apply(player);
            return;
        }

        float turn = mc.screen == null && LocalFlightController.cruising() && !RemoteView.active() ? player.input.leftImpulse : 0.0F;
        yawing += (turn - yawing) * Math.min(1.0F, ticks * 0.2F);
        if (Math.abs(yawing) > 0.01F && LocalFlightController.cruising()) {
            float yaw = -yawing * TURN_RATE * ticks;
            player.setYRot(player.getYRot() + yaw);
            player.yRotO += yaw;
        }

        if (exitLeft > 0.0F) {
            exitLeft = Math.max(0.0F, exitLeft - ticks);
            float t = exitLeft / EXIT_TICKS;
            bank = exitBank * t * t * (3.0F - 2.0F * t);
        }
    }

    private static void apply(LocalPlayer player) {
        Attitude now = Attitude.of(view);
        bank = now.bank();
        // The same turn, counted from where the head was: nothing that follows the yaw sees a jump of a whole circle.
        float yaw = player.getYRot() + Mth.wrapDegrees(now.yaw() - player.getYRot());
        player.setYRot(yaw);
        player.setXRot(now.pitch());
        player.yRotO = yaw;
        player.xRotO = now.pitch();
        player.yHeadRot = player.yHeadRotO = yaw;
        player.yBodyRot = player.yBodyRotO = yaw;
        player.yBob = player.yBobO = yaw;
        player.xBob = player.xBobO = now.pitch();
    }

    public static Attitude attitude(float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        return active || player == null ? Attitude.of(view) : new Attitude(player.getViewYRot(partialTick), player.getViewXRot(partialTick), bank);
    }

    public static void tick(LocalPlayer player) {
        if (active && !(LocalFlightController.suitFlightActive(player) && LocalFlightController.cruising())) {
            leave();
        }

        if (turned() || told) {
            told = turned();
            ModNetwork.sendToServer(new FlightInputPacket(active, turned() ? bank : 0.0F));
        }
    }

    public static void reset() {
        active = false;
        told = false;
        exitLeft = 0.0F;
        bank = 0.0F;
    }
}

package com.starksolution.client.fx;

import com.starksolution.config.ClientConfig;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;

/** What the settings allow of the extra effects, and whether a shader pack is drawing the world. */
public final class Fx {
    private static final double RANGE_SQR = 64.0 * 64.0;
    private static Method shaderCheck;
    private static Object irisApi;
    private static boolean looked;
    private static boolean shaders;
    private static long checkedAt = -1L;

    private Fx() {
    }

    /** That group of effects is on, and the game shows particles at all. */
    public static boolean on(BooleanValue group) {
        return group.get() && Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL;
    }

    /** That group is on and the point is close enough to the camera to be worth it. */
    public static boolean on(BooleanValue group, Vec3 at) {
        return on(group) && Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(at) <= RANGE_SQR;
    }

    /** Fewer particles: asked for, or chosen for servers with other players. */
    public static boolean reduced() {
        Minecraft mc = Minecraft.getInstance();
        if (ClientConfig.REDUCED_PARTICLES.get() || mc.options.particles().get() == ParticleStatus.DECREASED) {
            return true;
        }

        return ClientConfig.REDUCE_IN_MULTIPLAYER.get() && mc.level != null && mc.level.players().size() > 1;
    }

    /** How many of a count, with fewer particles. */
    public static int count(int full) {
        return reduced() ? Math.max(1, full / 3) : full;
    }

    /** Whether a shader pack is in use, asked once a second to Oculus or Iris if there is one. */
    public static boolean shaders() {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level == null ? 0L : mc.level.getGameTime() / 20L;
        if (now == checkedAt) {
            return shaders;
        }

        checkedAt = now;
        if (!looked) {
            looked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                shaderCheck = api.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError missing) {
                shaderCheck = null;
            }
        }

        try {
            shaders = shaderCheck != null && (Boolean)shaderCheck.invoke(irisApi);
        } catch (ReflectiveOperationException | RuntimeException failed) {
            shaderCheck = null;
            shaders = false;
        }

        return shaders;
    }
}

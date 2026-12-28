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
    private static Method shadowCheck;
    private static Method packName;
    private static Method currentPack;
    private static String solidFor;
    private static boolean solid;
    private static Object irisApi;
    private static boolean looked;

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

    /** Whether a shader pack is in use, asked to Oculus or Iris every time: packs are turned on and off while playing. */
    public static boolean shaders() {
        return ask(0);
    }

    /** Whether the pack is drawing its shadows right now: nothing that glows should be drawn there. */
    public static boolean shadowPass() {
        return ask(1);
    }

    /** A glow: added light, or, with packs that would draw added light as it is (black included), a see-through bright layer. */
    public static net.minecraft.client.renderer.RenderType glow(net.minecraft.resources.ResourceLocation texture) {
        return glowDrawnSolid() ? net.minecraft.client.renderer.RenderType.entityTranslucentEmissive(texture) : net.minecraft.client.renderer.RenderType.eyes(texture);
    }

    /**
     * Whether the pack draws glowing things like the eyes of a spider without blending them (Photon): added light would
     * come out as solid quads. Read from the pack's own directives, again when the pack or the world changes.
     */
    public static boolean glowDrawnSolid() {
        if (!shaders()) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        String world = mc.level == null ? "" : mc.level.dimension().location().toString();
        try {
            if (packName == null) {
                Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
                packName = iris.getMethod("getCurrentPackName");
                currentPack = iris.getMethod("getCurrentPack");
            }

            String key = packName.invoke(null) + "|" + world;
            if (key.equals(solidFor)) {
                return solid;
            }

            solidFor = key;
            solid = false;
            java.util.Optional<?> pack = (java.util.Optional<?>)currentPack.invoke(null);
            if (pack.isEmpty() || mc.level == null) {
                return false;
            }

            Class<?> id = Class.forName("net.irisshaders.iris.shaderpack.materialmap.NamespacedId");
            Object dimension = id.getConstructor(String.class, String.class)
                .newInstance(mc.level.dimension().location().getNamespace(), mc.level.dimension().location().getPath());
            Object programs = pack.get().getClass().getMethod("getProgramSet", id).invoke(pack.get(), dimension);
            java.util.Optional<?> eyes = (java.util.Optional<?>)programs.getClass().getMethod("getGbuffersEntityEyes").invoke(programs);
            if (eyes.isPresent()) {
                Object directives = eyes.get().getClass().getMethod("getDirectives").invoke(eyes.get());
                java.util.Optional<?> blend = (java.util.Optional<?>)directives.getClass().getMethod("getBlendModeOverride").invoke(directives);
                Object off = Class.forName("net.irisshaders.iris.gl.blending.BlendModeOverride").getField("OFF").get(null);
                solid = blend.isPresent() && blend.get() == off;
            }

            com.mojang.logging.LogUtils.getLogger().info("Shader pack {} draws glowing things {}", packName.invoke(null), solid ? "solid" : "blended");
            return solid;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return solid;
        }
    }

    private static boolean ask(int which) {
        if (!looked) {
            looked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                shaderCheck = api.getMethod("isShaderPackInUse");
                shadowCheck = api.getMethod("isRenderingShadowPass");
            } catch (ReflectiveOperationException | LinkageError missing) {
                shaderCheck = null;
                shadowCheck = null;
            }
        }

        Method check = which == 0 ? shaderCheck : shadowCheck;
        if (check == null) {
            return false;
        }

        try {
            return (Boolean)check.invoke(irisApi);
        } catch (ReflectiveOperationException | RuntimeException failed) {
            shaderCheck = null;
            shadowCheck = null;
            return false;
        }
    }
}

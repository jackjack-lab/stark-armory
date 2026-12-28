package com.starksolution.client.plume;

import com.starksolution.StarkSolution;
import java.lang.reflect.Method;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * /starkarmory plume, while developing: the jets of one's own suit stay in the chosen state, and the screen with the
 * sliders opens. While it is open the camera goes round the jet, as far and as high as the sliders say.
 */
@EventBusSubscriber(modid = StarkSolution.MOD_ID, value = Dist.CLIENT)
public final class PlumeTuner {
    private static boolean locked;
    private static String state = PlumeLibrary.TURBO;
    static float orbit = 90.0F;
    static float distance = 3.5F;
    static float height = -0.6F;
    private static Method place;
    private static Method turn;

    private PlumeTuner() {
    }

    /** "off" lets the jets go back to the flight; anything else locks them and opens the sliders. */
    public static void open(String wanted) {
        Minecraft mc = Minecraft.getInstance();
        if ("off".equals(wanted)) {
            locked = false;
            if (mc.screen instanceof PlumeScreen) {
                mc.setScreen(null);
            }

            return;
        }

        locked = true;
        state = PlumeLibrary.STATES.contains(wanted) ? wanted : PlumeLibrary.TURBO;
        if (mc.options.getCameraType().isFirstPerson()) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }

        mc.setScreen(new PlumeScreen());
    }

    /** For the checks with pictures: the jets held in a state without the sliders; null lets them go. */
    public static void hold(@Nullable String held) {
        locked = held != null;
        state = held == null ? PlumeLibrary.TURBO : held;
    }

    /** The state the jets of that entity are held in, or null. */
    @Nullable
    public static String lockedState(Entity entity) {
        return locked && entity == Minecraft.getInstance().player ? state : null;
    }

    public static String state() {
        return state;
    }

    /** With the sliders open, the camera goes round the jet of the right boot, from the side at 90 degrees. */
    @SubscribeEvent
    public static void aim(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (!locked || !(mc.screen instanceof PlumeScreen) || player == null || mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        float partial = (float)event.getPartialTick();
        float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        double angle = Math.toRadians(yaw + orbit);
        Vec3 target = player.getPosition(partial).add(0.0, height, 0.0);
        Vec3 eye = target.add(-Math.sin(angle) * distance, 0.6, Math.cos(angle) * distance);
        Vec3 way = target.subtract(eye);
        float lookYaw = (float)Math.toDegrees(Math.atan2(-way.x, way.z));
        float lookPitch = (float)Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance()));
        try {
            if (place == null || turn == null) {
                // Found by what they take: outside of development they have other names.
                place = Arrays.stream(Camera.class.getDeclaredMethods())
                    .filter(method -> Arrays.equals(method.getParameterTypes(), new Class<?>[]{Vec3.class}))
                    .findFirst().orElseThrow();
                turn = Arrays.stream(Camera.class.getDeclaredMethods())
                    .filter(method -> Arrays.equals(method.getParameterTypes(), new Class<?>[]{float.class, float.class}))
                    .filter(method -> !method.getName().equals("setAnglesInternal"))
                    .findFirst().orElseThrow();
                place.setAccessible(true);
                turn.setAccessible(true);
            }

            place.invoke(event.getCamera(), eye);
            turn.invoke(event.getCamera(), lookYaw, lookPitch);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return;
        }

        event.setYaw(lookYaw);
        event.setPitch(lookPitch);
        event.setRoll(0.0F);
    }
}

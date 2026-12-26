package com.starksolution.client.render;

import com.starksolution.recall.SuitPiece;
import com.mojang.blaze3d.platform.NativeImage;
import com.starksolution.StarkSolution;
import com.starksolution.recall.NanoTiming;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Cuts the masks of the nanotech front out of the pregenerated arrival maps: bright edge, dark raw layer, final plates. The weapons have a lattice of pale cubes instead of the edge.
 * Plain textures, no shaders. A fixed number of them is recycled, so memory stays the same whoever suits up.
 */
public final class NanoFront {
    public static final int FORM_STEPS = 24;
    public static final int MELT_STEPS = 16;
    public static final int HELMET_STEPS = 16;
    private static final ResourceLocation WEAPON_MAP = StarkSolution.id("textures/nano/weapons_front.png");
    private static final ResourceLocation PLATE_MAP = StarkSolution.id("textures/nano/plate_front.png");
    private static final int SLOTS = 32;
    private static final float EDGE = 0.018F;
    private static final float RAW = 0.10F;
    /** Behind the front of a weapon the cubes are few, then they close up. */
    private static final float LATTICE = 0.075F;
    /** ABGR: white, two greys, pale blue. */
    private static final int[] CUBES = {0xFBF8F4, 0xDFD9D3, 0xBFB6AE, 0xF2D6B6};
    private static final Map<ResourceLocation, Pixels> PIXELS = new HashMap<>();
    private static final LinkedHashMap<Key, Integer> CUTS = new LinkedHashMap<>(SLOTS, 0.75F, true);

    /** Which way the front goes. HELMET is the last stretch of FORM in finer steps, walked up and down. */
    public enum Way {
        FORM,
        MELT,
        HELMET;

        float front(int step) {
            return switch (this) {
                case FORM -> (step + 1) / (float)FORM_STEPS * NanoTiming.FORM_REACH;
                case MELT -> (step + 1) / (float)MELT_STEPS * NanoTiming.MELT_REACH;
                case HELMET -> Mth.lerp((step + 1) / (float)(HELMET_STEPS + 1), NanoTiming.start(SuitPiece.HELMET), NanoTiming.FORM_REACH);
            };
        }
    }

    private record Key(ResourceLocation base, int step, Way way, boolean glow) {
    }

    /** ABGR, the way NativeImage stores it. */
    private record Pixels(int width, int height, int[] data) {
    }

    private NanoFront() {
    }

    public static ResourceLocation suit(ResourceLocation base, int step, Way way, boolean glow, int glowRgb) {
        ResourceLocation map = base.withPath(path -> path.replace("textures/armor/", "textures/nano/").replace(".png", "_front.png"));
        return cut(base, map, step, way, glow, glowRgb);
    }

    public static ResourceLocation weapon(ResourceLocation base, int step, boolean melt) {
        return cut(base, WEAPON_MAP, step, melt ? Way.MELT : Way.FORM, false, 0xFFE6A0);
    }

    /** Plates of the shapes that are built from plain boxes. */
    public static ResourceLocation plate(ResourceLocation base, int step, boolean melt) {
        return cut(base, PLATE_MAP, step, melt ? Way.MELT : Way.FORM, false, 0xFFE6A0);
    }

    public static void clear() {
        PIXELS.clear();
        CUTS.clear();
    }

    private static ResourceLocation cut(ResourceLocation base, ResourceLocation map, int step, Way way, boolean glow, int glowRgb) {
        Key key = new Key(base, step, way, glow);
        Integer slot = CUTS.get(key);
        if (slot == null) {
            if (CUTS.size() < SLOTS) {
                slot = CUTS.size();
            } else {
                Key oldest = CUTS.keySet().iterator().next();
                slot = CUTS.remove(oldest);
            }

            CUTS.put(key, slot);
            TextureManager textures = Minecraft.getInstance().getTextureManager();
            textures.register(name(slot), new DynamicTexture(compose(base, map, step, way, glow, glowRgb)));
        }

        return name(slot);
    }

    private static ResourceLocation name(int slot) {
        return StarkSolution.id("nano/cut_" + slot);
    }

    private static NativeImage compose(ResourceLocation base, ResourceLocation map, int step, Way way, boolean glow, int glowRgb) {
        boolean melt = way == Way.MELT;
        boolean weapon = map == WEAPON_MAP || map == PLATE_MAP;
        Pixels skin = pixels(base);
        Pixels order = pixels(map);
        Pixels mask = glow ? pixels(new ResourceLocation(base.getNamespace(), base.getPath().replace(".png", "_glowmask.png"))) : null;
        if (skin == null || order == null) {
            return new NativeImage(1, 1, true);
        }

        NativeImage out = new NativeImage(skin.width, skin.height, true);
        float front = way.front(step);
        float rawBand = way == Way.HELMET ? RAW * 0.5F : RAW;
        int bright = 0xFF000000 | lift(glowRgb & 0xFF) << 16 | lift(glowRgb >> 8 & 0xFF) << 8 | lift(glowRgb >> 16 & 0xFF);
        float liquid = Math.min(1.0F, front * 3.5F);

        for (int y = 0; y < skin.height; y++) {
            for (int x = 0; x < skin.width; x++) {
                int color = skin.data[y * skin.width + x];
                int when = order.data[y * order.height / skin.height * order.width + x * order.width / skin.width];
                if (color >>> 24 < 26 || when >>> 24 == 0) {
                    continue;
                }

                float arrival = ((melt ? when >> 8 & 0xFF : when & 0xFF) - 1) / 253.0F;
                float past = melt ? arrival - front : front - arrival;
                if (past < 0.0F) {
                    continue;
                }

                int result;
                if (weapon && past < LATTICE) {
                    int cube = hash(x, y);
                    boolean there = ((x + y & 1) == 0 ? 0.35F : -0.25F) + past / LATTICE > (cube & 0xFF) / 255.0F;
                    result = there ? 0xFF000000 | CUBES[cube >> 11 & 3] : 0;
                } else if (past < EDGE) {
                    result = bright;
                } else if (glow) {
                    result = lit(mask, skin, x, y) && (melt || past >= rawBand) ? color | 0xFF000000 : 0;
                } else if (melt) {
                    result = mix(color, raw(color, when >> 16 & 0xFF), liquid);
                } else {
                    result = past < rawBand ? raw(color, when >> 16 & 0xFF) : color | 0xFF000000;
                }

                out.setPixelRGBA(x, y, result);
            }
        }

        return out;
    }

    private static boolean lit(@Nullable Pixels mask, Pixels skin, int x, int y) {
        return mask != null && mask.data[y * mask.height / skin.height * mask.width + x * mask.width / skin.width] >>> 24 > 0;
    }

    private static int hash(int x, int y) {
        int n = x * 73856093 ^ y * 19349663;
        n = (n ^ n >>> 13) * 1274126177;
        return n ^ n >>> 16;
    }

    private static int lift(int channel) {
        return channel + (255 - channel) * 6 / 10;
    }

    /** Bare nanites: dark metal, each cell with its own shade, a hint of the plate that is coming. */
    private static int raw(int color, int shade) {
        int light = ((color & 0xFF) * 3 + (color >> 8 & 0xFF) * 6 + (color >> 16 & 0xFF)) / 10;
        int grey = 14 + shade / 7 + light / 8;
        return 0xFF000000 | Math.min(255, grey + 12) << 16 | Math.min(255, grey + 3) << 8 | grey;
    }

    private static int mix(int a, int b, float share) {
        int out = 0xFF000000;

        for (int shift = 0; shift <= 16; shift += 8) {
            out |= Math.round(Mth.lerp(share, a >> shift & 0xFF, b >> shift & 0xFF)) << shift;
        }

        return out;
    }

    @Nullable
    private static Pixels pixels(ResourceLocation at) {
        return PIXELS.computeIfAbsent(at, NanoFront::read);
    }

    @Nullable
    private static Pixels read(ResourceLocation at) {
        Resource resource = Minecraft.getInstance().getResourceManager().getResource(at).orElse(null);
        if (resource == null) {
            return null;
        }

        try (InputStream in = resource.open(); NativeImage image = NativeImage.read(in)) {
            return new Pixels(image.getWidth(), image.getHeight(), image.getPixelsRGBA());
        } catch (IOException e) {
            StarkSolution.LOGGER.warn("Cannot read {}", at, e);
            return null;
        }
    }
}

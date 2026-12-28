package com.starksolution.client.plume;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * How the jets are drawn with a shader pack: only on top of the game's own shaders (shaders of our own come out black or
 * not at all under a pack). Never writing depth, never culled, with smooth textures: light, not a surface.
 */
public final class PlumeRenderTypes extends RenderType {
    private static final Map<ResourceLocation, RenderType> GLOW = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> HAZE = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> HAZE_ADDED = new HashMap<>();

    private PlumeRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** Core, disks and nozzle: added to what is behind, like the eyes of a spider; black is nothing. */
    public static RenderType glow(ResourceLocation texture) {
        return GLOW.computeIfAbsent(texture, tex -> create(
            "starkarmory_jet_glow",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            CompositeState.builder()
                .setShaderState(RENDERTYPE_EYES_SHADER)
                .setTextureState(new TextureStateShard(tex, true, false))
                .setTransparencyState(ADDITIVE_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false)
        ));
    }

    /** The plume: see-through and lit by itself, so the blue still shows against a bright sky. */
    public static RenderType haze(ResourceLocation texture) {
        return HAZE.computeIfAbsent(texture, tex -> create(
            "starkarmory_jet_haze",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                .setTextureState(new TextureStateShard(tex, true, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .setOverlayState(OVERLAY)
                .createCompositeState(false)
        ));
    }

    /** The plume added like the core, for the packs where the see-through one looks wrong. */
    public static RenderType hazeAdded(ResourceLocation texture) {
        return HAZE_ADDED.computeIfAbsent(texture, tex -> create(
            "starkarmory_jet_haze_added",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            CompositeState.builder()
                .setShaderState(RENDERTYPE_EYES_SHADER)
                .setTextureState(new TextureStateShard(tex, true, false))
                .setTransparencyState(ADDITIVE_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false)
        ));
    }
}

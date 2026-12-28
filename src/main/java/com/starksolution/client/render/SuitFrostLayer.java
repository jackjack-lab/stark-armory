package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.StarkSolution;
import com.starksolution.config.ClientConfig;
import com.starksolution.item.SuitArmorItem;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** High up the plates freeze: frost spreads slowly over the outside of the suit in four stages, and melts once it comes down. */
public final class SuitFrostLayer extends GeoRenderLayer<SuitArmorItem> {
    private static final ResourceLocation[] FROST = {
        StarkSolution.id("textures/armor/frost_1.png"), StarkSolution.id("textures/armor/frost_2.png"),
        StarkSolution.id("textures/armor/frost_3.png"), StarkSolution.id("textures/armor/frost_4.png")
    };
    /** Where the air gets cold enough to freeze on the plates, and where they are covered. */
    private static final double COLD_FROM = 170.0;
    private static final double COLD_FULL = 280.0;
    /** How much of the suit is frozen and when it was last seen, for each wearer. */
    private static final Map<Entity, float[]> FROZEN = new WeakHashMap<>();
    private final SuitArmorRenderer armorRenderer;

    public SuitFrostLayer(SuitArmorRenderer renderer) {
        super(renderer);
        this.armorRenderer = renderer;
    }

    /** 0 to 1: builds up in about ten seconds, melts in half that. */
    static float frost(Entity entity, float partialTick) {
        float[] state = FROZEN.computeIfAbsent(entity, key -> new float[]{0.0F, -1.0F});
        float now = entity.tickCount + partialTick;
        float step = state[1] < 0.0F ? 0.0F : Mth.clamp(now - state[1], 0.0F, 1200.0F);
        state[1] = now;
        float cold = (float)Mth.clamp((entity.getY() - COLD_FROM) / (COLD_FULL - COLD_FROM), 0.0, 1.0);
        state[0] = Mth.approach(state[0], cold, step * (cold > state[0] ? 0.005F : 0.01F));
        return state[0];
    }

    @Override
    public void render(
        PoseStack poseStack,
        SuitArmorItem animatable,
        BakedGeoModel bakedModel,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        float partialTick,
        int packedLight,
        int packedOverlay
    ) {
        Entity entity = this.armorRenderer.getCurrentEntity();
        if (entity == null || !ClientConfig.WEATHER_DETAILS.get()) {
            return;
        }

        int stage = Math.min(FROST.length, (int)(frost(entity, partialTick) * FROST.length + 0.15F));
        if (stage > 0) {
            // Solid crystals like the cracks: a see-through layer does not show over the plates with shaders.
            RenderType layer = RenderType.armorCutoutNoCull(FROST[stage - 1]);
            this.armorRenderer.drawingCracks = true;
            this.getRenderer().reRender(
                bakedModel, poseStack, bufferSource, animatable, layer, bufferSource.getBuffer(layer), partialTick, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F
            );
            this.armorRenderer.drawingCracks = false;
        }
    }
}

package com.starkarmory.client.render;

import com.starkarmory.StarkArmory;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.suit.SuitDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class SuitArmorModel extends GeoModel<SuitArmorItem> {
    private static final ResourceLocation ANIMATIONS = StarkArmory.id("animations/armor/suit.animation.json");
    private final Map<String, ResourceLocation> models = new HashMap<>();
    private final Map<String, ResourceLocation> textures = new HashMap<>();

    public ResourceLocation getModelResource(SuitArmorItem item) {
        SuitDefinition def = item.definition();
        return this.models.computeIfAbsent(def.id(), id -> StarkArmory.id("geo/armor/" + def.family().fileName() + ".geo.json"));
    }

    public ResourceLocation getTextureResource(SuitArmorItem item) {
        return this.textures.computeIfAbsent(item.definition().id(), id -> StarkArmory.id("textures/armor/" + id + ".png"));
    }

    public ResourceLocation getAnimationResource(SuitArmorItem item) {
        return ANIMATIONS;
    }
}

package com.starksolution.client.render;

import com.starksolution.StarkSolution;
import com.starksolution.entity.SuitShellEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class SuitShellModel<T extends SuitShellEntity> extends GeoModel<T> {
    private static final ResourceLocation ANIMATIONS = StarkSolution.id("animations/armor/suit.animation.json");

    public ResourceLocation getModelResource(T shell) {
        return SuitEntityResources.model(shell.suit());
    }

    public ResourceLocation getTextureResource(T shell) {
        return SuitEntityResources.texture(shell.suit());
    }

    public ResourceLocation getAnimationResource(T shell) {
        return ANIMATIONS;
    }
}

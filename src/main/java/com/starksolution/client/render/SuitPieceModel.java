package com.starksolution.client.render;

import com.starksolution.StarkSolution;
import com.starksolution.entity.SuitPieceEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class SuitPieceModel extends GeoModel<SuitPieceEntity> {
    private static final ResourceLocation ANIMATIONS = StarkSolution.id("animations/armor/suit.animation.json");

    public ResourceLocation getModelResource(SuitPieceEntity piece) {
        return SuitEntityResources.model(piece.suit());
    }

    public ResourceLocation getTextureResource(SuitPieceEntity piece) {
        return SuitEntityResources.texture(piece.suit());
    }

    public ResourceLocation getAnimationResource(SuitPieceEntity piece) {
        return ANIMATIONS;
    }
}

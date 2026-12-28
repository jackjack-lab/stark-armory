package com.starksolution.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.client.render.SkinUnderSuit;
import net.minecraft.client.model.AgeableListModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The skin of a player in a suit, thinner only while it is drawn. See SkinUnderSuit. */
@Mixin(AgeableListModel.class)
public abstract class AgeableListModelMixin {
    @Inject(method = "renderToBuffer", at = @At("HEAD"))
    private void starkarmory$thinSkin(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha, CallbackInfo ci) {
        SkinUnderSuit.drawing(this, true);
    }

    @Inject(method = "renderToBuffer", at = @At("RETURN"))
    private void starkarmory$skinBack(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha, CallbackInfo ci) {
        SkinUnderSuit.drawing(this, false);
    }
}

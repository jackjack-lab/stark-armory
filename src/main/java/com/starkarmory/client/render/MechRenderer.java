package com.starkarmory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starkarmory.entity.MechEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public class MechRenderer extends SuitShellRenderer<MechEntity> {
    public MechRenderer(Context context) {
        super(context);
        this.withScale(1.5F);
        this.shadowRadius = 1.1F;
    }

    public void preRender(
        PoseStack poseStack,
        MechEntity mech,
        BakedGeoModel model,
        MultiBufferSource buffers,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int light,
        int overlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        super.preRender(poseStack, mech, model, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha);
        for (int arm = 0; arm < 2; arm++) {
            if (mech.armGone(arm)) {
                model.getBone(arm == 0 ? "right_arm" : "left_arm").ifPresent(bone -> bone.setHidden(true));
            }
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mech.hasPassenger(mc.player) && mc.options.getCameraType().isFirstPerson()) {
            // The eyes are where its neck is: only arms and boots are in the picture.
            for (String part : new String[]{"armorHead", "armorBody", "armorRightLeg", "armorLeftLeg"}) {
                model.getBone(part).ifPresent(bone -> {
                    bone.setHidden(true);
                    bone.setChildrenHidden(true);
                });
            }
        }
    }
}

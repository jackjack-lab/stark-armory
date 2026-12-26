package com.starksolution.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starksolution.entity.MechEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

public class MechRenderer extends SuitShellRenderer<MechEntity> {
    /** Nothing in an arm is longer than this but what holds the plates together: black, and a hair closer to the pilot than they are. */
    private static final double CORE = 13.0;
    private boolean fromInside;
    private GeoCube cube;

    public MechRenderer(Context context) {
        super(context);
        this.withScale(1.5F);
        this.shadowRadius = 1.1F;
    }

    @Override
    public void renderCube(PoseStack poseStack, GeoCube cube, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (this.fromInside && cube.size().y() > CORE) {
            return;
        }

        this.cube = cube;
        super.renderCube(poseStack, cube, buffer, light, overlay, red, green, blue, alpha);
    }

    /** What of the arms is against the chest or under the shoulders is black, as only the pilot ever sees them: for the pilot they look like the front. */
    private GeoQuad plated(GeoQuad quad) {
        if (quad.normal().y() < 0.5F && quad.normal().x() * quad.vertices()[0].position().x() >= 0.0F) {
            return quad;
        }

        for (GeoQuad other : this.cube.quads()) {
            if (other != null && other.normal().z() < -0.5F) {
                GeoVertex[] corners = new GeoVertex[4];
                for (int i = 0; i < 4; i++) {
                    corners[i] = new GeoVertex(quad.vertices()[i].position(), other.vertices()[i].texU(), other.vertices()[i].texV());
                }

                return new GeoQuad(corners, quad.normal(), quad.direction());
            }
        }

        return quad;
    }

    @Override
    public void createVerticesOfQuad(
        GeoQuad quad, Matrix4f pose, Vector3f normal, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha
    ) {
        super.createVerticesOfQuad(this.fromInside ? this.plated(quad) : quad, pose, normal, buffer, light, overlay, red, green, blue, alpha);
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
        this.fromInside = mc.player != null && mech.hasPassenger(mc.player) && mc.options.getCameraType().isFirstPerson();
        if (this.fromInside) {
            // The eyes are where its neck is: only arms and boots are in the picture, the chest would hide what is dug below.
            for (String part : new String[]{"armorHead", "armorBody", "armorRightLeg", "armorLeftLeg"}) {
                model.getBone(part).ifPresent(bone -> {
                    bone.setHidden(true);
                    bone.setChildrenHidden(true);
                });
            }
        }
    }
}

package com.starkarmory.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starkarmory.StarkArmory;
import com.starkarmory.block.CarouselBlock;
import com.starkarmory.block.entity.CarouselBlockEntity;
import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import com.starkarmory.client.render.Boxes;
import com.starkarmory.client.render.Boxes.Skin;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.world.phys.Vec3;

/** Base and crown stand still; plate, column and suits turn. The lamps run around the rim while it moves. */
public final class CarouselRenderer implements BlockEntityRenderer<CarouselBlockEntity> {
    private static final RenderType METAL = RenderType.entityCutoutNoCull(StarkArmory.id("textures/entity/carousel.png"));
    private static final Skin DARK = new Skin(0.0F, 0.0F, 0.5F, 0.5F);
    private static final Skin PLATE = new Skin(0.5F, 0.0F, 1.0F, 0.5F);
    private static final Skin OFF = new Skin(0.0F, 0.5F, 0.25F, 0.75F);
    private static final Skin ON = new Skin(0.25F, 0.5F, 0.5F, 0.75F);
    private static final Skin COLUMN = new Skin(0.5F, 0.5F, 1.0F, 1.0F);
    private static final int LAMPS = 24;

    public CarouselRenderer(Context context) {
    }

    @Override
    public void render(CarouselBlockEntity carousel, float partialTick, PoseStack pose, MultiBufferSource buffers, int blockLight, int overlay) {
        int light = LevelRenderer.getLightColor(carousel.getLevel(), carousel.getBlockPos().above());
        VertexConsumer metal = buffers.getBuffer(METAL);
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        float front = 180.0F - carousel.front().toYRot();
        pose.mulPose(Axis.YP.rotationDegrees(front));
        disc(pose, metal, 0.0F, 0.12F, 1.48F, DARK, light);
        disc(pose, metal, 1.84F, 1.98F, 1.48F, DARK, light);
        // The place of honour.
        Boxes.box(pose, metal, -0.3F, 0.12F, -1.5F, 0.3F, 0.15F, -1.42F, ON, LightTexture.FULL_BRIGHT);
        boolean moving = carousel.progress(partialTick) < 1.0F;
        long beat = carousel.getLevel().getGameTime() / 2;
        for (int i = 0; i < LAMPS; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(360.0F * i / LAMPS));
            boolean lit = moving ? Math.floorMod(i - beat, 4) == 0 : i % 4 == 0;
            Skin skin = lit ? ON : OFF;
            int glow = lit ? LightTexture.FULL_BRIGHT : light;
            Boxes.box(pose, metal, -0.045F, 1.81F, -1.38F, 0.045F, 1.845F, -1.29F, skin, glow);
            Boxes.box(pose, metal, -0.045F, 0.118F, -1.45F, 0.045F, 0.135F, -1.39F, skin, glow);
            pose.popPose();
        }

        pose.mulPose(Axis.YP.rotationDegrees(carousel.angle(partialTick)));
        disc(pose, metal, 0.12F, CarouselBlockEntity.FLOOR, 1.36F, PLATE, light);
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(60.0F * i));
            Boxes.box(pose, metal, -0.115F, CarouselBlockEntity.FLOOR, -0.2F, 0.115F, 1.84F, 0.2F, COLUMN, light);
            pose.popPose();
        }

        pose.popPose();
        Vec3 origin = Vec3.atLowerCornerOf(carousel.getBlockPos());
        for (int i = 0; i < CarouselBlock.SEATS; i++) {
            HallOfArmorBlockEntity seat = carousel.seat(i);
            if (seat != null && !seat.rack().isEmpty()) {
                Vec3 at = carousel.feet(i, partialTick).subtract(origin);
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                pose.scale(CarouselBlockEntity.SCALE, CarouselBlockEntity.SCALE, CarouselBlockEntity.SCALE);
                SuitDisplay.renderInCase(
                    carousel.getLevel(), seat.rack().suit(), SuitFit.Room.SLIM, seat.rack()::get, carousel.yaw(i, partialTick), partialTick, pose, buffers, light
                );
                pose.popPose();
            }
        }
    }

    /** Twelve sides: three crossed slabs would leave notches, six leave a round enough rim. */
    private static void disc(PoseStack pose, VertexConsumer metal, float bottom, float top, float radius, Skin skin, int light) {
        float half = radius * 0.2679F;
        for (int i = 0; i < 6; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(30.0F * i));
            // A hair of difference in height keeps the overlapping tops from flickering.
            Boxes.box(pose, metal, -half, bottom, -radius * 0.966F, half, top + i * 0.0004F, radius * 0.966F, skin, light);
            pose.popPose();
        }
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}

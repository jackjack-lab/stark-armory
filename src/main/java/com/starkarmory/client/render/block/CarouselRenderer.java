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
    private static final int LAMPS = 48;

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
        Boxes.box(pose, metal, -3.49F, 0.0F, -3.49F, 3.49F, 0.1F, 3.49F, DARK, light);
        disc(pose, metal, 0.1F, 0.22F, 3.42F, DARK, light);
        disc(pose, metal, 3.66F, 3.96F, 3.42F, DARK, light);
        // The place of honour.
        Boxes.box(pose, metal, -0.6F, 0.22F, -3.36F, 0.6F, 0.25F, -3.24F, ON, LightTexture.FULL_BRIGHT);
        boolean moving = carousel.progress(partialTick) < 1.0F;
        long beat = carousel.getLevel().getGameTime() / 2;
        for (int i = 0; i < LAMPS; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(360.0F * i / LAMPS));
            boolean lit = moving ? Math.floorMod(i - beat, 4) == 0 : i % 4 == 0;
            Skin skin = lit ? ON : OFF;
            int glow = lit ? LightTexture.FULL_BRIGHT : light;
            Boxes.box(pose, metal, -0.06F, 3.62F, -3.26F, 0.06F, 3.67F, -3.14F, skin, glow);
            Boxes.box(pose, metal, -0.06F, 0.21F, -3.36F, 0.06F, 0.235F, -3.26F, skin, glow);
            pose.popPose();
        }

        // Three spots over the suit in front.
        for (int i = -1; i <= 1; i++) {
            Boxes.box(pose, metal, i * 0.5F - 0.14F, 3.58F, -2.95F, i * 0.5F + 0.14F, 3.67F, -2.67F, ON, LightTexture.FULL_BRIGHT);
        }

        pose.mulPose(Axis.YP.rotationDegrees(carousel.angle(partialTick)));
        disc(pose, metal, 0.2F, CarouselBlockEntity.FLOOR, 3.12F, PLATE, light);
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(60.0F * i));
            Boxes.box(pose, metal, -0.26F, CarouselBlockEntity.FLOOR, -0.45F, 0.26F, 3.67F, 0.45F, COLUMN, light);
            pose.popPose();
        }

        pose.popPose();
        Vec3 origin = Vec3.atLowerCornerOf(carousel.getBlockPos());
        double radius = CarouselBlockEntity.RADIUS;
        for (int i = 0; i < CarouselBlock.SEATS; i++) {
            HallOfArmorBlockEntity seat = carousel.seat(i);
            SuitFit fit = seat == null || seat.rack().isEmpty() ? null : SuitFit.of(seat.rack().suit(), SuitFit.Room.OPEN);
            radius = fit == null ? radius : Math.max(radius, fit.spacing());
        }

        for (int i = 0; i < CarouselBlock.SEATS; i++) {
            HallOfArmorBlockEntity seat = carousel.seat(i);
            if (seat != null && !seat.rack().isEmpty()) {
                Vec3 at = carousel.feet(i, partialTick, radius).subtract(origin);
                boolean shown = !moving && i == carousel.position();
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                SuitDisplay.renderInCase(
                    carousel.getLevel(), seat.rack().suit(), SuitFit.Room.OPEN, seat.rack()::get, carousel.yaw(i, partialTick), partialTick, pose, buffers, shown ? LightTexture.FULL_BRIGHT : light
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

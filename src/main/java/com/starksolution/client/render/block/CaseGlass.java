package com.starksolution.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.block.HallOfArmorBlock;
import com.starksolution.block.SuitCase;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;

/** The glass of a case: the pane in front runs up into the top of the frame. */
final class CaseGlass {
    private static final ResourceLocation GLASS = StarkSolution.id("block/hall_glass");
    private static final ResourceLocation FRAME = StarkSolution.id("block/hall_frame");
    private static final float PIXEL = 1.0F / 16.0F;

    private CaseGlass() {
    }

    static void render(HallOfArmorBlockEntity hall, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean big = hall.big();
        float side = big ? 22.0F * PIXEL : 7.0F * PIXEL;
        float front = big ? 23.5F * PIXEL : 7.25F * PIXEL;
        float bottom = PIXEL;
        float top = (big ? 47.0F : 31.0F) * PIXEL;
        float open = hall.glass(partialTick);
        open = open * open * (3.0F - 2.0F * open);
        float edge = bottom + (top - bottom) * open;
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        float yaw = SuitCase.yaw(hall.getBlockState());
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        if (open > 0.0F && open < 1.0F) {
            // The rail along the lower edge tells where the glass is.
            float rail = Math.min(top, edge + 0.75F * PIXEL);
            VertexConsumer solid = buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
            box(pose, solid, sprite(FRAME), side, edge, rail, front, 0.5F * PIXEL, light);
        }

        if (open < 1.0F) {
            sheet(hall, -yaw, pose, buffers, -side, side, edge, bottom, top, front, light);
            GlassPass.mirror(hall.getBlockPos(), -yaw, -side, side, edge, top, front);
        }

        // The sides stay shut. All the glass goes through here: in the layer of the blocks one pane hid the other.
        BlockState state = hall.getBlockState();
        for (int way : new int[]{-1, 1}) {
            if (!big && state.getValue(way < 0 ? HallOfArmorBlock.LEFT : HallOfArmorBlock.RIGHT)) {
                continue;
            }

            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(90.0F * way));
            // The back wall is thinner than the frame in front.
            float back = big ? 21.0F * PIXEL : side;
            float ahead = big ? 22.0F * PIXEL : side;
            sheet(hall, -yaw + 90.0F * way, pose, buffers, way > 0 ? -ahead : -back, way > 0 ? back : ahead, bottom, bottom, top, big ? front : 7.9F * PIXEL, light);
            pose.popPose();
        }

        pose.popPose();
    }

    /** A sheet of glass; angle is how far it is turned about the middle of the block, as the pose is. */
    private static void sheet(HallOfArmorBlockEntity hall, float angle, PoseStack pose, MultiBufferSource buffers, float from0, float to0, float edge, float bottom,
        float top, float z, int light) {
        // With shaders the glass goes with the particles: some packs (Photon) make see-through things on block entities opaque.
        boolean apart = com.starksolution.client.fx.Fx.shaders();
        TextureAtlasSprite glass = sprite(GLASS);
        VertexConsumer buffer = apart ? null : buffers.getBuffer(Sheets.translucentCullBlockSheet());
        // One texture per block, counted from the lower edge: the picture travels with the glass.
        for (float low = edge, row = bottom; low < top; low += (float)Math.floor(row) + 1.0F - row, row = (float)Math.floor(row) + 1.0F) {
            float high = Math.min(top, low + (float)Math.floor(row) + 1.0F - row);
            float from = row - (float)Math.floor(row);
            for (float left = from0; left < to0 - 0.001F; ) {
                float cell = (float)Math.floor(left + 0.5F + 0.001F);
                float right = Math.min(to0, cell + 0.5F);
                float u0 = left + 0.5F - cell;
                float u1 = right + 0.5F - cell;
                float v1 = from + high - low;
                if (apart) {
                    GlassPass.pane(hall.getBlockPos(), angle, left, right, low, high, z, glass.getU(u0 * 16.0F), glass.getU(u1 * 16.0F),
                        glass.getV(16.0F - from * 16.0F), glass.getV(16.0F - v1 * 16.0F), light);
                } else {
                    pane(pose, buffer, glass, left, right, low, high, z, u0, u1, from, v1, light);
                }
                left = right;
            }
        }
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    private static void pane(PoseStack pose, VertexConsumer buffer, TextureAtlasSprite sprite, float left, float right, float low, float high, float z,
        float u0, float u1, float v0, float v1, int light) {
        float uLeft = sprite.getU(u0 * 16.0F);
        float uRight = sprite.getU(u1 * 16.0F);
        float vLow = sprite.getV(16.0F - v0 * 16.0F);
        float vHigh = sprite.getV(16.0F - v1 * 16.0F);
        vertex(pose, buffer, left, low, z, uLeft, vLow, 1.0F, light);
        vertex(pose, buffer, right, low, z, uRight, vLow, 1.0F, light);
        vertex(pose, buffer, right, high, z, uRight, vHigh, 1.0F, light);
        vertex(pose, buffer, left, high, z, uLeft, vHigh, 1.0F, light);
        vertex(pose, buffer, right, low, z, uRight, vLow, -1.0F, light);
        vertex(pose, buffer, left, low, z, uLeft, vLow, -1.0F, light);
        vertex(pose, buffer, left, high, z, uLeft, vHigh, -1.0F, light);
        vertex(pose, buffer, right, high, z, uRight, vHigh, -1.0F, light);
    }

    private static void box(PoseStack pose, VertexConsumer buffer, TextureAtlasSprite sprite, float side, float low, float high, float z, float depth, int light) {
        pane(pose, buffer, sprite, -side, side, low, high, z, 0.0F, 1.0F, 0.0F, high - low, light);
        for (float y : new float[]{low, high}) {
            float u0 = sprite.getU(0.0F);
            float u1 = sprite.getU(16.0F);
            float v0 = sprite.getV(0.0F);
            float v1 = sprite.getV(1.0F);
            vertex(pose, buffer, -side, y, z - depth, u0, v0, 1.0F, light);
            vertex(pose, buffer, side, y, z - depth, u1, v0, 1.0F, light);
            vertex(pose, buffer, side, y, z + depth, u1, v1, 1.0F, light);
            vertex(pose, buffer, -side, y, z + depth, u0, v1, 1.0F, light);
        }
    }

    private static void vertex(PoseStack pose, VertexConsumer buffer, float x, float y, float z, float u, float v, float normal, int light) {
        buffer.vertex(pose.last().pose(), x, y, z)
            .color(255, 255, 255, 255)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light)
            .normal(pose.last().normal(), 0.0F, 0.0F, normal)
            .endVertex();
    }
}

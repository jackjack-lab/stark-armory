package com.starksolution.client.render.block;

import com.starksolution.client.render.SuitArmorRenderer;
import com.starksolution.carousel.CarouselShape;
import com.starksolution.carousel.CarouselPlan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.client.render.Boxes;
import com.starksolution.client.render.Boxes.Skin;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;

/**
 * Draws the whole carousel from its corner block, for any size: base and crown block by block, so that the texture is never
 * stretched, lamps along the edges, posts on the corners. A round one turns its plate; the others have a track in the floor.
 */
public final class CarouselRenderer implements BlockEntityRenderer<CarouselBlockEntity> {
    private static final RenderType METAL = RenderType.entityCutoutNoCull(StarkSolution.id("textures/entity/carousel.png"));
    private static final Skin DARK = new Skin(0.0F, 0.0F, 0.5F, 0.5F);
    private static final Skin PLATE = new Skin(0.5F, 0.0F, 1.0F, 0.5F);
    private static final Skin OFF = new Skin(0.0F, 0.5F, 0.25F, 0.75F);
    private static final Skin ON = new Skin(0.25F, 0.5F, 0.5F, 0.75F);
    private static final Skin COLUMN = new Skin(0.5F, 0.5F, 1.0F, 1.0F);
    private static final float FLOOR = (float)CarouselPlan.FLOOR;

    public CarouselRenderer(Context context) {
    }

    @Override
    public void render(CarouselBlockEntity carousel, float partialTick, PoseStack pose, MultiBufferSource buffers, int blockLight, int overlay) {
        CarouselShape shape = carousel.shape();
        if (shape == null || carousel.seats() == 0) {
            return;
        }

        int light = LevelRenderer.getLightColor(carousel.getLevel(), carousel.getBlockPos().above());
        boolean moving = carousel.progress(partialTick) < 1.0F;
        pose.pushPose();
        pose.translate(shape.x() / 2.0, 0.0, shape.z() / 2.0);
        // From here on x is to the right of the front and -z towards it.
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - shape.front().toYRot()));
        this.frame(shape, pose, buffers.getBuffer(METAL), light, moving ? carousel.getLevel().getGameTime() / 2 : -1L);
        boolean round = shape.plan().steady(shape.floors()) && shape.wide() == shape.deep();
        if (round) {
            float reach = shape.wide() / 2.0F - 0.1F;
            float thick = (float)Math.min(shape.plan().inside(), 0.5);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(carousel.angle(partialTick)));
            VertexConsumer metal = buffers.getBuffer(METAL);
            disc(pose, metal, 0.2F, FLOOR, reach, PLATE, light);
            for (int i = 0; i < 3; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(60.0F * i));
                Boxes.box(pose, metal, -thick * 0.52F, FLOOR, -thick * 0.9F, thick * 0.52F, shape.height() - (float)CarouselPlan.CROWN, thick * 0.9F, COLUMN, light);
                pose.popPose();
            }

            pose.popPose();
        }

        for (int i = 0; i < carousel.seats(); i++) {
            HallOfArmorBlockEntity seat = carousel.seat(i);
            boolean empty = seat == null || seat.rack().isEmpty();
            if (empty && round) {
                continue;
            }

            for (CarouselPlan.Pose at : carousel.poses(i, partialTick)) {
                pose.pushPose();
                pose.translate(at.side(), 0.0, -at.ahead());
                boolean cut = at.y() < at.low() - 1.0E-4 || at.y() + CarouselPlan.TALL > at.high();
                ClippedBuffers between = cut ? ClippedBuffers.of(buffers, pose, at.low(), at.high()) : null;
                MultiBufferSource out = cut ? between : buffers;
                pose.translate(0.0, at.y(), 0.0);
                if (!round) {
                    // What carries the suit along the track and up the shaft.
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(-at.yaw()));
                    Boxes.box(pose, out.getBuffer(METAL), -0.42F, -0.06F, -0.3F, 0.42F, 0.012F, 0.3F, PLATE, light);
                    pose.popPose();
                }

                if (!empty) {
                    boolean shown = !moving && i == carousel.position();
                    SuitArmorRenderer.cut(between);
                    // The pose is turned already: the suit only needs its own part of the turn.
                    SuitDisplay.renderInCase(
                        carousel.getLevel(), seat.rack().suit(), SuitFit.Room.OPEN, seat.rack()::get, 180.0F + at.yaw(), partialTick, pose, out, shown ? LightTexture.FULL_BRIGHT : light
                    );
                    SuitArmorRenderer.cut(null);
                }

                pose.popPose();
            }
        }

        pose.popPose();
    }

    /** All that stands still. The beat moves the lamps; negative at rest. */
    private void frame(CarouselShape shape, PoseStack pose, VertexConsumer metal, int light, long beat) {
        CarouselPlan plan = shape.plan();
        int floors = shape.floors();
        float x = shape.wide() / 2.0F - 0.01F;
        float z = shape.deep() / 2.0F - 0.01F;
        float top = shape.height() - 0.04F;
        float ceiling = shape.height() - (float)CarouselPlan.CROWN;
        boolean round = plan.steady(floors) && shape.wide() == shape.deep();
        if (round) {
            slab(pose, metal, x, 0.0F, 0.2F, z, DARK, light);
        } else {
            slab(pose, metal, x, 0.0F, 0.1F, z, DARK, light);
            slab(pose, metal, x - 0.06F, 0.1F, FLOOR, z - 0.06F, PLATE, light);
            track(plan, pose, metal, FLOOR, light);
        }

        slab(pose, metal, x, ceiling, top, z, DARK, light);
        for (int floor = 1; floor < floors; floor++) {
            float y = (float)CarouselPlan.floor(floor);
            this.storey(plan, pose, metal, x, y, z, light);
            lamps(pose, metal, x - 0.02F, y - 0.16F, z - 0.02F, 0.03F, light, beat);
        }

        lamps(pose, metal, x - 0.22F, ceiling - 0.03F, z - 0.22F, 0.06F, light, beat);
        if (round) {
            lamps(pose, metal, x - 0.05F, 0.2F, z - 0.05F, 0.03F, light, beat);
        } else {
            lamps(pose, metal, x - 0.03F, 0.18F, z - 0.03F, 0.045F, light, beat);
        }

        // The place of honour: a strip in the edge and three spots above it.
        CarouselPlan.Pose front = plan.poses(shape.height(), 0, 0.0).get(0);
        float side = (float)front.side();
        float under = floors > 1 ? CarouselPlan.STOREY + 0.1F : ceiling;
        Boxes.box(pose, metal, side - 0.6F, 0.1F, -z - 0.005F, side + 0.6F, 0.16F, -z + 0.03F, ON, LightTexture.FULL_BRIGHT);
        for (int i = -1; i <= 1; i++) {
            Boxes.box(pose, metal, side + i * 0.4F - 0.1F, under - 0.08F, -z + 0.02F, side + i * 0.4F + 0.1F, under, -z + 0.16F, ON, LightTexture.FULL_BRIGHT);
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            if (shape.deep() == 1) {
                float outer = sx * x;
                float inner = sx * (x + 0.01F - (float)CarouselPlan.END);
                Boxes.box(pose, metal, Math.min(outer, inner), 0.1F, -0.3F, Math.max(outer, inner), top, 0.3F, COLUMN, light);
                continue;
            }

            for (int sz = -1; sz <= 1; sz += 2) {
                float cx = sx * (x - 0.05F);
                float cz = sz * (z - 0.05F);
                Boxes.box(pose, metal, cx - 0.055F, 0.1F, cz - 0.055F, cx + 0.055F, top, cz + 0.055F, COLUMN, light);
            }
        }

        if (!plan.row() && !round) {
            float thick = (float)Math.min(plan.inside(), 0.5);
            float half = (float)plan.straightSide() + thick * 0.7F;
            Boxes.box(pose, metal, -half, FLOOR, -thick * 0.7F, half, ceiling, thick * 0.7F, DARK, light);
            for (int sx = -1; sx <= 1; sx += 2) {
                Boxes.box(pose, metal, sx * (half - 0.08F) - 0.1F, FLOOR, -thick * 0.72F, sx * (half - 0.08F) + 0.1F, ceiling, thick * 0.72F, COLUMN, light);
            }
        }

        if (!plan.row() && floors > 1) {
            this.shaft(plan, pose, metal, ceiling, light);
        }
    }

    /** A row has a whole floor. A track has one only under the suits, open where the shaft is, on beams from the middle. */
    private void storey(CarouselPlan plan, PoseStack pose, VertexConsumer metal, float x, float y, float z, int light) {
        if (plan.row()) {
            slab(pose, metal, x, y - 0.22F, y, z, PLATE, light);
            track(plan, pose, metal, y, light);
            return;
        }

        int pieces = (int)Math.ceil(plan.trackLength() / 0.4);
        double shaft = (double)plan.shaft() / plan.stations();
        double half = 0.72 / plan.trackLength();
        float wide = (float)(plan.trackLength() / pieces);
        for (int i = 0; i < pieces; i++) {
            double part = (i + 0.5) / pieces;
            if (Math.abs(part - shaft) >= half + 0.5 / pieces) {
                // A hair of difference in height keeps the overlapping ends from flickering.
                float up = y - 0.004F + 0.002F * (i % 2);
                on(plan.track(part), pose, () -> Boxes.box(pose, metal, -wide * 0.7F, y - 0.18F, -0.47F, wide * 0.7F, up, 0.42F, PLATE, light));
            }
        }

        track(plan, pose, metal, y, light);
        for (int side = -1; side <= 1; side += 2) {
            Boxes.box(pose, metal, -x, y - 0.22F, side * (z - 0.05F) - 0.05F, x, y - 0.01F, side * (z - 0.05F) + 0.05F, DARK, light);
            Boxes.box(pose, metal, side * (x - 0.05F) - 0.05F, y - 0.22F, -z, side * (x - 0.05F) + 0.05F, y - 0.01F, z, DARK, light);
            Boxes.box(pose, metal, side > 0 ? 0.0F : -x, y - 0.2F, -0.06F, side > 0 ? x : 0.0F, y - 0.1F, 0.06F, DARK, light);
        }

        Boxes.box(pose, metal, -0.06F, y - 0.2F, -z, 0.06F, y - 0.1F, 0.0F, DARK, light);
    }

    /** The mast of the lift, on the inner side where no suit passes, and the frame of the hatch in the floor. */
    private void shaft(CarouselPlan plan, PoseStack pose, VertexConsumer metal, float ceiling, int light) {
        on(plan.track((double)plan.shaft() / plan.stations()), pose, () -> {
            Boxes.box(pose, metal, -0.09F, FLOOR, 0.5F, 0.09F, ceiling, 0.54F, COLUMN, light);
            for (int side = -1; side <= 1; side += 2) {
                Boxes.box(pose, metal, side * 0.66F - 0.02F, FLOOR, -0.46F, side * 0.66F + 0.02F, FLOOR + 0.012F, 0.46F, ON, LightTexture.FULL_BRIGHT);
                Boxes.box(pose, metal, -0.64F, FLOOR, side * 0.45F - 0.02F, 0.64F, FLOOR + 0.012F, side * 0.45F + 0.02F, ON, LightTexture.FULL_BRIGHT);
            }
        });
    }

    private static void on(CarouselPlan.Pose at, PoseStack pose, Runnable draw) {
        pose.pushPose();
        pose.translate(at.side(), 0.0, -at.ahead());
        pose.mulPose(Axis.YP.rotationDegrees(-at.yaw()));
        draw.run();
        pose.popPose();
    }

    private static void track(CarouselPlan plan, PoseStack pose, VertexConsumer metal, float y, int light) {
        int pieces = Math.max(1, (int)Math.ceil(plan.trackLength() / 0.3));
        float half = (float)(plan.trackLength() / pieces) * 0.56F;
        for (int i = 0; i < pieces; i++) {
            on(plan.track((i + 0.5) / pieces), pose, () -> Boxes.box(pose, metal, -half, y - 0.02F, -0.06F, half, y + 0.006F, 0.06F, DARK, light));
        }
    }

    /** Lamps along the four sides, every fourth lit at rest. While it moves the light runs around. */
    private static void lamps(PoseStack pose, VertexConsumer metal, float x, float y, float z, float half, int light, long beat) {
        int count = 0;
        for (int face = 0; face < 4; face++) {
            float along = face % 2 == 0 ? x : z;
            float out = face % 2 == 0 ? z : x;
            int lamps = Math.max(2, Math.round(along * 2.0F / 0.42F));
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-90.0F * face));
            for (int i = 0; i < lamps; i++, count++) {
                float at = -along + (i + 0.5F) * 2.0F * along / lamps;
                boolean lit = beat < 0L ? count % 4 == 0 : Math.floorMod(count - beat, 4) == 0;
                Boxes.box(pose, metal, at - half, y - 0.02F, -out - 0.03F, at + half, y + 0.03F, -out + 0.03F, lit ? ON : OFF, lit ? LightTexture.FULL_BRIGHT : light);
            }

            pose.popPose();
        }
    }

    /** A flat box around the middle, its texture laid once on every block. */
    private static void slab(PoseStack pose, VertexConsumer metal, float x, float bottom, float top, float z, Skin skin, int light) {
        int wide = Math.round(x * 2.0F + 0.1F);
        int deep = Math.round(z * 2.0F + 0.1F);
        for (int i = 0; i < wide; i++) {
            float x0 = -x + 2.0F * x * i / wide;
            float x1 = -x + 2.0F * x * (i + 1) / wide;
            for (int j = 0; j < deep; j++) {
                float z0 = -z + 2.0F * z * j / deep;
                float z1 = -z + 2.0F * z * (j + 1) / deep;
                Boxes.quad(pose, metal, skin, light, 0, 1, 0, x0, top, z0, x0, top, z1, x1, top, z1, x1, top, z0);
                Boxes.quad(pose, metal, skin, light, 0, -1, 0, x0, bottom, z1, x0, bottom, z0, x1, bottom, z0, x1, bottom, z1);
                if (i == 0) {
                    Boxes.quad(pose, metal, skin, light, -1, 0, 0, x0, top, z0, x0, bottom, z0, x0, bottom, z1, x0, top, z1);
                    Boxes.quad(pose, metal, skin, light, 1, 0, 0, -x0, top, z1, -x0, bottom, z1, -x0, bottom, z0, -x0, top, z0);
                }
            }

            Boxes.quad(pose, metal, skin, light, 0, 0, -1, x1, top, -z, x1, bottom, -z, x0, bottom, -z, x0, top, -z);
            Boxes.quad(pose, metal, skin, light, 0, 0, 1, x0, top, z, x0, bottom, z, x1, bottom, z, x1, top, z);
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

    /** Drawn from a corner: the rest may be in sight while that block is not. */
    @Override
    public boolean shouldRenderOffScreen(CarouselBlockEntity carousel) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}

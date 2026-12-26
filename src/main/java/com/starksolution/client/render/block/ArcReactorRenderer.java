package com.starksolution.client.render.block;

import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.block.entity.ArcReactorBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** The leading block of a shape draws the six faces of all of it: one frame around, one core in the middle. */
public class ArcReactorRenderer implements BlockEntityRenderer<ArcReactorBlockEntity> {
    private static final int FRAMES = 8;
    private static final float LIFT = 0.003F;
    private static final float PULSE_TICKS = 16.0F;
    private final ItemRenderer items;

    public ArcReactorRenderer(Context context) {
        this.items = context.getItemRenderer();
    }

    public void render(ArcReactorBlockEntity reactor, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack stack = reactor.charging();
        Level level = reactor.getLevel();
        if (level == null) {
            return;
        }

        if (reactor.shownSize() != null) {
            for (Direction side : Direction.values()) {
                face(reactor, level, reactor.shownSize(), side, pose, buffers);
            }
        }

        float age = level.getGameTime() - reactor.pulse() + partialTick;
        if (reactor.pulse() != Long.MIN_VALUE && age >= 0.0F && age < PULSE_TICKS && reactor.shownSize() != null) {
            pulse(reactor.shownSize(), age / PULSE_TICKS, pose, buffers.getBuffer(RenderType.lightning()));
        }

        if (!stack.isEmpty()) {
            float time = (float)level.getGameTime() + partialTick;
            pose.pushPose();
            pose.translate(0.5, 1.25 + 0.05 * Math.sin(time * 0.1), 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2.0F));
            pose.scale(0.75F, 0.75F, 0.75F);
            this.items.renderStatic(stack, ItemDisplayContext.FIXED, 15728880, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
            pose.popPose();
        }
    }

    /** A shell of light that leaves the shape and fades. */
    private static void pulse(Vec3i size, float t, PoseStack pose, VertexConsumer buffer) {
        float out = 0.02F + 0.4F * t;
        float alpha = 0.75F * (1.0F - t) * (1.0F - t);
        Matrix4f at = pose.last().pose();
        for (Direction side : Direction.values()) {
            Direction.Axis across = side.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            Direction.Axis up = side.getAxis() == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
            float depth = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? size.get(side.getAxis()) + out : -out;
            // Both ways round: this light is seen from one side only.
            for (int i = 0; i < 8; i++) {
                int corner = i < 4 ? i : 7 - i;
                Vector3f p = new Vector3f();
                put(p, across, corner == 1 || corner == 2 ? size.get(across) + out : -out);
                put(p, up, corner >= 2 ? size.get(up) + out : -out);
                put(p, side.getAxis(), depth);
                buffer.vertex(at, p.x, p.y, p.z).color(0.62F, 0.91F, 1.0F, alpha).endVertex();
            }
        }
    }

    private static void face(ArcReactorBlockEntity reactor, Level level, Vec3i size, Direction side, PoseStack pose, MultiBufferSource buffers) {
        Direction.Axis across = side.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        Direction.Axis up = side.getAxis() == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
        int w = size.get(across);
        int h = size.get(up);
        BlockPos outside = reactor.getBlockPos()
            .offset(size.getX() / 2, size.getY() / 2, size.getZ() / 2)
            .relative(side.getAxis(), (side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? size.get(side.getAxis()) : -1) - size.get(side.getAxis()) / 2);
        int around = LevelRenderer.getLightColor(level, outside);
        int light = LightTexture.pack(Math.max(13, LightTexture.block(around)), LightTexture.sky(around));
        // The pictures lie on their long side; upright faces turn them. A full reactor runs faster than an empty one.
        boolean upright = h > w;
        String name = reactor.tier().getSerializedName() + "_" + Math.max(w, h) + "x" + Math.min(w, h);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entitySolid(StarkSolution.id("textures/entity/reactor/" + name + ".png")));
        float frame = level.getGameTime() / (6 - reactor.shownCharge()) % FRAMES;
        float shade = switch (side) {
            case UP -> 1.0F;
            case DOWN -> 0.6F;
            case NORTH, SOUTH -> 0.9F;
            default -> 0.8F;
        };
        float depth = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? size.get(side.getAxis()) + LIFT : -LIFT;
        boolean turned = (side.getAxis() == Direction.Axis.Z) == (side.getAxisDirection() == Direction.AxisDirection.POSITIVE);
        for (int i = 0; i < 4; i++) {
            int corner = turned ? i : 3 - i;
            boolean right = corner == 1 || corner == 2;
            boolean top = corner >= 2;
            Vector3f at = new Vector3f();
            put(at, across, right ? w : 0.0F);
            put(at, up, top ? h : 0.0F);
            put(at, side.getAxis(), depth);
            float u = upright ? (top ? 0.0F : 1.0F) : right ? 1.0F : 0.0F;
            float v = upright ? (right ? 1.0F : 0.0F) : top ? 0.0F : 1.0F;
            buffer.vertex(pose.last().pose(), at.x, at.y, at.z)
                .color(shade, shade, shade, 1.0F)
                .uv(u, (frame + v) / FRAMES)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                // Always up: the shading above is the one of blocks, not of creatures.
                .normal(pose.last().normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
        }
    }

    private static void put(Vector3f at, Direction.Axis axis, float value) {
        at.setComponent(axis.ordinal(), value);
    }

    /** The leading block may be behind the camera while the rest is in sight. */
    @Override
    public boolean shouldRenderOffScreen(ArcReactorBlockEntity reactor) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}

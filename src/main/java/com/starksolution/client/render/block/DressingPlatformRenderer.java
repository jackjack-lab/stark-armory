package com.starksolution.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.Direction.Axis;
import com.starksolution.StarkSolution;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.client.render.Boxes;
import com.starksolution.client.render.Boxes.Skin;
import com.starksolution.dressing.ArmMotion;
import com.starksolution.dressing.DressingPlan;
import com.starksolution.dressing.DressingPlan.Step;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The hatches of the platform and the arms that come out of them. At rest there is nothing to draw: the floor is flat. */
public final class DressingPlatformRenderer implements BlockEntityRenderer<DressingPlatformBlockEntity> {
    private static final RenderType METAL = RenderType.entityCutoutNoCull(StarkSolution.id("textures/entity/platform_arm.png"));
    private static final Skin CASING = new Skin(0.0F, 0.0F, 0.5F, 0.5F);
    private static final Skin ROD = new Skin(0.5F, 0.0F, 1.0F, 0.5F);
    private static final Skin JOINT = new Skin(0.0F, 0.5F, 0.5F, 1.0F);
    private static final Skin PIT = new Skin(0.5F, 0.5F, 1.0F, 1.0F);
    /** The dark part of the pit, without its rim. */
    private static final Skin SHAFT = new Skin(0.68F, 0.68F, 0.82F, 0.82F);
    /** From the edge of the row to the end of the rails. */
    private static final float END = 0.28F;
    /** Half the side of a hatch. */
    private static final float HATCH = 0.27F;
    private static final Map<SuitPiece, SuitPieceEntity> CARRIED = new HashMap<>();

    public DressingPlatformRenderer(Context context) {
    }

    @Override
    public void render(DressingPlatformBlockEntity platform, float partialTick, PoseStack pose, MultiBufferSource buffers, int blockLight, int overlay) {
        landing(platform, partialTick, pose, buffers);
        float open = platform.open(partialTick);
        if (open <= 0.0F || platform.plan() == null) {
            return;
        }

        Level level = platform.getLevel();
        // The block itself is solid and dark inside: the light is that of the air above.
        int light = LevelRenderer.getLightColor(level, platform.getBlockPos().above());
        VertexConsumer metal = buffers.getBuffer(METAL);
        Vec3 floor = platform.floor();
        pose.pushPose();
        pose.translate(0.5, 1.0, 0.5);
        Axis axis = platform.part().axis();
        if (axis != null) {
            rails(pose, metal, platform, axis, open, floor, light);
        }

        for (int arm = 0; axis == null && arm < DressingPlan.ARMS; arm++) {
            pose.pushPose();
            Vec3 base = DressingPlan.base(arm, platform.front());
            pose.translate(base.x, 0.0, base.z);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - platform.front().toYRot()));
            hatch(pose, metal, open, light);
            pose.popPose();
        }

        platform.body(partialTick);
        for (Step step : platform.plan().steps()) {
            ArmMotion motion = ArmMotion.of(platform, step, partialTick);
            if (motion != null) {
                arm(pose, metal, motion, floor, platform.elapsed(partialTick), light);
            }
        }

        // The pieces come last: their own buffers would end the one of the arms.
        for (Step step : platform.plan().steps()) {
            ArmMotion motion = ArmMotion.of(platform, step, partialTick);
            if (motion != null && !Float.isNaN(motion.carried()) && platform.suit(step) != null) {
                Vec3 at = motion.tip().subtract(motion.out().scale(ArmMotion.half(step.piece()))).subtract(floor);
                piece(level, platform.suit(step), step.piece(), at, platform.bodyYaw() + motion.carried(), partialTick, pose, buffers, light);
            }
        }

        pose.popPose();
    }

    /** On a row the floor opens along two slots, and the arms slide in them. */
    private static void rails(PoseStack pose, VertexConsumer metal, DressingPlatformBlockEntity platform, Axis axis, float open, Vec3 floor, int light) {
        int blocks = platform.row().size() * 3;
        Vec3 middle = platform.carriage().subtract(floor);
        double along = axis == Axis.X ? middle.x : middle.z;
        pose.pushPose();
        // Seen from above with the row going down.
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(axis == Axis.X ? 90.0F : 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 1.0625F;
            float half = 0.19F * open;
            for (int i = 0; i < blocks; i++) {
                float from = Math.max(-1.5F + i, -1.5F + END);
                float to = Math.min(-0.5F + i, blocks - 1.5F - END);
                Boxes.quad(pose, metal, SHAFT, light, 0, 1, 0, x - half, 0.004F, from, x - half, 0.004F, to, x + half, 0.004F, to, x + half, 0.004F, from);
                Boxes.box(pose, metal, x - half - 0.03F, 0.002F, from, x - half, 0.02F, to, ROD, light);
                Boxes.box(pose, metal, x + half, 0.002F, from, x + half + 0.03F, 0.02F, to, ROD, light);
            }

            for (int arm = -1; arm <= 1; arm++) {
                float at = (float)along + arm * 0.875F;
                Boxes.box(pose, metal, x - half, 0.005F, at - 0.2F, x + half, 0.03F, at + 0.2F, CASING, light);
            }
        }

        pose.popPose();
    }

    /** A suit that has just flown in goes down through the middle of its platform; the solid floor hides what is already below. */
    private static void landing(DressingPlatformBlockEntity platform, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        SuitDefinition suit = platform.landed(partialTick);
        if (suit == null) {
            return;
        }

        Level level = platform.getLevel();
        int light = LevelRenderer.getLightColor(level, platform.getBlockPos().above());
        float time = platform.sunk(partialTick);
        float open = Mth.clamp(Math.min(time / 0.2F, (1.0F - time) / 0.15F), 0.0F, 1.0F);
        float down = Mth.clamp((time - 0.2F) / 0.65F, 0.0F, 1.0F);
        pose.pushPose();
        pose.translate(0.5, 1.0, 0.5);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - platform.front().toYRot()));
        pose.pushPose();
        pose.scale(2.3F, 1.0F, 2.3F);
        hatch(pose, buffers.getBuffer(METAL), open, light);
        pose.popPose();
        pose.translate(0.0, -2.3F * down * down * (3.0F - 2.0F * down), 0.0);
        java.util.Map<net.minecraft.world.entity.EquipmentSlot, net.minecraft.world.item.ItemStack> pieces = SuitDisplay.pieces(suit);
        SuitDisplay.renderInCase(level, suit, SuitFit.Room.OPEN, pieces::get, 180.0F, partialTick, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(DressingPlatformBlockEntity platform) {
        return platform.part().axis() != null;
    }

    /** Two leaves folding up over a dark pit painted just above the floor; the solid floor hides the rest of the arm. */
    private static void hatch(PoseStack pose, VertexConsumer metal, float open, int light) {
        float y = 0.004F;
        Boxes.quad(pose, metal, PIT, light, 0, 1, 0, -HATCH, y, -HATCH, -HATCH, y, HATCH, HATCH, y, HATCH, HATCH, y, -HATCH);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(0.0, 0.0, side * HATCH);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(side * 105.0F * open));
            float inner = -side * HATCH;
            Boxes.box(pose, metal, -HATCH, 0.008F, Math.min(0.0F, inner), HATCH, 0.04F, Math.max(0.0F, inner), CASING, light);
            pose.popPose();
        }
    }

    private static void arm(PoseStack pose, VertexConsumer metal, ArmMotion motion, Vec3 floor, float time, int light) {
        Vec3 base = motion.base().subtract(floor);
        Vec3 elbow = motion.elbow().subtract(floor);
        Vec3 wrist = motion.wrist().subtract(floor);
        Vec3 tip = motion.tip().subtract(floor);
        Boxes.cube(pose, metal, base.add(0.0, -0.05, 0.0), 0.12F, JOINT, light);
        segment(pose, metal, base.add(0.0, -0.1, 0.0), elbow, 0.075F, light);
        Boxes.cube(pose, metal, elbow, 0.095F, JOINT, light);
        segment(pose, metal, elbow, wrist, 0.06F, light);
        Boxes.cube(pose, metal, wrist, 0.075F, JOINT, light);
        Vec3 palm = wrist.lerp(tip, 0.55);
        Boxes.bar(pose, metal, wrist, palm, 0.055F, CASING, light);
        // The bit turns while it screws; three fingers hold the piece around it.
        pose.pushPose();
        pose.translate(palm.x, palm.y, palm.z);
        pose.mulPose(new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0.0F, 1.0F, 0.0F), tip.subtract(palm).normalize().toVector3f()));
        float length = (float)tip.distanceTo(palm);
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(motion.screwing() ? time * 70.0F : 0.0F));
        Boxes.box(pose, metal, -0.018F, 0.0F, -0.018F, 0.018F, length + (motion.screwing() ? 0.05F : 0.0F), 0.018F, ROD, light);
        pose.popPose();
        float grip = Float.isNaN(motion.carried()) ? 12.0F : 28.0F;
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(120.0F * i));
            pose.translate(0.0F, 0.0F, 0.045F);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(grip));
            Boxes.box(pose, metal, -0.02F, 0.0F, -0.015F, 0.02F, length, 0.015F, CASING, light);
            pose.popPose();
        }

        pose.popPose();
    }

    /** A sleeve and the piston that slides out of it. */
    private static void segment(PoseStack pose, VertexConsumer metal, Vec3 from, Vec3 to, float half, int light) {
        double length = from.distanceTo(to);
        Vec3 sleeve = from.lerp(to, Mth.clamp(0.75 / Math.max(length, 0.01), 0.4, 0.85));
        Boxes.bar(pose, metal, from, sleeve, half, CASING, light);
        Boxes.bar(pose, metal, from, to, half * 0.6F, ROD, light);
    }

    private static void piece(
        Level level, SuitDefinition suit, SuitPiece piece, Vec3 at, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light
    ) {
        SuitPieceEntity shown = CARRIED.get(piece);
        if (shown == null || shown.level() != level) {
            shown = SuitPieceEntity.display(level, piece);
            CARRIED.put(piece, shown);
        }

        shown.show(suit, yaw);
        pose.pushPose();
        pose.translate(at.x, at.y - shown.getBbHeight() / 2.0F, at.z);
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(shown).render(shown, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }
}

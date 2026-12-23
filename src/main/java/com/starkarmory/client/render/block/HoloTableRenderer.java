package com.starkarmory.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starkarmory.StarkArmory;
import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.block.entity.HoloTableBlockEntity;
import com.starkarmory.client.armory.ClientArmory;
import com.starkarmory.client.armory.ZoneMap;
import com.starkarmory.client.render.Boxes;
import com.starkarmory.client.render.Boxes.Skin;
import com.starkarmory.client.screen.VesperTexts;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The table and, above it, the page it is on. */
public final class HoloTableRenderer implements BlockEntityRenderer<HoloTableBlockEntity> {
    private static final RenderType METAL = RenderType.entityCutoutNoCull(StarkArmory.id("textures/entity/holo_table.png"));
    private static final Skin CASING = new Skin(0.0F, 0.0F, 0.5F, 0.5F);
    private static final Skin STEEL = new Skin(0.5F, 0.0F, 1.0F, 0.5F);
    private static final Skin GLASS = new Skin(0.0F, 0.5F, 0.5F, 1.0F);
    private static final Skin LIGHT = new Skin(0.5F, 0.5F, 1.0F, 1.0F);
    private static final float TOP = 0.875F;
    private static final int BLUE = 0x5FD9FF;
    private static final int GLOW = LightTexture.FULL_BRIGHT;
    /** The real colors: only the small ones around it are made of light. */
    private static final int SUIT = 0;
    private static final int SMALL_SUIT = 0xA08FDCFF;
    private static final int SHOW_TICKS = 120;
    private static final int RING = 6;
    private static final int STEP = 2;

    public HoloTableRenderer(Context context) {
    }

    @Override
    public void render(HoloTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers, int blockLight, int overlay) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        int light = LevelRenderer.getLightColor(level, table.getBlockPos().above());
        Vec3 center = table.center().subtract(Vec3.atLowerCornerOf(table.getBlockPos()));
        float time = level.getGameTime() % 72000L + partialTick;
        pose.pushPose();
        pose.translate(center.x, 0.0, center.z);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - table.front().toYRot()));
        body(pose, buffers.getBuffer(METAL), light);
        pose.popPose();
        pose.translate(0.0F, TOP, 0.0F);
        switch (table.page()) {
            case HoloTableBlockEntity.MAP -> map(level, BlockPos.containing(table.center()), time, partialTick, pose, buffers);
            case HoloTableBlockEntity.ENERGY -> energy(table, time, pose, buffers);
            case HoloTableBlockEntity.MISSIONS -> missions(pose, buffers);
            default -> suits(level, time, partialTick, pose, buffers);
        }

        pose.popPose();
    }

    private static void body(PoseStack pose, VertexConsumer metal, int light) {
        Boxes.box(pose, metal, -0.72F, 0.0F, -0.72F, 0.72F, 0.08F, 0.72F, STEEL, light);
        Boxes.box(pose, metal, -0.55F, 0.08F, -0.55F, 0.55F, 0.62F, 0.55F, CASING, light);
        Boxes.box(pose, metal, -0.96F, 0.62F, -0.96F, 0.96F, 0.83F, 0.96F, CASING, light);
        Boxes.box(pose, metal, -0.99F, 0.83F, -0.99F, 0.99F, 0.865F, 0.99F, STEEL, light);
        Boxes.box(pose, metal, -0.86F, 0.84F, -0.86F, 0.86F, TOP, 0.86F, GLASS, GLOW);
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(90.0F * side));
            Boxes.box(pose, metal, -0.7F, 0.70F, -0.975F, 0.7F, 0.74F, -0.95F, LIGHT, GLOW);
            Boxes.box(pose, metal, -0.035F, 0.12F, -0.57F, 0.035F, 0.58F, -0.54F, LIGHT, GLOW);
            Boxes.box(pose, metal, 0.60F, 0.08F, -0.72F, 0.72F, 0.62F, -0.60F, STEEL, light);
            pose.popPose();
        }
    }

    /** One large suit in the middle, a new one every six seconds, and the next ones around it. */
    private static void suits(ClientLevel level, float time, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        List<ArmoryEntry> suits = ClientArmory.suits().stream().filter(entry -> entry.state() != ArmoryState.DESTROYED && ModSuits.byId(entry.suitId()) != null).toList();
        if (suits.isEmpty()) {
            label(pose, buffers, Component.translatable("screen.starkarmory.vesper.none"), 0.0F, 0.6F, 0.0F, 0.012F, 0xFFFFFF);
            return;
        }

        int shown = (int)(level.getGameTime() / SHOW_TICKS) % suits.size();
        ArmoryEntry entry = suits.get(shown);
        SuitDefinition suit = ModSuits.byId(entry.suitId());
        float age = time % SHOW_TICKS;
        float grown = Mth.clamp(Math.min(age, SHOW_TICKS - age) / 8.0F, 0.02F, 1.0F);
        pose.pushPose();
        pose.translate(0.0F, 0.06F, 0.0F);
        float scale = suit.mech() ? 0.68F : 1.0F;
        pose.scale(scale * grown, scale, scale * grown);
        SuitDisplay.model(level, suit, time * 1.5F % 360.0F, partialTick, pose, buffers, SUIT);
        pose.popPose();
        label(pose, buffers, Component.translatable(suit.translationKey()), 0.0F, 2.28F, 0.0F, 0.014F, 0xFFFFFF);
        label(pose, buffers, VesperTexts.state(entry), 0.0F, 2.13F, 0.0F, 0.009F, BLUE);
        for (int i = 1; i < suits.size() && i <= RING; i++) {
            SuitDefinition other = ModSuits.byId(suits.get((shown + i) % suits.size()).suitId());
            double angle = Math.toRadians(360.0 * (i - 1) / Math.min(RING, suits.size() - 1) + time * 0.25);
            pose.pushPose();
            pose.translate(Math.cos(angle) * 0.76, 0.03, Math.sin(angle) * 0.76);
            float small = other.mech() ? 0.17F : 0.24F;
            pose.scale(small, small, small);
            SuitDisplay.model(level, other, time * 1.5F % 360.0F, partialTick, pose, buffers, SMALL_SUIT);
            pose.popPose();
        }
    }

    /** The ground in relief, and where each suit is. North stays north. */
    private static void map(ClientLevel level, BlockPos center, float time, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        ZoneMap zone = ZoneMap.around(level, center);
        float cell = 1.68F / ZoneMap.SIDE;
        float up = Math.min(cell, 0.75F / Math.max(1, zone.highest() - zone.lowest()));
        VertexConsumer quads = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f at = pose.last().pose();
        for (int z = 0; z < ZoneMap.SIDE; z += STEP) {
            for (int x = 0; x < ZoneMap.SIDE; x += STEP) {
                int height = zone.height(x, z);
                if (height == ZoneMap.UNKNOWN) {
                    continue;
                }

                int rgb = zone.color(x, z);
                float x0 = (x - ZoneMap.RADIUS) * cell;
                float z0 = (z - ZoneMap.RADIUS) * cell;
                float x1 = x0 + cell * STEP;
                float z1 = z0 + cell * STEP;
                float y = 0.05F + (height - zone.lowest()) * up;
                quad(quads, at, rgb, 1.0F, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0);
                float west = edge(zone, x - STEP, z, height, up);
                float east = edge(zone, x + STEP, z, height, up);
                float north = edge(zone, x, z - STEP, height, up);
                float south = edge(zone, x, z + STEP, height, up);
                if (west < y) {
                    quad(quads, at, rgb, 0.7F, x0, y, z0, x0, west, z0, x0, west, z1, x0, y, z1);
                }

                if (east < y) {
                    quad(quads, at, rgb, 0.7F, x1, y, z1, x1, east, z1, x1, east, z0, x1, y, z0);
                }

                if (north < y) {
                    quad(quads, at, rgb, 0.55F, x1, y, z0, x1, north, z0, x0, north, z0, x0, y, z0);
                }

                if (south < y) {
                    quad(quads, at, rgb, 0.55F, x0, y, z1, x0, south, z1, x1, south, z1, x1, y, z1);
                }
            }
        }

        int away = 0;
        for (ArmoryEntry entry : ClientArmory.suits()) {
            SuitDefinition suit = ModSuits.byId(entry.suitId());
            if (suit == null || entry.state() == ArmoryState.DESTROYED || entry.state() == ArmoryState.DEPOSIT) {
                continue;
            }

            int dx = entry.pos().getX() - center.getX();
            int dz = entry.pos().getZ() - center.getZ();
            if (!entry.dimension().equals(level.dimension().location()) || Math.abs(dx) >= ZoneMap.RADIUS || Math.abs(dz) >= ZoneMap.RADIUS) {
                away++;
                continue;
            }

            int ground = zone.height(dx + ZoneMap.RADIUS, dz + ZoneMap.RADIUS);
            float y = 0.05F + Math.max(0, (ground == ZoneMap.UNKNOWN ? 0 : ground - zone.lowest())) * up;
            pose.pushPose();
            pose.translate(dx * cell, y, dz * cell);
            float small = suit.mech() ? 0.1F : 0.14F;
            pose.scale(small, small, small);
            SuitDisplay.model(level, suit, time * 2.0F % 360.0F, partialTick, pose, buffers, SUIT);
            pose.popPose();
        }

        if (away > 0) {
            label(pose, buffers, Component.translatable("screen.starkarmory.vesper.away", away), 0.0F, 1.15F, 0.0F, 0.008F, BLUE);
        }
    }

    private static float edge(ZoneMap zone, int x, int z, int height, float up) {
        int other = x < 0 || z < 0 || x >= ZoneMap.SIDE || z >= ZoneMap.SIDE ? ZoneMap.UNKNOWN : zone.height(x, z);
        return other == ZoneMap.UNKNOWN ? 0.0F : 0.05F + (Math.min(other, height) - zone.lowest()) * up;
    }

    /** One column for each reactor in range, as full as the reactor is. */
    private static void energy(HoloTableBlockEntity table, float time, PoseStack pose, MultiBufferSource buffers) {
        List<HoloTableBlockEntity.Reactor> reactors = table.reactors();
        if (reactors.isEmpty()) {
            label(pose, buffers, Component.translatable("screen.starkarmory.vesper.energy.none"), 0.0F, 0.6F, 0.0F, 0.012F, 0xFFFFFF);
            return;
        }

        float gap = 1.5F / reactors.size();
        long made = 0L;
        long spent = 0L;
        for (int i = 0; i < reactors.size(); i++) {
            HoloTableBlockEntity.Reactor reactor = reactors.get(i);
            VertexConsumer metal = buffers.getBuffer(METAL);
            made += reactor.output();
            spent += reactor.spent();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - table.front().toYRot()));
            pose.translate((i - (reactors.size() - 1) / 2.0F) * gap, 0.04F, 0.0F);
            float half = Math.min(0.16F, gap * 0.36F);
            Boxes.box(pose, metal, -half - 0.03F, 0.0F, -half - 0.03F, half + 0.03F, 0.04F, half + 0.03F, STEEL, GLOW);
            Boxes.box(pose, metal, -half - 0.03F, 1.04F, -half - 0.03F, half + 0.03F, 1.08F, half + 0.03F, STEEL, GLOW);
            for (int corner = 0; corner < 4; corner++) {
                float x = (corner & 1) == 0 ? -half : half;
                float z = corner < 2 ? -half : half;
                Boxes.box(pose, metal, x - 0.012F, 0.04F, z - 0.012F, x + 0.012F, 1.04F, z + 0.012F, STEEL, GLOW);
            }

            float level = Math.max(0.01F, reactor.ratio());
            float beat = 1.0F - 0.04F * (0.5F + 0.5F * Mth.sin(time * 0.15F + i));
            Boxes.box(pose, metal, -half * 0.8F * beat, 0.04F, -half * 0.8F * beat, half * 0.8F * beat, 0.04F + level, half * 0.8F * beat, LIGHT, GLOW);
            label(pose, buffers, Component.literal(Math.round(reactor.ratio() * 100.0F) + "%"), 0.0F, 1.2F, 0.0F, 0.009F, 0xFFFFFF);
            pose.popPose();
        }

        label(pose, buffers, Component.translatable("screen.starkarmory.vesper.energy.flow", VesperTexts.amount(made), VesperTexts.amount(spent)), 0.0F, 1.5F, 0.0F, 0.01F, BLUE);
    }

    private static void missions(PoseStack pose, MultiBufferSource buffers) {
        List<Component> lines = VesperTexts.missions();
        float y = 1.75F;
        for (int i = 0; i < lines.size(); i++) {
            // The goal is long: over the table it goes on more lines.
            for (net.minecraft.network.chat.FormattedText part : Minecraft.getInstance().font.getSplitter().splitLines(lines.get(i), 190, net.minecraft.network.chat.Style.EMPTY)) {
                label(pose, buffers, Component.literal(part.getString()), 0.0F, y, 0.0F, i == 0 ? 0.013F : 0.009F, i == 0 ? BLUE : 0xFFFFFF);
                y -= i == 0 ? 0.2F : 0.12F;
            }
        }
    }

    private static void quad(
        VertexConsumer quads, Matrix4f at, int rgb, float light,
        float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz
    ) {
        int r = (int)((rgb >> 16 & 0xFF) * light);
        int g = (int)((rgb >> 8 & 0xFF) * light);
        int b = (int)((rgb & 0xFF) * light);
        quads.vertex(at, ax, ay, az).color(r, g, b, 215).endVertex();
        quads.vertex(at, bx, by, bz).color(r, g, b, 215).endVertex();
        quads.vertex(at, cx, cy, cz).color(r, g, b, 215).endVertex();
        quads.vertex(at, dx, dy, dz).color(r, g, b, 215).endVertex();
    }

    /** Always turned to whoever reads. */
    private static void label(PoseStack pose, MultiBufferSource buffers, Component text, float x, float y, float z, float size, int rgb) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(x, y, z);
        Matrix4f here = pose.last().pose();
        // The view is already turned: from here the reader is straight ahead.
        org.joml.Vector3f at = here.getTranslation(new org.joml.Vector3f());
        PoseStack flat = new PoseStack();
        flat.translate(at.x, at.y, at.z);
        flat.scale(size, -size, -size);
        mc.font.drawInBatch(text, -mc.font.width(text) / 2.0F, 0.0F, 0xFF000000 | rgb, false, flat.last().pose(), buffers, Font.DisplayMode.NORMAL, 0x50081018, GLOW);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    @Override
    public boolean shouldRenderOffScreen(HoloTableBlockEntity table) {
        return true;
    }
}

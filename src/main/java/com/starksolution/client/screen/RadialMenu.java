package com.starksolution.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.starksolution.client.hud.HudWidgets;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public final class RadialMenu {
    private static final float SLICE_GAP = 0.03F;

    private RadialMenu() {
    }

    public static float angle(int index, int count) {
        return (float) (-Math.PI / 2) + index * (float) (Math.PI * 2) / count;
    }

    public static void drawSlices(GuiGraphics graphics, int cx, int cy, int count, int hovered, int color, int inner, int outer, boolean[] dimmed) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f matrix = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float slice = (float) (Math.PI * 2) / count;

        for (int i = 0; i < count; i++) {
            boolean dim = dimmed != null && i < dimmed.length && dimmed[i];
            int argb = i == hovered ? HudWidgets.argb(color, dim ? 80 : 144) : (dim ? -2146956788 : -1609559016);
            float from = (float) (-Math.PI / 2) + (i - 0.5F) * slice + 0.03F;
            float to = (float) (-Math.PI / 2) + (i + 0.5F) * slice - 0.03F;
            ring(buffer, matrix, cx, cy, from, to, inner, outer, argb);
        }

        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.disableBlend();
    }

    private static void ring(BufferBuilder buffer, Matrix4f matrix, int cx, int cy, float from, float to, int inner, int outer, int argb) {
        float a = (argb >>> 24) / 255.0F;
        float r = (argb >> 16 & 0xFF) / 255.0F;
        float g = (argb >> 8 & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;
        int steps = Math.max(4, Mth.ceil((to - from) / 0.1F));

        for (int s = 0; s < steps; s++) {
            float t0 = from + (to - from) * s / steps;
            float t1 = from + (to - from) * (s + 1) / steps;
            float ix0 = cx + Mth.cos(t0) * inner;
            float iy0 = cy + Mth.sin(t0) * inner;
            float ox0 = cx + Mth.cos(t0) * outer;
            float oy0 = cy + Mth.sin(t0) * outer;
            float ix1 = cx + Mth.cos(t1) * inner;
            float iy1 = cy + Mth.sin(t1) * inner;
            float ox1 = cx + Mth.cos(t1) * outer;
            float oy1 = cy + Mth.sin(t1) * outer;
            buffer.vertex(matrix, ix0, iy0, 0.0F).color(r, g, b, a).endVertex();
            buffer.vertex(matrix, ox1, oy1, 0.0F).color(r, g, b, a).endVertex();
            buffer.vertex(matrix, ox0, oy0, 0.0F).color(r, g, b, a).endVertex();
            buffer.vertex(matrix, ix0, iy0, 0.0F).color(r, g, b, a).endVertex();
            buffer.vertex(matrix, ix1, iy1, 0.0F).color(r, g, b, a).endVertex();
            buffer.vertex(matrix, ox1, oy1, 0.0F).color(r, g, b, a).endVertex();
        }
    }

    public static int hover(double mouseX, double mouseY, int cx, int cy, int count, int inner, int current) {
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        if (!(dx * dx + dy * dy < inner * inner * 0.5) && count > 0) {
            double slice = (Math.PI * 2) / count;
            double angle = Math.atan2(dy, dx) + (Math.PI / 2) + slice / 2.0;
            angle = (angle % (Math.PI * 2) + (Math.PI * 2)) % (Math.PI * 2);
            return Math.min(count - 1, (int)(angle / slice));
        } else {
            return current;
        }
    }

    public static boolean isHeld(Minecraft minecraft, KeyMapping mapping) {
        Key key = mapping.getKey();
        long window = minecraft.getWindow().getWindow();
        return key.getType() == Type.MOUSE
            ? GLFW.glfwGetMouseButton(window, key.getValue()) == 1
            : key.getValue() != InputConstants.UNKNOWN.getValue() && InputConstants.isKeyDown(window, key.getValue());
    }
}

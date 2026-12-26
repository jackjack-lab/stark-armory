package com.starksolution.client.hud;

import com.starksolution.block.entity.ArcReactorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** Next to the crosshair: what the reactor block under it is part of, and how full it is. */
public final class ReactorLook {
    private ReactorLook() {
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.options.hideGui || mc.screen != null || !(mc.hitResult instanceof BlockHitResult hit)
            || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof ArcReactorBlockEntity looked)
            || !(mc.level.getBlockEntity(looked.lead()) instanceof ArcReactorBlockEntity lead) || lead.status().capacity() == 0) {
            return;
        }

        ArcReactorBlockEntity.Status status = lead.status();
        Vec3i size = lead.shownSize() == null ? new Vec3i(1, 1, 1) : lead.shownSize();
        int x = width / 2 + 12;
        int y = height / 2 + 8;
        int color = HudWidgets.levelColor(status.percent() / 100.0F, 0x9FE8FF);
        int blocks = size.getX() * size.getY() * size.getZ();
        String shape = ArcReactorBlockEntity.size(size.getX(), size.getY(), size.getZ());
        graphics.drawString(mc.font, Component.translatable("hud.starkarmory.reactor_shape", shape, blocks), x, y, 0xFFFFFFFF, true);
        graphics.drawString(mc.font, Component.translatable("hud.starkarmory.reactor_power", status.capacity() / 1000, status.output()), x, y + 10, HudWidgets.argb(0xFFFFFF, 200), true);
        y += 10;
        graphics.fill(x, y + 12, x + 82, y + 16, HudWidgets.argb(0, 140));
        graphics.fill(x + 1, y + 13, x + 1 + Math.round(status.percent() * 0.8F), y + 15, HudWidgets.argb(color, 240));
        graphics.drawString(mc.font, Component.translatable("hud.starkarmory.reactor_charge", status.percent()), x + 86, y + 10, HudWidgets.argb(color, 255), true);
    }
}

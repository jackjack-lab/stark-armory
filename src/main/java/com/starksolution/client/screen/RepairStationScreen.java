package com.starksolution.client.screen;

import net.minecraft.world.item.ItemStack;
import java.util.List;
import com.starksolution.block.entity.RepairStationBlockEntity;
import com.starksolution.menu.RepairStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class RepairStationScreen extends AbstractContainerScreen<RepairStationMenu> {
    private static final String[] STATUS_KEYS = new String[]{"idle", "repairing", "no_energy", "no_material", "done"};

    public RepairStationScreen(RepairStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 176;
        this.inventoryLabelY = 83;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
        List<ItemStack> materials = RepairStationBlockEntity.materials();
        for (int i = 0; i < materials.size(); i++) {
            int x = this.leftPos + this.imageWidth + 6;
            int y = this.topPos + 28 + i * 20;
            if (mouseX >= x && mouseX < x + 60 && mouseY >= y && mouseY < y + 18) {
                ItemStack material = materials.get(i);
                int percent = Math.round(RepairStationBlockEntity.value(material) * 100.0F);
                graphics.renderComponentTooltip(this.font, List.of(material.getHoverName(), Component.translatable("screen.starkarmory.repair.mends", percent)), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        HoloStyle.window(graphics, x, y, this.imageWidth, this.imageHeight);
        HoloStyle.slot(graphics, x + 56, y + 32);
        HoloStyle.slot(graphics, x + 104, y + 32);
        boolean repairing = this.menu.status() == 1;
        float pulse = repairing && this.minecraft != null && this.minecraft.level != null ? (float)(this.minecraft.level.getGameTime() % 20L) / 20.0F : 0.0F;
        HoloStyle.arrow(graphics, x + 56 + 21, y + 32, pulse);
        HoloStyle.playerInventory(graphics, x + 8, y + 94);
        // To the right: what mends it, and how many of each would do it alone.
        List<ItemStack> materials = RepairStationBlockEntity.materials();
        ItemStack piece = this.menu.getSlot(0).getItem();
        HoloStyle.window(graphics, x + this.imageWidth + 2, y, 74, 32 + materials.size() * 20);
        graphics.drawString(this.font, Component.translatable("screen.starkarmory.repair.needs"), x + this.imageWidth + 7, y + 6, -11544321, false);
        graphics.drawString(this.font, Component.translatable("screen.starkarmory.repair.one_of"), x + this.imageWidth + 7, y + 16, -8743260, false);
        for (int i = 0; i < materials.size(); i++) {
            int rowY = y + 29 + i * 20;
            graphics.renderItem(materials.get(i), x + this.imageWidth + 7, rowY);
            String count = piece.isEmpty() ? "-" : "\u00d7 " + RepairStationBlockEntity.needed(piece, materials.get(i));
            graphics.drawString(this.font, count, x + this.imageWidth + 28, rowY + 4, -2558721, false);
        }

        HoloStyle.bar(graphics, x + 8, y + 66, 76, 5, this.menu.integrity() / 1000.0F, -10682486);
        HoloStyle.bar(graphics, x + 92, y + 66, 76, 5, this.menu.energy() / 1000.0F, -11544321);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, -11544321, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -8743260, false);
        graphics.drawString(this.font, Component.translatable("screen.starkarmory.repair.integrity", this.menu.integrity() / 10), 8, 55, -10682486, false);
        graphics.drawString(this.font, Component.translatable("screen.starkarmory.repair.energy", this.menu.energy() / 10), 92, 55, -11544321, false);
        int status = this.menu.status();
        String key = status >= 0 && status < STATUS_KEYS.length ? STATUS_KEYS[status] : "idle";
        int color = status != 2 && status != 3 ? -2558721 : -42417;
        graphics.drawString(this.font, Component.translatable("screen.starkarmory.repair.status." + key), 8, 18, color, false);
    }
}

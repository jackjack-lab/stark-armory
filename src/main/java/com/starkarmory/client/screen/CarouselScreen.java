package com.starkarmory.client.screen;

import com.starkarmory.block.CarouselBlock;
import com.starkarmory.block.entity.CarouselBlockEntity;
import com.starkarmory.block.entity.HallOfArmorBlockEntity;
import com.starkarmory.network.CarouselPacket;
import com.starkarmory.network.CarouselPacket.Action;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.energy.SuitEnergy;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** The six seats: which one to bring to the front, and what to do with the suit on it. */
public class CarouselScreen extends Screen {
    private static final int WIDTH = 286;
    private static final int HEIGHT = 178;
    private static final int ROW = 24;
    private final BlockPos middle;
    private int left;
    private int top;

    private CarouselScreen(BlockPos middle) {
        super(Component.translatable("block.starkarmory.carousel"));
        this.middle = middle;
    }

    public static void open(BlockPos middle) {
        Minecraft.getInstance().setScreen(new CarouselScreen(middle));
    }

    @Nullable
    private CarouselBlockEntity carousel() {
        return this.minecraft != null && this.minecraft.level != null && this.minecraft.level.getBlockEntity(this.middle) instanceof CarouselBlockEntity carousel ? carousel : null;
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        for (int i = 0; i < CarouselBlock.SEATS; i++) {
            int y = this.top + 28 + i * ROW;
            this.button(Action.FRONT, i, this.left + 118, y);
            this.button(Action.WEAR, i, this.left + 171, y);
            this.button(Action.STORE, i, this.left + 224, y);
        }
    }

    private void button(Action action, int seat, int x, int y) {
        this.addRenderableWidget(
            Button.builder(Component.translatable("screen.starkarmory.carousel." + action.name().toLowerCase(java.util.Locale.ROOT)), pressed -> {
                ModNetwork.sendToServer(new CarouselPacket(this.middle, action, seat));
                this.onClose();
            }).bounds(x, y, 51, 18).build()
        );
    }

    @Override
    public void tick() {
        if (this.carousel() == null) {
            this.onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        HoloStyle.window(graphics, this.left, this.top, WIDTH, HEIGHT);
        graphics.drawString(this.font, this.title, this.left + 8, this.top + 7, HoloStyle.ACCENT, false);
        HoloStyle.panel(graphics, this.left + 6, this.top + 22, WIDTH - 12, HEIGHT - 29);
        CarouselBlockEntity carousel = this.carousel();
        for (int i = 0; carousel != null && i < CarouselBlock.SEATS; i++) {
            HallOfArmorBlockEntity seat = carousel.seat(i);
            boolean empty = seat == null || seat.rack().isEmpty();
            int y = this.top + 28 + i * ROW;
            Component name = empty ? Component.translatable("screen.starkarmory.carousel.empty") : Component.translatable(seat.rack().suit().translationKey());
            boolean front = i == carousel.position();
            graphics.drawString(this.font, (front ? "> " : "") + this.font.plainSubstrByWidth(name.getString(), front ? 90 : 100), this.left + 12, y + 1, front ? HoloStyle.ACCENT : empty ? HoloStyle.MUTED : HoloStyle.TEXT, false);
            ItemStack chest = empty ? ItemStack.EMPTY : seat.rack().get(EquipmentSlot.CHEST);
            if (!chest.isEmpty()) {
                HoloStyle.bar(graphics, this.left + 12, y + 12, 96, 3, SuitEnergy.ratio(chest), HoloStyle.GOOD);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }
}

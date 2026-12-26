package com.starksolution.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Does nothing on a click: it has to be held until it is full. */
final class HoldButton extends AbstractButton {
    private final int ticks;
    private final Runnable started;
    private final Runnable done;
    private int held = -1;

    HoldButton(int x, int y, int width, int height, Component text, int ticks, Runnable started, Runnable done) {
        super(x, y, width, height, text);
        this.ticks = ticks;
        this.started = started;
        this.done = done;
    }

    @Override
    public void onPress() {
        if (this.held < 0) {
            this.held = 0;
            this.started.run();
        }
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        this.held = -1;
    }

    void tick() {
        if (this.held >= 0) {
            if (!this.active || !this.isHovered()) {
                this.held = -1;
            } else if (++this.held > this.ticks) {
                this.held = -1;
                this.done.run();
            }
        }
    }

    /** Only the mouse can hold it. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return false;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = this.getX();
        int y = this.getY();
        graphics.fill(x, y, x + this.width, y + this.height, this.active ? 0xFF3A1212 : 0xFF1C1A20);
        if (this.held > 0) {
            graphics.fill(x, y, x + Math.round(this.width * Math.min(1.0F, (this.held + partialTick) / this.ticks)), y + this.height, 0xFFC8281E);
        }

        graphics.renderOutline(x, y, this.width, this.height, this.active ? (this.isHoveredOrFocused() ? 0xFFFFFFFF : HoloStyle.BAD) : 0xFF4A4650);
        graphics.drawCenteredString(Minecraft.getInstance().font, this.getMessage(), x + this.width / 2, y + (this.height - 8) / 2, this.active ? 0xFFFFD8D0 : 0xFF7A7680);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}

package com.starkarmory.client.screen;

import com.starkarmory.armory.SuitDeposit;
import com.starkarmory.network.DepositActionPacket;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The suits waiting in the deposit, each with its two ways out. */
public class DepositScreen extends Screen {
    private static final int WIDTH = 260;
    private static final int HEIGHT = 176;
    private static final int ROW = 24;
    private static final int ROWS = 5;
    private final List<SuitDeposit.Line> lines;
    private int scroll;
    private int left;
    private int top;

    public DepositScreen(List<SuitDeposit.Line> lines) {
        super(Component.translatable("screen.starkarmory.deposit"));
        this.lines = lines;
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;

        for (int i = 0; i < ROWS && this.scroll + i < this.lines.size(); i++) {
            SuitDeposit.Line line = this.lines.get(this.scroll + i);
            int y = this.top + 39 + i * ROW;
            if (line.away()) {
                this.button("screen.starkarmory.deposit.recall", line, true, this.left + 201, y);
                continue;
            }

            Button toCase = this.button("screen.starkarmory.deposit.to_case", line, true, this.left + 148, y);
            toCase.active = line.whole();
            this.button("screen.starkarmory.deposit.take", line, false, this.left + 201, y);
        }
    }

    private Button button(String key, SuitDeposit.Line line, boolean toCase, int x, int y) {
        return this.addRenderableWidget(
            Button.builder(Component.translatable(key), button -> ModNetwork.sendToServer(new DepositActionPacket(line.id(), toCase))).bounds(x, y, 50, 18).build()
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        this.scroll = Mth.clamp(this.scroll - (int)Math.signum(delta), 0, Math.max(0, this.lines.size() - ROWS));
        this.rebuildWidgets();
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        HoloStyle.window(graphics, this.left, this.top, WIDTH, HEIGHT);
        graphics.drawString(this.font, this.title, this.left + 8, this.top + 7, HoloStyle.ACCENT, false);
        Component header = Component.translatable(this.lines.isEmpty() ? "screen.starkarmory.deposit.empty" : "screen.starkarmory.deposit.count", this.lines.size());
        graphics.drawString(this.font, header, this.left + 8, this.top + 19, HoloStyle.MUTED, false);
        HoloStyle.panel(graphics, this.left + 6, this.top + 32, WIDTH - 12, HEIGHT - 40);

        for (int i = 0; i < ROWS && this.scroll + i < this.lines.size(); i++) {
            SuitDeposit.Line line = this.lines.get(this.scroll + i);
            SuitDefinition suit = ModSuits.byId(line.suitId());
            Component name = suit == null ? Component.literal(line.suitId()) : Component.translatable(suit.translationKey());
            int y = this.top + 39 + i * ROW;
            graphics.drawString(this.font, this.font.plainSubstrByWidth(name.getString(), 132), this.left + 12, y, HoloStyle.TEXT, false);
            graphics.drawString(this.font, Component.translatable("screen.starkarmory.deposit.pieces", line.pieces()), this.left + 12, y + 10, HoloStyle.MUTED, false);
            if (line.away()) {
                graphics.drawString(this.font, this.font.plainSubstrByWidth(line.where().getString(), 132), this.left + 66, y + 10, HoloStyle.WARN, false);
                continue;
            }

            HoloStyle.bar(graphics, this.left + 66, y + 10, 72, 3, line.energy() / 1000.0F, HoloStyle.GOOD);
            HoloStyle.bar(graphics, this.left + 66, y + 15, 72, 3, line.integrity() / 1000.0F, HoloStyle.WARN);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }
}

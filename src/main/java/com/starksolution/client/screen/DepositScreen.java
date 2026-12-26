package com.starksolution.client.screen;

import com.starksolution.armory.Depot;
import com.starksolution.armory.SuitDeposit;
import com.starksolution.network.DepositActionPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** The suits waiting in the deposit, how long they still have to, and their two ways out. */
public class DepositScreen extends Screen {
    private static final int WIDTH = 270;
    private static final int HEIGHT = 226;
    private static final int LIST = 34;
    private static final int ROW = 24;
    private static final int ROWS = 5;
    private final List<SuitDeposit.Line> lines;
    private final int minerals;
    private final int needed;
    private int age;
    private int scroll;
    private int left;
    private int top;

    public DepositScreen(List<SuitDeposit.Line> lines, int minerals, int needed) {
        super(Component.translatable("screen.starkarmory.deposit"));
        this.lines = lines;
        this.minerals = minerals;
        this.needed = needed;
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;

        for (int i = 0; i < ROWS && this.scroll + i < this.lines.size(); i++) {
            SuitDeposit.Line line = this.lines.get(this.scroll + i);
            int y = this.top + LIST + 4 + i * ROW;
            if (line.away()) {
                this.button("screen.starkarmory.deposit.recall", line, true, this.left + 211, y);
                continue;
            }

            Button toCase = this.button("screen.starkarmory.deposit.to_case", line, true, this.left + 158, y);
            toCase.active = line.whole() && this.left(line) == 0;
            this.button("screen.starkarmory.deposit.take", line, false, this.left + 211, y).active = this.left(line) == 0;
        }

        Button load = this.addRenderableWidget(
            Button.builder(Component.translatable("screen.starkarmory.deposit.load"), button -> ModNetwork.sendToServer(new DepositActionPacket(SuitDeposit.MINERALS, false)))
                .bounds(this.left + WIDTH - 106, this.top + 8, 98, 18)
                .tooltip(Tooltip.create(Component.translatable("screen.starkarmory.deposit.load.tip")))
                .build()
        );
        load.active = this.needed > 0;
    }

    private int left(SuitDeposit.Line line) {
        return Math.max(0, line.delay() - this.age);
    }

    private Button button(String key, SuitDeposit.Line line, boolean toCase, int x, int y) {
        return this.addRenderableWidget(
            Button.builder(Component.translatable(key), button -> ModNetwork.sendToServer(new DepositActionPacket(line.id(), toCase))).bounds(x, y, 50, 18).tooltip(Tooltip.create(Component.translatable(key + ".tooltip"))).build()
        );
    }

    @Override
    public void tick() {
        this.age++;
        // The buttons light up when the time is over.
        if (this.lines.stream().anyMatch(line -> line.delay() == this.age)) {
            this.rebuildWidgets();
        }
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
        int titleEnd = graphics.drawString(this.font, this.title, this.left + 8, this.top + 7, HoloStyle.ACCENT, false);
        int covered = this.minerals + this.needed == 0 ? 0 : 100 * this.minerals / (this.minerals + this.needed);
        Component repairs = this.needed == 0 && this.minerals == 0
            ? Component.translatable("screen.starkarmory.deposit.mended")
            : Component.translatable("screen.starkarmory.deposit.minerals", covered);
        Component header = Component.translatable(this.lines.isEmpty() ? "screen.starkarmory.deposit.empty" : "screen.starkarmory.deposit.count", this.lines.size());
        graphics.drawString(this.font, header, titleEnd + 8, this.top + 7, HoloStyle.MUTED, false);
        graphics.drawString(this.font, repairs, this.left + 8, this.top + 19, HoloStyle.MUTED, false);
        HoloStyle.panel(graphics, this.left + 6, this.top + LIST - 3, WIDTH - 12, ROWS * ROW + 6);

        for (int i = 0; i < ROWS && this.scroll + i < this.lines.size(); i++) {
            SuitDeposit.Line line = this.lines.get(this.scroll + i);
            SuitDefinition suit = ModSuits.byId(line.suitId());
            Component name = suit == null ? Component.literal(line.suitId()) : Component.translatable(suit.translationKey());
            int y = this.top + LIST + 4 + i * ROW;
            graphics.drawString(this.font, this.font.plainSubstrByWidth(name.getString(), 142), this.left + 12, y, HoloStyle.TEXT, false);
            if (line.away()) {
                graphics.drawString(this.font, Component.translatable("screen.starkarmory.deposit.pieces", line.pieces()), this.left + 12, y + 10, HoloStyle.MUTED, false);
                graphics.drawString(this.font, this.font.plainSubstrByWidth(line.where().getString(), 132), this.left + 66, y + 10, HoloStyle.WARN, false);
                continue;
            }

            int wait = this.left(line);
            Component state = wait > 0
                ? Component.translatable("screen.starkarmory.deposit.wait", Depot.clock(wait))
                : line.whole() ? Component.translatable("screen.starkarmory.deposit.ready") : Component.translatable("screen.starkarmory.deposit.pieces", line.pieces());
            graphics.drawString(this.font, state, this.left + 12, y + 10, wait > 0 ? HoloStyle.WARN : HoloStyle.GOOD, false);
            HoloStyle.bar(graphics, this.left + 100, y + 10, 52, 3, line.energy() / 1000.0F, HoloStyle.GOOD);
            HoloStyle.bar(graphics, this.left + 100, y + 15, 52, 3, line.integrity() / 1000.0F, HoloStyle.WARN);
        }

        int y = this.top + LIST + ROWS * ROW + 9;
        for (FormattedCharSequence row : this.font.split(Component.translatable("screen.starkarmory.deposit.help"), WIDTH - 18)) {
            graphics.drawString(this.font, row, this.left + 9, y, HoloStyle.MUTED, false);
            y += 10;
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }
}

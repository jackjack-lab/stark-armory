package com.starksolution.client.screen;

import com.starksolution.block.entity.PrototypeBenchBlockEntity;
import com.starksolution.client.hud.ClientGadgets;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.GadgetTrials;
import com.starksolution.network.BuildGadgetPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.research.MaterialCost;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The five designs on the left, what the chosen one takes on the right. */
public class PrototypeBenchScreen extends Screen {
    private static final int WIDTH = 296;
    private static final int HEIGHT = 164;
    private static final int ROW = 24;
    private final BlockPos bench;
    private Gadget chosen = Gadget.PULSE_GLOVE;
    private Button build;
    private int left;
    private int top;

    public PrototypeBenchScreen(BlockPos bench) {
        super(Component.translatable("block.starkarmory.prototype_bench"));
        this.bench = bench;
    }

    public static void open(BlockPos bench) {
        Minecraft.getInstance().setScreen(new PrototypeBenchScreen(bench));
    }

    public void choose(Gadget gadget) {
        this.chosen = gadget;
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        this.build = this.addRenderableWidget(
            Button.builder(Component.translatable("screen.starkarmory.bench.build"), button -> ModNetwork.sendToServer(new BuildGadgetPacket(this.bench, this.chosen)))
                .bounds(this.left + 208, this.top + 136, 80, 20)
                .tooltip(Tooltip.create(Component.translatable("screen.starkarmory.bench.build.tooltip")))
                .build()
        );
    }

    private int energy() {
        return this.minecraft.level.getBlockEntity(this.bench) instanceof PrototypeBenchBlockEntity entity ? entity.energy().getEnergyStored() : 0;
    }

    private boolean ready() {
        return this.minecraft.player.getAbilities().instabuild
            || this.energy() >= Gadget.BUILD_ENERGY && this.chosen.cost().stream().allMatch(cost -> GadgetTrials.count(this.minecraft.player.getInventory(), cost) >= cost.count());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (!(this.minecraft.level.getBlockEntity(this.bench) instanceof PrototypeBenchBlockEntity)) {
            this.onClose();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = (int)Math.floor((mouseY - this.top - 24) / ROW);
        if (mouseX >= this.left + 6 && mouseX < this.left + 132 && row >= 0 && row < Gadget.values().length) {
            this.chosen = Gadget.values()[row];
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        HoloStyle.window(graphics, this.left, this.top, WIDTH, HEIGHT);
        graphics.drawString(this.font, this.title, this.left + 8, this.top + 8, HoloStyle.ACCENT, false);
        for (Gadget gadget : Gadget.values()) {
            int y = this.top + 24 + gadget.ordinal() * ROW;
            HoloStyle.panel(graphics, this.left + 6, y, 126, ROW - 2);
            if (gadget == this.chosen) {
                graphics.fill(this.left + 6, y, this.left + 8, y + ROW - 2, HoloStyle.ACCENT);
            }

            ItemStack icon = gadget.result();
            graphics.renderItem(icon, this.left + 11, y + 3);
            String name = this.font.plainSubstrByWidth(icon.getHoverName().getString(), 98);
            graphics.drawString(this.font, name, this.left + 31, y + 3, HoloStyle.TEXT, false);
            HoloStyle.bar(graphics, this.left + 31, y + 14, 92, 3, Math.min(1.0F, ClientGadgets.trials(gadget) / 3.0F), HoloStyle.GOOD);
        }

        int x = this.left + 140;
        int y = this.top + 26;
        for (var line : this.font.split(Component.translatable("tooltip.starkarmory." + this.chosen.id()), WIDTH - 148)) {
            graphics.drawString(this.font, line, x, y, HoloStyle.TEXT, false);
            y += 10;
        }

        graphics.drawString(this.font, ClientGadgets.status(this.chosen), x, y + 2, 0xFFFFFFFF, false);
        y += 18;
        List<MaterialCost> cost = this.chosen.cost();
        for (int i = 0; i < cost.size(); i++) {
            MaterialCost each = cost.get(i);
            int have = GadgetTrials.count(this.minecraft.player.getInventory(), each);
            int cx = x + i % 2 * 74;
            int cy = y + i / 2 * 20;
            graphics.renderItem(each.display(this.minecraft.level.getGameTime()), cx, cy);
            graphics.drawString(this.font, have + "/" + each.count(), cx + 20, cy + 5, have >= each.count() ? HoloStyle.GOOD : HoloStyle.WARN, false);
        }

        int stored = this.energy();
        HoloStyle.bar(graphics, x, this.top + 148, 60, 4, (float)stored / 50000.0F, stored >= Gadget.BUILD_ENERGY ? HoloStyle.GOOD : HoloStyle.WARN);
        graphics.drawString(this.font, stored / 1000 + "/" + Gadget.BUILD_ENERGY / 1000 + " kFE", x, this.top + 137, HoloStyle.MUTED, false);
        this.build.active = this.ready();
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}

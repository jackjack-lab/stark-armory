package com.starksolution.client.screen;

import com.starksolution.client.research.ClientResearch;
import com.starksolution.menu.StarkWorkbenchMenu;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.WorkbenchActionPacket;
import com.starksolution.research.Fabrication;
import com.starksolution.research.MaterialCost;
import com.starksolution.research.Materials;
import com.starksolution.research.ResearchProject;
import com.starksolution.research.ResearchProjects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class StarkWorkbenchScreen extends AbstractContainerScreen<StarkWorkbenchMenu> {
    private static final int LIST_X = 6;
    private static final int LIST_Y = 18;
    private static final int LIST_WIDTH = 104;
    private static final int ROW_HEIGHT = 18;
    private static final int ROWS = 12;
    private static final int DETAIL_X = 116;
    private static final int DETAIL_Y = 18;
    private static final int DETAIL_WIDTH = 162;
    private static final int DETAIL_HEIGHT = 76;
    private static final int ICONS_Y = 43;
    private static final int ICON_STEP = 20;
    private final List<ResearchProject> projects;
    private int scroll;
    @Nullable
    private ResearchProject selected;
    private Button researchButton;

    public StarkWorkbenchScreen(StarkWorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 284;
        this.imageHeight = 248;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 116;
        this.inventoryLabelY = 157;
        this.projects = ResearchProjects.all().stream().filter(p -> !menu.crude() || p.crude()).toList();
    }

    @Override
    protected void init() {
        super.init();
        this.researchButton = this.addRenderableWidget(
            Button.builder(Component.translatable("screen.starkarmory.workbench.research"), b -> this.send(1))
                .bounds(this.leftPos + 116 + 162 - 58, this.topPos + 18 + 45, 56, 16)
                .tooltip(Tooltip.create(Component.translatable("screen.starkarmory.workbench.research.tooltip")))
                .build()
        );
        if (this.selected == null) {
            this.selected = this.initialSelection();
        }

        this.scrollTo(this.selected);
        this.updateButton();
    }

    @Nullable
    private ResearchProject initialSelection() {
        ResearchProject active = this.menu.activeProject();
        if (active != null && this.projects.contains(active)) {
            return active;
        }

        for (ResearchProject project : this.projects) {
            if (this.status(project) == StarkWorkbenchScreen.Status.AVAILABLE) {
                return project;
            }
        }

        return this.projects.isEmpty() ? null : this.projects.get(0);
    }

    private void scrollTo(@Nullable ResearchProject project) {
        int index = project == null ? -1 : this.projects.indexOf(project);
        if (index >= 0 && (index < this.scroll || index >= this.scroll + 12)) {
            this.scroll = Mth.clamp(index - 6, 0, this.maxScroll());
        }
    }

    private int maxScroll() {
        return Math.max(0, this.projects.size() - 12);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.updateButton();
    }

    private void updateButton() {
        if (this.researchButton != null) {
            StarkWorkbenchScreen.Status status = this.selected == null ? StarkWorkbenchScreen.Status.LOCKED : this.status(this.selected);
            this.researchButton.visible = status != StarkWorkbenchScreen.Status.RESEARCHED;
            this.researchButton.active = status == StarkWorkbenchScreen.Status.AVAILABLE && this.menu.activeProject() == null;
        }
    }

    private StarkWorkbenchScreen.Status status(ResearchProject project) {
        if (ClientResearch.isUnlocked(project)) {
            return StarkWorkbenchScreen.Status.RESEARCHED;
        } else if (project == this.menu.activeProject()) {
            return StarkWorkbenchScreen.Status.ACTIVE;
        } else if (project.blueprintOnly()) {
            return StarkWorkbenchScreen.Status.BLUEPRINT;
        } else {
            return ClientResearch.canResearch(project) ? StarkWorkbenchScreen.Status.AVAILABLE : StarkWorkbenchScreen.Status.LOCKED;
        }
    }

    private Component statusText(ResearchProject project, StarkWorkbenchScreen.Status status) {
        return switch (status) {
            case RESEARCHED -> Component.translatable("screen.starkarmory.workbench.researched");
            case ACTIVE -> Component.translatable("screen.starkarmory.workbench.in_progress", this.menu.progress() / 10);
            case AVAILABLE -> Component.translatable("screen.starkarmory.workbench.available");
            case BLUEPRINT -> Component.translatable("screen.starkarmory.workbench.blueprint_only");
            case LOCKED -> Component.translatable("screen.starkarmory.workbench.requires", this.missingRequirements(project));
        };
    }

    private Component missingRequirements(ResearchProject project) {
        MutableComponent names = Component.empty();
        boolean first = true;

        for (ResourceLocation id : project.requires()) {
            ResearchProject required = ResearchProjects.get(id);
            if (required != null && !ClientResearch.isUnlocked(required)) {
                if (!first) {
                    names.append(", ");
                }

                names.append(required.name());
                first = false;
            }
        }

        return names;
    }

    private List<ItemStack> inputs() {
        List<ItemStack> stacks = new ArrayList<>(9);

        for (int i = 0; i < 9; i++) {
            stacks.add(this.menu.getSlot(i).getItem());
        }

        // The bench takes the rest from the bag by itself.
        if (this.minecraft != null && this.minecraft.player != null) {
            stacks.addAll(this.minecraft.player.getInventory().items);
        }

        return stacks;
    }

    private void send(int action) {
        if (this.selected != null) {
            ModNetwork.sendToServer(new WorkbenchActionPacket(this.menu.containerId, this.selected.id(), action));
        }
    }

    private void click() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private int rowAt(double mouseX, double mouseY) {
        int x = this.leftPos + 6;
        int y = this.topPos + 18;
        if (!(mouseX < x) && !(mouseX >= x + 104 - 4) && !(mouseY < y) && !(mouseY >= y + 216)) {
            int index = this.scroll + (int)((mouseY - y) / 18.0);
            return index < this.projects.size() ? index : -1;
        } else {
            return -1;
        }
    }

    private int fabricationAt(double mouseX, double mouseY) {
        return this.selected != null && this.status(this.selected) == StarkWorkbenchScreen.Status.RESEARCHED
            ? this.iconAt(mouseX, mouseY, this.selected.fabrications().size())
            : -1;
    }

    private int iconAt(double mouseX, double mouseY, int count) {
        int x = this.leftPos + 116 + 3;
        int y = this.topPos + 43;
        if (!(mouseY < y - 1) && !(mouseY >= y + 17) && !(mouseX < x - 1)) {
            int index = (int)((mouseX - x + 1.0) / 20.0);
            int within = (int)(mouseX - x + 1.0) - index * 20;
            return index < count && within < 18 ? index : -1;
        } else {
            return -1;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = this.rowAt(mouseX, mouseY);
            if (row >= 0) {
                this.selected = this.projects.get(row);
                this.send(0);
                this.updateButton();
                this.click();
                return true;
            }

            int fabrication = this.fabricationAt(mouseX, mouseY);
            if (fabrication >= 0) {
                this.send(2 + fabrication);
                this.click();
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX < this.leftPos + 6 + 104 && mouseX >= this.leftPos + 6) {
            this.scroll = Mth.clamp(this.scroll - (int)Math.signum(delta), 0, this.maxScroll());
            return true;
        } else {
            return super.mouseScrolled(mouseX, mouseY, delta);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
        this.renderOwnTooltips(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        HoloStyle.window(graphics, x, y, this.imageWidth, this.imageHeight);
        HoloStyle.panel(graphics, x + 6 - 1, y + 18 - 1, 106, 218);
        HoloStyle.panel(graphics, x + 116 - 1, y + 18 - 1, 164, 78);
        HoloStyle.slots(graphics, x + 120, y + 100, 3, 3);
        HoloStyle.slot(graphics, x + 212, y + 118);
        HoloStyle.arrow(graphics, x + 120 + 60, y + 118, 0.0F);
        HoloStyle.playerInventory(graphics, x + 116, y + 168);
        this.renderList(graphics, mouseX, mouseY);
        this.renderDetails(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, -11544321, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -8743260, false);
    }

    private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = this.leftPos + 6;
        int y = this.topPos + 18;
        int hovered = this.rowAt(mouseX, mouseY);

        for (int i = 0; i < 12 && this.scroll + i < this.projects.size(); i++) {
            ResearchProject project = this.projects.get(this.scroll + i);
            int rowY = y + i * 18;
            if (project == this.selected) {
                graphics.fill(x, rowY, x + 104 - 4, rowY + 18, 1615845631);
            } else if (this.scroll + i == hovered) {
                graphics.fill(x, rowY, x + 104 - 4, rowY + 18, 676321535);
            }

            graphics.renderItem(project.icon(), x + 1, rowY + 1);
            StarkWorkbenchScreen.Status status = this.status(project);
            String name = this.font.plainSubstrByWidth(project.name().getString(), 78);
            graphics.drawString(this.font, name, x + 19, rowY + 5, status.color, false);
        }

        if (this.maxScroll() > 0) {
            int trackHeight = 216;
            int thumb = Math.max(12, trackHeight * 12 / this.projects.size());
            int thumbY = y + (trackHeight - thumb) * this.scroll / this.maxScroll();
            graphics.fill(x + 104 - 3, y, x + 104 - 1, y + trackHeight, -16115166);
            graphics.fill(x + 104 - 3, thumbY, x + 104 - 1, thumbY + thumb, -13730151);
        }
    }

    private void renderDetails(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = this.leftPos + 116 + 3;
        int y = this.topPos + 18 + 3;
        if (this.selected == null) {
            graphics.drawString(this.font, Component.translatable("screen.starkarmory.workbench.nothing"), x, y, -8743260, false);
        } else {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(this.selected.name().getString(), 156), x, y, -2558721, false);
            StarkWorkbenchScreen.Status status = this.status(this.selected);
            String state = this.font.plainSubstrByWidth(this.statusText(this.selected, status).getString(), 156);
            graphics.drawString(this.font, state, x, y + 11, status.color, false);
            if (status == StarkWorkbenchScreen.Status.RESEARCHED) {
                this.renderFabrications(graphics, x, this.topPos + 43, mouseX, mouseY);
            } else {
                this.renderCosts(graphics, x, this.topPos + 43, this.selected.cost());
                String time = Component.translatable("screen.starkarmory.workbench.time", HoloStyle.time(this.selected.ticks() / 20)).getString();
                graphics.drawString(this.font, time, x, y + 46, -8743260, false);
            }

            ResearchProject active = this.menu.activeProject();
            int barY = this.topPos + 18 + 76 - 9;
            if (active != null) {
                String label = this.font.plainSubstrByWidth(active.name().getString(), 90);
                graphics.drawString(this.font, label, x, barY - 1, -10929, false);
                HoloStyle.bar(graphics, x + 94, barY, 36, 5, this.menu.progress() / 1000.0F, -10929);
                graphics.drawString(this.font, HoloStyle.time(this.menu.secondsLeft()), x + 134, barY - 1, -10929, false);
            }
        }
    }

    private void renderCosts(GuiGraphics graphics, int x, int y, List<MaterialCost> costs) {
        List<ItemStack> stacks = this.inputs();
        long time = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level.getGameTime() : 0L;

        for (int i = 0; i < costs.size(); i++) {
            MaterialCost cost = costs.get(i);
            int iconX = x + i * 20;
            HoloStyle.slot(graphics, iconX, y);
            graphics.renderItem(cost.display(time), iconX, y);
            boolean enough = Materials.available(stacks, cost) >= cost.count();
            this.drawCount(graphics, iconX, y, cost.count(), enough ? -10682486 : -42417);
        }
    }

    private void renderFabrications(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        List<Fabrication> fabrications = this.selected.fabrications();
        List<ItemStack> stacks = this.inputs();
        int hovered = this.fabricationAt(mouseX, mouseY);

        for (int i = 0; i < fabrications.size(); i++) {
            Fabrication fabrication = fabrications.get(i);
            int iconX = x + i * 20;
            HoloStyle.slot(graphics, iconX, y);
            boolean ready = Materials.has(stacks, fabrication.cost().get());
            graphics.fill(iconX, y, iconX + 16, y + 16, i == hovered ? -2142250753 : (ready ? 811401098 : 822041167));
            ItemStack result = fabrication.create();
            graphics.renderItem(result, iconX, y);
            graphics.renderItemDecorations(this.font, result, iconX, y);
        }

        graphics.drawWordWrap(this.font, Component.translatable("screen.starkarmory.workbench.fabricate_hint"), x, y + 21, 158, -8743260);
    }

    private void drawCount(GuiGraphics graphics, int x, int y, int count, int color) {
        String text = String.valueOf(count);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.drawString(this.font, text, x + 17 - this.font.width(text), y + 9, color, true);
        graphics.pose().popPose();
    }

    private void renderOwnTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (this.selected != null && this.menu.getCarried().isEmpty()) {
            List<ItemStack> stacks = this.inputs();
            if (this.status(this.selected) != StarkWorkbenchScreen.Status.RESEARCHED) {
                List<MaterialCost> costs = this.selected.cost();
                int index = this.iconAt(mouseX, mouseY, costs.size());
                if (index >= 0) {
                    graphics.renderComponentTooltip(this.font, List.of(this.costLine(stacks, costs.get(index))), mouseX, mouseY);
                }
            } else {
                int index = this.fabricationAt(mouseX, mouseY);
                if (index >= 0) {
                    Fabrication fabrication = this.selected.fabrications().get(index);
                    List<Component> lines = new ArrayList<>();
                    lines.add(fabrication.name().copy().withStyle(ChatFormatting.AQUA));

                    for (MaterialCost cost : fabrication.cost().get()) {
                        lines.add(this.costLine(stacks, cost));
                    }

                    boolean ready = Materials.has(stacks.subList(0, 9), fabrication.cost().get());
                    String hint = ready ? "click_build" : Materials.has(stacks, fabrication.cost().get()) ? "click_load" : "click_missing";
                    lines.add(Component.translatable("screen.starkarmory.workbench." + hint).withStyle(ChatFormatting.GRAY));

                    graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
                }
            }
        }
    }

    private Component costLine(List<ItemStack> stacks, MaterialCost cost) {
        long time = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level.getGameTime() : 0L;
        int have = Materials.available(stacks, cost);
        return Component.translatable("screen.starkarmory.workbench.cost_line", cost.count(), cost.display(time).getHoverName(), have)
            .withStyle(have >= cost.count() ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    private enum Status {
        RESEARCHED(-10682486),
        ACTIVE(-10929),
        AVAILABLE(-11544321),
        LOCKED(-8743260),
        BLUEPRINT(-4158209);

        final int color;

        Status(int color) {
            this.color = color;
        }
    }
}

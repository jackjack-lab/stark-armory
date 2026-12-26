package com.starksolution.client.screen;

import com.starksolution.armory.ArmoryEntry;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.client.protocol.ProtocolScreens;
import com.starksolution.network.DepositActionPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.OpenCorePacket;
import com.starksolution.protocol.CoreEntry;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class CoreScreen extends Screen {
    private static final int WIDTH = 260;
    private static final int HEIGHT = 200;
    private static final int ROW_HEIGHT = 20;
    private static final int ROWS = 7;
    private final OpenCorePacket data;
    private boolean registered;
    private int scroll;
    private int left;
    private int top;

    public CoreScreen(OpenCorePacket data) {
        super(Component.literal(ClientArmory.assistant()));
        this.data = data;
    }

    @Override
    protected void init() {
        this.left = (this.width - 260) / 2;
        this.top = (this.height - 200) / 2;
        int y = this.top + 200 - 22;
        int half = 121;
        Button party = Button.builder(Component.translatable("screen.starkarmory.core.house_party"), button -> {
            ProtocolScreens.houseParty();
            this.onClose();
        }).bounds(this.left + 6, y, half, 18).build();
        party.active = this.data.linked();
        party.setTooltip(
            Tooltip.create(
                Component.translatable(this.data.linked() ? "screen.starkarmory.core.house_party.tooltip" : "screen.starkarmory.core.house_party.unlinked")
            )
        );
        this.addRenderableWidget(party);
        Button slate = Button.builder(Component.translatable("screen.starkarmory.core.clean_slate"), button -> ProtocolScreens.confirmCleanSlate(this))
            .bounds(this.left + 260 - 6 - half, y, half, 18)
            .build();
        slate.setTooltip(Tooltip.create(Component.translatable("screen.starkarmory.core.clean_slate.tooltip")));
        this.addRenderableWidget(slate);
        this.addRenderableWidget(
            Button.builder(Component.translatable("screen.starkarmory.deposit"), button -> ModNetwork.sendToServer(new DepositActionPacket(null, false)))
                .bounds(this.left + 260 - 6 - 70, this.top + 17, 70, 14)
                .tooltip(Tooltip.create(Component.translatable("screen.starkarmory.deposit.tooltip")))
                .build()
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        this.scroll = Mth.clamp(this.scroll - (int)Math.signum(delta), 0, Math.max(0, this.rows().size() - 7));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseY >= this.top + 5 && mouseY <= this.top + 16) {
            int tabX = this.left + 260 - 8;

            for (boolean page : new boolean[]{true, false}) {
                int w = this.font.width(this.tabLabel(page));
                tabX -= w;
                if (mouseX >= tabX && mouseX <= tabX + w) {
                    this.registered = page;
                    this.scroll = 0;
                    return true;
                }

                tabX -= 10;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private Component tabLabel(boolean page) {
        return Component.translatable(page ? "screen.starkarmory.core.tab.registered" : "screen.starkarmory.core.tab.gallery");
    }

    private List<CoreScreen.Row> rows() {
        List<CoreScreen.Row> rows = new ArrayList<>();
        if (this.registered) {
            for (ArmoryEntry entry : ClientArmory.suits()) {
                Component state = Component.translatable("armory.starkarmory.state." + entry.state().name().toLowerCase(Locale.ROOT));
                String where = entry.pos().getX() + " " + entry.pos().getY() + " " + entry.pos().getZ() + "  " + entry.dimension().getPath();
                rows.add(new CoreScreen.Row(entry.suitId(), state, entry.energy(), where));
            }
        } else {
            for (CoreEntry entry : this.data.entries()) {
                rows.add(
                    new CoreScreen.Row(
                        entry.suitId(),
                        Component.translatable("screen.starkarmory.core.state." + entry.state()),
                        entry.energy(),
                        entry.pos().getX() + " " + entry.pos().getY() + " " + entry.pos().getZ()
                    )
                );
            }
        }

        return rows;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        HoloStyle.window(graphics, this.left, this.top, 260, 200);
        graphics.drawString(this.font, this.title, this.left + 8, this.top + 7, -11544321, false);
        int tabX = this.left + 260 - 8;

        for (boolean page : new boolean[]{true, false}) {
            Component label = this.tabLabel(page);
            tabX -= this.font.width(label);
            graphics.drawString(this.font, label, tabX, this.top + 7, page == this.registered ? -11544321 : -8743260, false);
            tabX -= 10;
        }

        Component header;
        int headerColor;
        if (this.registered) {
            header = Component.translatable(ClientArmory.implant() ? "screen.starkarmory.core.implant_on" : "screen.starkarmory.core.implant_off");
            headerColor = ClientArmory.implant() ? -10682486 : -10929;
        } else {
            header = this.data.linked()
                ? Component.translatable("screen.starkarmory.core.linked", this.data.cases())
                : Component.translatable("screen.starkarmory.core.unlinked");
            headerColor = this.data.linked() ? -10682486 : -10929;
        }

        graphics.drawString(this.font, header, this.left + 8, this.top + 19, headerColor, false);
        HoloStyle.panel(graphics, this.left + 6, this.top + 32, 248, 144);
        List<CoreScreen.Row> rows = this.rows();
        if (rows.isEmpty()) {
            graphics.drawString(
                this.font,
                Component.translatable(this.registered ? "screen.starkarmory.core.none_registered" : "screen.starkarmory.core.empty"),
                this.left + 12,
                this.top + 40,
                -8743260,
                false
            );
        }

        for (int i = 0; i < 7 && this.scroll + i < rows.size(); i++) {
            this.renderRow(graphics, rows.get(this.scroll + i), this.left + 10, this.top + 35 + i * 20);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderRow(GuiGraphics graphics, CoreScreen.Row row, int x, int y) {
        SuitDefinition suit = ModSuits.byId(row.suitId());
        Component name = suit == null ? Component.literal(row.suitId()) : Component.translatable(suit.translationKey());
        graphics.drawString(this.font, this.font.plainSubstrByWidth(name.getString(), 110), x, y + 2, -2558721, false);
        graphics.drawString(this.font, this.font.plainSubstrByWidth(row.state().getString(), 62), x + 116, y + 2, -11544321, false);
        HoloStyle.bar(graphics, x + 180, y + 4, 56, 4, row.energy() / 1000.0F, -10682486);
        graphics.drawString(this.font, row.where(), x, y + 11, -8743260, false);
    }

    private record Row(String suitId, Component state, int energy, String where) {
    }
}

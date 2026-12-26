package com.starksolution.client.screen;

import com.starksolution.armory.ArmoryEntry;
import com.starksolution.armory.ArmoryState;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.PlatformActionPacket;
import com.starksolution.network.PlatformActionPacket.Action;
import com.starksolution.network.PlatformInfoPacket;
import com.starksolution.network.PlatformInfoPacket.Place;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The panel of a row of platforms: its name, the suits under the floor and those that could come. */
public final class PlatformScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 198;
    private static final int ROW = 24;
    private static final int ROWS = 5;
    private static final int SECOND = 152;
    private static final int COLUMN = 142;
    private static final String KEY = "screen.starkarmory.platform.";
    private final PlatformInfoPacket info;
    private EditBox name;
    private int scroll;
    private int left;
    private int top;

    private PlatformScreen(PlatformInfoPacket info) {
        super(Component.translatable("block.starkarmory.dressing_platform"));
        this.info = info;
    }

    public static void show(PlatformInfoPacket info) {
        Minecraft.getInstance().setScreen(new PlatformScreen(info));
    }

    /** Suits standing somewhere else that would fit; the first of all cannot fly here. */
    private static List<ArmoryEntry> others() {
        return ClientArmory.suits().stream().filter(entry -> entry.state() == ArmoryState.HALL || entry.state() == ArmoryState.SHELL).filter(entry -> {
            SuitDefinition suit = ModSuits.byId(entry.suitId());
            return suit != null && suit != ModSuits.MARK_1 && !suit.mech() && !NanoReactors.applies(suit);
        }).toList();
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        String typed = this.name == null ? this.info.name() : this.name.getValue();
        this.name = new EditBox(this.font, this.left + 8, this.top + 7, 140, 12, this.title);
        this.name.setMaxLength(DressingPlatformBlockEntity.NAME_LENGTH);
        this.name.setBordered(false);
        this.name.setTextColor(HoloStyle.ACCENT);
        this.name.setValue(typed);
        this.name.setHint(this.title.copy().withStyle(style -> style.withColor(HoloStyle.MUTED)));
        this.name.setTooltip(Tooltip.create(Component.translatable(KEY + "name")));
        this.addRenderableWidget(this.name);
        for (int i = 0; i < this.info.places().size(); i++) {
            Place place = this.info.places().get(i);
            if (place.whole()) {
                this.button(this.info.dressed() ? "swap" : "wear", this.left + 88, this.top + 40 + i * ROW, 42, () -> this.send(place.at(), Action.WEAR, null, true));
                this.button("home", this.left + 131, this.top + 40 + i * ROW, 15, () -> this.send(place.at(), Action.SEND_HOME, null, true));
            }
        }

        if (this.info.dressed()) {
            this.button("take_off", this.left + WIDTH - 144, this.top + 5, 50, () -> this.send(this.info.leader(), Action.TAKE_OFF, null, true));
            this.button("take_off_home", this.left + WIDTH - 92, this.top + 5, 84, () -> this.send(this.info.leader(), Action.TAKE_OFF_HOME, null, true));
        }

        this.button(this.info.lastFirst() ? "order_last" : "order_first", this.left + 6, this.top + HEIGHT - 34, WIDTH - 12, () -> this.send(this.info.leader(), Action.ORDER, null, false));
        boolean room = this.info.places().stream().anyMatch(place -> place.suit().isEmpty());
        List<ArmoryEntry> others = others();
        this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, others.size() - ROWS));
        for (int i = 0; i < ROWS && this.scroll + i < others.size(); i++) {
            UUID suit = others.get(this.scroll + i).id();
            this.button("bring", this.left + SECOND + 86, this.top + 40 + i * ROW, 52, () -> this.send(this.info.leader(), Action.BRING, suit, true)).active = room;
        }
    }

    private Button button(String text, int x, int y, int width, Runnable press) {
        return this.addRenderableWidget(
            Button.builder(Component.translatable(KEY + text), pressed -> press.run()).bounds(x, y, width, 16).tooltip(Tooltip.create(Component.translatable(KEY + text + ".tooltip"))).build()
        );
    }

    private void send(BlockPos at, Action action, @Nullable UUID suit, boolean close) {
        ModNetwork.sendToServer(new PlatformActionPacket(at, action, "", suit));
        if (close) {
            this.onClose();
        }
    }

    @Override
    public void removed() {
        if (this.name != null && !this.name.getValue().equals(this.info.name())) {
            ModNetwork.sendToServer(new PlatformActionPacket(this.info.leader(), Action.RENAME, this.name.getValue(), null));
        }
    }

    @Override
    public void tick() {
        this.name.tick();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        this.scroll = Mth.clamp(this.scroll - (int)Math.signum(delta), 0, Math.max(0, others().size() - ROWS));
        this.rebuildWidgets();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        HoloStyle.window(graphics, this.left, this.top, WIDTH, HEIGHT);
        HoloStyle.panel(graphics, this.left + 6, this.top + 24, COLUMN, HEIGHT - 62);
        HoloStyle.panel(graphics, this.left + SECOND, this.top + 24, COLUMN, HEIGHT - 62);
        graphics.drawString(this.font, Component.translatable(KEY + "here"), this.left + 10, this.top + 28, HoloStyle.MUTED, false);
        graphics.drawString(this.font, Component.translatable(KEY + "elsewhere"), this.left + SECOND + 4, this.top + 28, HoloStyle.MUTED, false);
        for (int i = 0; i < this.info.places().size(); i++) {
            Place place = this.info.places().get(i);
            int y = this.top + 40 + i * ROW;
            SuitDefinition suit = ModSuits.byId(place.suit());
            if (suit == null) {
                graphics.drawString(this.font, Component.translatable(KEY + "empty"), this.left + 10, y + 4, HoloStyle.MUTED, false);
            } else {
                this.line(graphics, suit, this.left + 10, y, place.whole() ? place.charge() / 100.0F : 0.0F, place.whole());
            }
        }

        List<ArmoryEntry> others = others();
        for (int i = 0; i < ROWS && this.scroll + i < others.size(); i++) {
            ArmoryEntry entry = others.get(this.scroll + i);
            this.line(graphics, ModSuits.byId(entry.suitId()), this.left + SECOND + 4, this.top + 40 + i * ROW, entry.energy() / 1000.0F, true);
        }

        if (others.isEmpty()) {
            graphics.drawString(this.font, Component.translatable(KEY + "nothing"), this.left + SECOND + 4, this.top + 44, HoloStyle.MUTED, false);
        }

        Component energy = Component.translatable(KEY + "energy", this.info.energy(), this.info.capacity());
        graphics.drawString(this.font, energy, this.left + 8, this.top + HEIGHT - 13, HoloStyle.TEXT, false);
        HoloStyle.bar(graphics, this.left + SECOND, this.top + HEIGHT - 11, COLUMN, 4, this.info.energy() / (float)this.info.capacity(), HoloStyle.GOOD);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void line(GuiGraphics graphics, SuitDefinition suit, int x, int y, float charge, boolean whole) {
        graphics.drawString(this.font, this.font.plainSubstrByWidth(Component.translatable(suit.translationKey()).getString(), 78), x, y + 1, whole ? HoloStyle.TEXT : HoloStyle.WARN, false);
        HoloStyle.bar(graphics, x, y + 12, 74, 3, charge, HoloStyle.GOOD);
    }
}

package com.starksolution.client.screen;

import com.starksolution.block.entity.DressingPlatformBlockEntity;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.EditBox;
import com.starksolution.block.entity.CarouselBlockEntity;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.network.CarouselPacket;
import com.starksolution.network.CarouselPacket.Action;
import com.starksolution.network.ModNetwork;
import com.starksolution.energy.SuitEnergy;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** The seats, six at a time: which one to bring to the front, and what to do with the suit on it. */
public class CarouselScreen extends Screen {
    private static final int WIDTH = 286;
    private static final int HEIGHT = 178;
    private static final int ROW = 24;
    private static final int ROWS = 6;
    private final BlockPos middle;
    @Nullable
    private EditBox name;
    private int page = -1;
    private int left;
    private int top;

    private CarouselScreen(BlockPos middle) {
        super(Component.translatable("screen.starkarmory.carousel"));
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
        CarouselBlockEntity carousel = this.carousel();
        if (carousel == null || carousel.shape() == null) {
            return;
        }

        String typed = this.name == null ? carousel.name() : this.name.getValue();
        this.name = new EditBox(this.font, this.left + 8, this.top + 7, 190, 12, this.title);
        this.name.setMaxLength(DressingPlatformBlockEntity.NAME_LENGTH);
        this.name.setBordered(false);
        this.name.setTextColor(HoloStyle.ACCENT);
        this.name.setValue(typed);
        this.name.setHint(Component.translatable("screen.starkarmory.carousel.name").withStyle(style -> style.withColor(HoloStyle.MUTED)));
        this.name.setTooltip(Tooltip.create(Component.translatable("screen.starkarmory.carousel.name.hint")));
        this.addRenderableWidget(this.name);

        // Opens where the suit in front is.
        this.page = Math.min(this.page < 0 ? carousel.position() / ROWS : this.page, this.pages() - 1);
        for (int row = 0; row < ROWS && this.page * ROWS + row < carousel.seats(); row++) {
            int y = this.top + 28 + row * ROW;
            int seat = this.page * ROWS + row;
            this.button(Action.FRONT, seat, this.left + 118, y);
            this.button(Action.WEAR, seat, this.left + 171, y);
            this.button(Action.STORE, seat, this.left + 224, y);
        }

        if (this.pages() > 1) {
            this.addRenderableWidget(Button.builder(Component.literal("<"), pressed -> this.leaf(-1)).bounds(this.left + WIDTH - 82, this.top + 3, 16, 16).build());
            this.addRenderableWidget(Button.builder(Component.literal(">"), pressed -> this.leaf(1)).bounds(this.left + WIDTH - 24, this.top + 3, 16, 16).build());
        }
    }

    private int pages() {
        CarouselBlockEntity carousel = this.carousel();
        return carousel == null ? 1 : Math.max(1, (carousel.seats() + ROWS - 1) / ROWS);
    }

    private void leaf(int by) {
        this.page = Math.floorMod(this.page + by, this.pages());
        this.rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.pages() > 1 && delta != 0.0) {
            this.leaf(delta > 0.0 ? -1 : 1);
        }

        return true;
    }

    private void button(Action action, int seat, int x, int y) {
        String key = "screen.starkarmory.carousel." + action.name().toLowerCase(java.util.Locale.ROOT);
        this.addRenderableWidget(
            Button.builder(Component.translatable(key), pressed -> {
                ModNetwork.sendToServer(new CarouselPacket(this.middle, action, seat));
                this.onClose();
            }).bounds(x, y, 51, 18).tooltip(Tooltip.create(Component.translatable(key + ".tooltip"))).build()
        );
    }

    @Override
    public void tick() {
        if (this.carousel() == null || this.carousel().shape() == null) {
            this.onClose();
        } else if (this.name != null) {
            this.name.tick();
        }
    }

    @Override
    public void removed() {
        CarouselBlockEntity carousel = this.carousel();
        if (this.name != null && carousel != null && !this.name.getValue().equals(carousel.name())) {
            ModNetwork.sendToServer(new CarouselPacket(this.middle, Action.RENAME, 0, this.name.getValue()));
        }

        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        HoloStyle.window(graphics, this.left, this.top, WIDTH, HEIGHT);
        HoloStyle.panel(graphics, this.left + 6, this.top + 22, WIDTH - 12, HEIGHT - 29);
        CarouselBlockEntity carousel = this.carousel();
        if (this.pages() > 1) {
            graphics.drawCenteredString(this.font, this.page + 1 + "/" + this.pages(), this.left + WIDTH - 45, this.top + 7, HoloStyle.TEXT);
        }

        for (int i = this.page * ROWS; carousel != null && i < Math.min(carousel.seats(), (this.page + 1) * ROWS); i++) {
            HallOfArmorBlockEntity seat = carousel.seat(i);
            boolean empty = seat == null || seat.rack().isEmpty();
            int y = this.top + 28 + i % ROWS * ROW;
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

package com.starkarmory.client.screen;

import com.starkarmory.dressing.PlatformBook.Place;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.PlatformChoicePacket;
import com.starkarmory.network.VesperOrderPacket;
import com.starkarmory.vesper.VesperOrders.Order;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Which platform the suits should fly to. */
public final class PlatformPickScreen extends Screen {
    private static final int WIDTH = 220;
    private static final int ROW = 20;
    private static final int ROWS = 7;
    private static final String KEY = "screen.starkarmory.platform_pick";
    private final PlatformChoicePacket choice;
    private int scroll;
    private int left;
    private int top;

    public PlatformPickScreen(PlatformChoicePacket choice) {
        super(Component.translatable(KEY));
        this.choice = choice;
    }

    private int shown() {
        return Math.min(ROWS, this.choice.places().size());
    }

    private int high() {
        return 30 + this.shown() * ROW;
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - this.high()) / 2;
        List<Place> places = this.choice.places();
        for (int i = 0; i < this.shown(); i++) {
            Place place = places.get(this.scroll + i);
            Button button = Button.builder(this.line(place), pressed -> {
                ModNetwork.sendToServer(new VesperOrderPacket(Order.PLATFORM, this.choice.suits(), null, place.at()));
                this.onClose();
            }).bounds(this.left + 8, this.top + 24 + i * ROW, WIDTH - 16, 18).build();
            button.active = place.free() > 0;
            this.addRenderableWidget(button);
        }
    }

    private Component line(Place place) {
        Component name = place.name().isEmpty() ? Component.translatable("block.starkarmory.dressing_platform") : Component.literal(place.name());
        Minecraft mc = Minecraft.getInstance();
        boolean here = mc.level != null && mc.player != null && mc.level.dimension().equals(place.at().dimension());
        String where = here
            ? Math.round(Math.sqrt(place.at().pos().distToCenterSqr(mc.player.position()))) + " m"
            : place.at().dimension().location().getPath();
        return Component.translatable(place.free() > 0 ? KEY + ".line" : KEY + ".full", name, where, place.free());
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        this.scroll = Mth.clamp(this.scroll - (int)Math.signum(delta), 0, this.choice.places().size() - this.shown());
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
        HoloStyle.window(graphics, this.left, this.top, WIDTH, this.high());
        graphics.drawString(this.font, this.title, this.left + 8, this.top + 8, HoloStyle.ACCENT, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}

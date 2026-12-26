package com.starksolution.client.screen;

import net.minecraft.client.gui.navigation.CommonInputs;
import com.starksolution.assistant.SuitChoice;
import com.mojang.blaze3d.platform.InputConstants;
import com.starksolution.armory.HomePlaces;
import com.starksolution.dressing.PlatformBook;
import com.starksolution.network.HomeChoicePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.PlatformChoicePacket;
import com.starksolution.network.AssistantOrderPacket;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;

/** Which platform, carousel or hall the suits should fly to: the wheel and Enter as in the glasses, or a click. */
public final class PickScreen extends Screen {
    private static final int WIDTH = 230;
    private static final int ROW = 20;
    private static final int ROWS = 7;
    private static final String PLATFORM = "screen.starkarmory.platform_pick";
    private static final String HOME = "screen.starkarmory.home_pick";
    private final List<Line> lines;
    private int scroll;
    private int at;
    /** Enter may still be down from the menu of the glasses. */
    private boolean armed;
    private int left;
    private int top;

    private record Line(Component text, boolean open, AssistantOrderPacket answer) {
    }

    private PickScreen(String title, List<Line> lines) {
        super(Component.translatable(title));
        this.lines = lines;
        this.at = this.next(-1, 1);
    }

    /** The nearest line that can be chosen that way, or the same if there is none. */
    private int next(int from, int way) {
        for (int i = from + way; i >= 0 && i < this.lines.size(); i += way) {
            if (this.lines.get(i).open) {
                return i;
            }
        }

        return from;
    }

    private void choose(Line line) {
        ModNetwork.sendToServer(line.answer);
        this.onClose();
    }

    public static PickScreen platforms(PlatformChoicePacket choice) {
        List<Line> lines = new ArrayList<>();
        for (PlatformBook.Place place : choice.places()) {
            Component name = place.name().isEmpty() ? Component.translatable("block.starkarmory.dressing_platform") : Component.literal(place.name());
            lines.add(line(PLATFORM + (place.free() > 0 ? ".line" : ".full"), name, place.at(), place.free(), place.free() > 0, Order.PLATFORM, choice.suits()));
        }

        return new PickScreen(PLATFORM, lines);
    }

    public static PickScreen homes(HomeChoicePacket choice) {
        List<Line> lines = new ArrayList<>();
        if (choice.suits().size() > 1) {
            lines.add(new Line(Component.translatable(HOME + ".each"), true, new AssistantOrderPacket(Order.OWN_HOME, choice.suits(), null)));
        }

        for (HomePlaces.Place place : choice.places()) {
            String key = place.own() ? ".own" : place.free() > 0 ? ".line" : ".full";
            lines.add(line(HOME + key, place.place().name(), place.at(), place.free(), place.own() || place.free() > 0, Order.HOME, choice.suits()));
        }

        return new PickScreen(HOME, lines);
    }

    private static Line line(String key, Component name, GlobalPos at, int free, boolean open, Order order, List<UUID> suits) {
        Minecraft mc = Minecraft.getInstance();
        boolean here = mc.level != null && mc.player != null && mc.level.dimension().equals(at.dimension());
        String where = here ? Math.round(Math.sqrt(at.pos().distToCenterSqr(mc.player.position()))) + " m" : at.dimension().location().getPath();
        return new Line(Component.translatable(key, name, where, free), open, new AssistantOrderPacket(order, suits, null, at));
    }

    private int shown() {
        return Math.min(ROWS, this.lines.size());
    }

    private int high() {
        return 42 + this.shown() * ROW;
    }

    @Override
    protected void init() {
        this.armed |= !InputConstants.isKeyDown(this.minecraft.getWindow().getWindow(), InputConstants.KEY_RETURN);
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - this.high()) / 2;
        for (int i = 0; i < this.shown(); i++) {
            Line line = this.lines.get(this.scroll + i);
            Button button = Button.builder(line.text, pressed -> this.choose(line)).bounds(this.left + 8, this.top + 24 + i * ROW, WIDTH - 16, 18).build();
            button.active = line.open;
            this.addRenderableWidget(button);
            if (this.scroll + i == this.at) {
                this.setFocused(button);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        this.at = this.next(this.at, delta > 0.0 ? -1 : 1);
        this.scroll = SuitChoice.first(this.at, this.lines.size(), this.shown());
        this.rebuildWidgets();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (CommonInputs.selected(key)) {
            if (this.armed && this.at >= 0) {
                this.choose(this.lines.get(this.at));
            }

            return true;
        }

        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        this.armed |= CommonInputs.selected(key);
        return super.keyReleased(key, scan, modifiers);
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
        graphics.drawString(this.font, Component.translatable("screen.starkarmory.pick.hint"), this.left + 8, this.top + this.high() - 13, 0xFF9FB4C0, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}

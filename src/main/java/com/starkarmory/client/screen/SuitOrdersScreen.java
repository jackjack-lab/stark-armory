package com.starkarmory.client.screen;

import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.client.glasses.GlassesConsole;
import com.starkarmory.client.hud.HudState;
import com.starkarmory.client.hud.HudWidgets;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModItems;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.vesper.VesperOrders.Order;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The orders for the suit chosen on the glasses: open as long as the button is held, the one under the pointer is given on release. */
public final class SuitOrdersScreen extends Screen {
    private static final int INNER = 34;
    private static final int OUTER = 92;
    private static final List<Choice> CHOICES = List.of(
        new Choice(Order.CALL, () -> new ItemStack(ModItems.RECALL_IMPLANT.get())),
        new Choice(Order.STAY, () -> new ItemStack(Items.ARMOR_STAND)),
        new Choice(Order.FOLLOW, () -> new ItemStack(Items.LEAD)),
        new Choice(Order.DEFEND, () -> new ItemStack(Items.SHIELD)),
        new Choice(Order.PLATFORM, () -> new ItemStack(ModBlocks.DRESSING_PLATFORM.get())),
        new Choice(Order.HOME, () -> new ItemStack(ModBlocks.HALL_OF_ARMOR.get()))
    );
    private int hovered = -1;

    private record Choice(Order order, Supplier<ItemStack> icon) {
        Component name() {
            return Component.translatable("screen.starkarmory.suit_orders." + this.order.name().toLowerCase(Locale.ROOT));
        }
    }

    public SuitOrdersScreen() {
        super(Component.translatable("screen.starkarmory.suit_orders"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (!RadialMenu.isHeld(this.minecraft, this.minecraft.options.keyPickItem)) {
            this.confirm();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.confirm();
        } else if (button == 1) {
            this.onClose();
        }

        return true;
    }

    private void confirm() {
        if (Minecraft.getInstance().screen == this) {
            this.onClose();
            if (this.hovered >= 0) {
                GlassesConsole.order(CHOICES.get(this.hovered).order);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.hovered = RadialMenu.hover(mouseX, mouseY, cx, cy, CHOICES.size(), INNER, -1);
        int color = HudState.color(HudState.helmetSuit(this.minecraft));
        RadialMenu.drawSlices(graphics, cx, cy, CHOICES.size(), this.hovered, color, INNER, OUTER, null);
        for (int i = 0; i < CHOICES.size(); i++) {
            float angle = RadialMenu.angle(i, CHOICES.size());
            graphics.renderItem(CHOICES.get(i).icon.get(), cx + Math.round(Mth.cos(angle) * 63.0F) - 8, cy + Math.round(Mth.sin(angle) * 63.0F) - 8);
        }

        ArmoryEntry entry = GlassesConsole.selected();
        if (entry != null) {
            graphics.drawCenteredString(this.font, Component.translatable(ModSuits.byId(entry.suitId()).translationKey()), cx, cy - OUTER - 16, HudWidgets.argb(color, 255));
        }

        graphics.drawCenteredString(this.font, this.hovered < 0 ? this.title : CHOICES.get(this.hovered).name(), cx, cy + OUTER + 8, 0xFFFFFFFF);
    }
}

package com.starksolution.client.screen;

import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import com.starksolution.suit.NaniteReserve;
import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.InputType;
import com.starksolution.client.ability.AbilityCooldowns;
import com.starksolution.client.ability.ClientAbilities;
import com.starksolution.client.hud.HudState;
import com.starksolution.client.hud.HudWidgets;
import com.starksolution.client.input.SuitKeys;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class AbilityWheelScreen extends Screen {
    private static final int INNER = 28;
    private static final int OUTER = 80;
    private static final int ICON = 20;
    private final SuitDefinition suit;
    private final List<Ability> options;
    private final int color;
    private final KeyMapping key;
    /** Shapes of the nanites: shown with their price, built as soon as one is chosen. */
    private final boolean forms;
    private int hovered;

    public AbilityWheelScreen(SuitDefinition suit, List<Ability> options, Ability current) {
        this(suit, options, current, SuitKeys.WHEEL);
    }

    public AbilityWheelScreen(SuitDefinition suit, List<Ability> options, @Nullable Ability current, KeyMapping key) {
        super(Component.translatable("screen.starkarmory.ability_wheel"));
        this.suit = suit;
        this.key = key;
        this.forms = key == SuitKeys.NANO_WHEEL;
        this.options = List.copyOf(options);
        this.color = HudState.color(suit);
        this.hovered = this.options.indexOf(current);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (!this.wheelKeyHeld()) {
            this.confirm();
        }
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (this.key.matches(keyCode, scanCode)) {
            this.confirm();
            return true;
        } else {
            return super.keyReleased(keyCode, scanCode, modifiers);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.updateHover(mouseX, mouseY);
            this.confirm();
        } else {
            this.onClose();
        }

        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.updateHover(mouseX, mouseY);
        int cx = this.width / 2;
        int cy = this.height / 2;
        float slice = (float) (Math.PI * 2) / this.options.size();
        this.drawSlices(graphics, cx, cy, slice);
        ItemStack chest = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY;
        float iconRadius = (this.inner() + this.outer()) / 2.0F;
        RenderSystem.enableBlend();

        for (int i = 0; i < this.options.size(); i++) {
            Ability ability = this.options.get(i);
            float angle = (float) (-Math.PI / 2) + i * slice;
            int x = cx + Math.round(Mth.cos(angle) * iconRadius);
            int y = cy + Math.round(Mth.sin(angle) * iconRadius);
            int cooldown = AbilityCooldowns.ticksLeft(ability);
            boolean on = AbilityToggles.isOn(chest, ability);
            float shade = cooldown > 0 || !on && NaniteReserve.cost(this.suit, ability) > NaniteReserve.free(this.suit, chest) ? 0.45F : 1.0F;
            graphics.setColor(this.red() * shade, this.green() * shade, this.blue() * shade, 1.0F);
            graphics.blit(ability.icon(), x - 10, y - 10, 20, 20, 0.0F, 0.0F, 32, 32, 32, 32);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (cooldown > 0) {
                graphics.drawCenteredString(this.font, String.format(Locale.ROOT, "%.0fs", Math.ceil(cooldown / 20.0)), x, y + 10 + 1, -5197648);
            } else if (ability.input() == InputType.TOGGLE && on) {
                graphics.drawCenteredString(
                    this.font, Component.translatable("screen.starkarmory.ability_wheel.on"), x, y + 10 + 1, HudWidgets.argb(this.color, 255)
                );
            }
        }

        RenderSystem.disableBlend();
        Component name = this.hovered >= 0 ? this.options.get(this.hovered).displayName() : this.title;
        if (this.forms) {
            this.price(graphics, chest, name, cx, cy);
        } else {
            graphics.drawCenteredString(this.font, name, cx, cy - 4, HudWidgets.argb(this.color, 255));
        }

        graphics.drawCenteredString(
            this.font, Component.translatable("screen.starkarmory.ability_wheel.hint", this.key.getTranslatedKeyMessage()), cx, cy + this.outer() + 10, -1056964609
        );
    }

    private int inner() {
        return this.forms ? 52 : 28;
    }

    private int outer() {
        return this.forms ? 100 : 80;
    }

    /** In the middle: the shape, what it takes, and what is left. */
    private void price(GuiGraphics graphics, ItemStack chest, Component name, int cx, int cy) {
        int bright = HudWidgets.argb(this.color, 255);
        int free = NaniteReserve.free(this.suit, chest);
        int y = cy - 22;
        for (var line : this.font.split(name, 90)) {
            graphics.drawCenteredString(this.font, line, cx, y, bright);
            y += 10;
        }

        if (this.hovered >= 0) {
            Ability ability = this.options.get(this.hovered);
            int cost = NaniteReserve.cost(this.suit, ability);
            graphics.drawCenteredString(this.font, Component.translatable("screen.starkarmory.nano_wheel.nanites", cost), cx, y + 2, cost > free ? 0xFFFF6A5A : 0xFFE8EEF4);
            graphics.drawCenteredString(this.font, Component.translatable("screen.starkarmory.nano_wheel.energy", ability.energyCost(this.suit, 1.0F)), cx, y + 12, 0xFFE8EEF4);
        }

        graphics.drawCenteredString(this.font, Component.translatable("screen.starkarmory.nano_wheel.free", free, NaniteReserve.max(this.suit)), cx, cy + 26, 0xFF9AA6B2);
    }

    private void drawSlices(GuiGraphics graphics, int cx, int cy, float slice) {
        RadialMenu.drawSlices(graphics, cx, cy, this.options.size(), this.hovered, this.color, this.inner(), this.outer(), null);
    }

    private void updateHover(double mouseX, double mouseY) {
        this.hovered = RadialMenu.hover(mouseX, mouseY, this.width / 2, this.height / 2, this.options.size(), this.inner(), this.hovered);
    }

    private boolean wheelKeyHeld() {
        return this.minecraft != null && RadialMenu.isHeld(this.minecraft, this.key);
    }

    private void confirm() {
        if (this.hovered >= 0 && this.hovered < this.options.size()) {
            ClientAbilities.select(this.suit, this.options.get(this.hovered));
            if (this.forms) {
                ClientAbilities.use(this.minecraft, this.suit, this.options.get(this.hovered));
            }
        }

        this.onClose();
    }

    private float red() {
        return (this.color >> 16 & 0xFF) / 255.0F;
    }

    private float green() {
        return (this.color >> 8 & 0xFF) / 255.0F;
    }

    private float blue() {
        return (this.color & 0xFF) / 255.0F;
    }
}

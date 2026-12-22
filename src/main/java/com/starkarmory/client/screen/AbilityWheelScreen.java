package com.starkarmory.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityToggles;
import com.starkarmory.ability.InputType;
import com.starkarmory.client.ability.AbilityCooldowns;
import com.starkarmory.client.ability.ClientAbilities;
import com.starkarmory.client.hud.HudState;
import com.starkarmory.client.hud.HudWidgets;
import com.starkarmory.client.input.SuitKeys;
import com.starkarmory.suit.SuitDefinition;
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
    private int hovered;

    public AbilityWheelScreen(SuitDefinition suit, List<Ability> options, Ability current) {
        super(Component.translatable("screen.starkarmory.ability_wheel"));
        this.suit = suit;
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
        if (SuitKeys.WHEEL.matches(keyCode, scanCode)) {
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
        float iconRadius = 54.0F;
        RenderSystem.enableBlend();

        for (int i = 0; i < this.options.size(); i++) {
            Ability ability = this.options.get(i);
            float angle = (float) (-Math.PI / 2) + i * slice;
            int x = cx + Math.round(Mth.cos(angle) * iconRadius);
            int y = cy + Math.round(Mth.sin(angle) * iconRadius);
            int cooldown = AbilityCooldowns.ticksLeft(ability);
            float shade = cooldown > 0 ? 0.45F : 1.0F;
            graphics.setColor(this.red() * shade, this.green() * shade, this.blue() * shade, 1.0F);
            graphics.blit(ability.icon(), x - 10, y - 10, 20, 20, 0.0F, 0.0F, 32, 32, 32, 32);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (cooldown > 0) {
                graphics.drawCenteredString(this.font, String.format(Locale.ROOT, "%.0fs", Math.ceil(cooldown / 20.0)), x, y + 10 + 1, -5197648);
            } else if (ability.input() == InputType.TOGGLE && AbilityToggles.isOn(chest, ability)) {
                graphics.drawCenteredString(
                    this.font, Component.translatable("screen.starkarmory.ability_wheel.on"), x, y + 10 + 1, HudWidgets.argb(this.color, 255)
                );
            }
        }

        RenderSystem.disableBlend();
        Component name = this.hovered >= 0 ? this.options.get(this.hovered).displayName() : this.title;
        graphics.drawCenteredString(this.font, name, cx, cy - 4, HudWidgets.argb(this.color, 255));
        graphics.drawCenteredString(
            this.font, Component.translatable("screen.starkarmory.ability_wheel.hint", SuitKeys.WHEEL.getTranslatedKeyMessage()), cx, cy + 80 + 10, -1056964609
        );
    }

    private void drawSlices(GuiGraphics graphics, int cx, int cy, float slice) {
        RadialMenu.drawSlices(graphics, cx, cy, this.options.size(), this.hovered, this.color, 28, 80, null);
    }

    private void updateHover(double mouseX, double mouseY) {
        this.hovered = RadialMenu.hover(mouseX, mouseY, this.width / 2, this.height / 2, this.options.size(), 28, this.hovered);
    }

    private boolean wheelKeyHeld() {
        return this.minecraft != null && RadialMenu.isHeld(this.minecraft, SuitKeys.WHEEL);
    }

    private void confirm() {
        if (this.hovered >= 0 && this.hovered < this.options.size()) {
            ClientAbilities.select(this.suit, this.options.get(this.hovered));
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

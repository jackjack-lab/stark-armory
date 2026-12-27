package com.starksolution.client.screen;

import com.starksolution.config.ClientConfig;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.widget.ForgeSlider;
import org.jetbrains.annotations.Nullable;

/** The client options worth a slider. Reached from the game options and from the list of mods. */
public final class OptionsScreen extends Screen {
    private static final int WIDTH = 220;
    @Nullable
    private final Screen parent;

    public OptionsScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.starkarmory.options"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = (this.width - WIDTH) / 2;
        int y = Math.max(20, this.height / 6 - 14);
        this.slider(x, y, "camera_bank", 0, 150, ClientConfig.CAMERA_BANK.get(), ClientConfig.CAMERA_BANK::set);
        this.slider(x, y + 26, "flight_volume", 0, 100, ClientConfig.FLIGHT_VOLUME.get(), ClientConfig.FLIGHT_VOLUME::set);
        this.slider(x, y + 52, "hud_scale", 50, 200, ClientConfig.HUD_SCALE.get(), ClientConfig.HUD_SCALE::set);
        this.addRenderableWidget(
            CycleButton.onOffBuilder(ClientConfig.REDUCED_PARTICLES.get())
                .withTooltip(on -> tip("reduced_particles"))
                .create(x, y + 78, WIDTH, 20, Component.translatable("option.starkarmory.reduced_particles"), (button, on) -> ClientConfig.REDUCED_PARTICLES.set(on))
        );
        this.addRenderableWidget(
            CycleButton.booleanBuilder(Component.translatable("option.starkarmory.suit_list.left"), Component.translatable("option.starkarmory.suit_list.right"))
                .withInitialValue(ClientConfig.SUIT_LIST_LEFT.get())
                .withTooltip(on -> tip("suit_list"))
                .create(x, y + 104, WIDTH, 20, Component.translatable("option.starkarmory.suit_list"), (button, left) -> ClientConfig.SUIT_LIST_LEFT.set(left))
        );
        this.addRenderableWidget(
            CycleButton.onOffBuilder(ClientConfig.VOICE.get())
                .withTooltip(on -> tip("voice"))
                .create(x, y + 130, WIDTH / 2 - 2, 20, Component.translatable("option.starkarmory.voice"), (button, on) -> com.starksolution.client.voice.AssistantVoice.turn(on))
        );
        this.addRenderableWidget(
            CycleButton.booleanBuilder(Component.translatable("option.starkarmory.voice.female"), Component.translatable("option.starkarmory.voice.male"))
                .withInitialValue(ClientConfig.VOICE_FEMALE.get())
                .withTooltip(on -> tip("voice.kind"))
                .create(x + WIDTH / 2 + 2, y + 130, WIDTH / 2 - 2, 20, Component.translatable("option.starkarmory.voice.kind"), (button, female) -> com.starksolution.client.voice.AssistantVoice.setFemale(female))
        );
        this.slider(x, y + 156, "voice_volume", 0, 100, ClientConfig.VOICE_VOLUME.get(), ClientConfig.VOICE_VOLUME::set);
        this.addRenderableWidget(
            Button.builder(Component.translatable("option.starkarmory.effects"), button -> this.minecraft.setScreen(new EffectsScreen(this)))
                .tooltip(tip("effects"))
                .bounds(x, y + 180, WIDTH / 2 - 2, 20)
                .build()
        );
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(x + WIDTH / 2 + 2, y + 180, WIDTH / 2 - 2, 20).build());
    }

    private void slider(int x, int y, String name, int least, int most, double value, DoubleConsumer change) {
        ForgeSlider slider = this.addRenderableWidget(
            new ForgeSlider(
                x, y, WIDTH, 20, Component.translatable("option.starkarmory." + name).append(": "), Component.literal("%"), least, most, Math.round(value * 100.0), 5.0, 0, true
            ) {
                @Override
                protected void applyValue() {
                    change.accept(this.getValueInt() / 100.0);
                }
            }
        );
        slider.setTooltip(tip(name));
    }

    private static Tooltip tip(String name) {
        return Tooltip.create(Component.translatable("option.starkarmory." + name + ".tooltip"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, Math.max(20, this.height / 6 - 14) - 14, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void removed() {
        ClientConfig.SPEC.save();
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }
}

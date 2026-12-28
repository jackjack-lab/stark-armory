package com.starksolution.client.screen;

import com.starksolution.config.ClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.widget.ForgeSlider;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import org.jetbrains.annotations.Nullable;

/** One switch for each group of visual details, reached from the options of the mod. */
public final class EffectsScreen extends Screen {
    private static final int WIDTH = 220;
    private static final Object[][] SWITCHES = {
        {"thruster_details", ClientConfig.THRUSTER_DETAILS}, {"scorch_marks", ClientConfig.SCORCH_MARKS}, {"water_details", ClientConfig.WATER_DETAILS},
        {"weather_details", ClientConfig.WEATHER_DETAILS}, {"shot_details", ClientConfig.SHOT_DETAILS}, {"visor_details", ClientConfig.VISOR_DETAILS},
        {"suit_shine", ClientConfig.SUIT_SHINE}, {"case_reflection", ClientConfig.CASE_REFLECTION}, {"reduce_in_multiplayer", ClientConfig.REDUCE_IN_MULTIPLAYER}
    };
    @Nullable
    private final Screen parent;

    public EffectsScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.starkarmory.effects"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        // Switches, then the jets with shaders: one column when it fits, two otherwise.
        int rows = SWITCHES.length + 3;
        int top = Math.max(20, this.height / 6 - 14);
        boolean twoColumns = top + 22 * rows + 30 > this.height;
        int perColumn = twoColumns ? (rows + 1) / 2 : rows;
        int width = twoColumns ? 200 : WIDTH;
        int left = twoColumns ? this.width / 2 - width - 4 : (this.width - WIDTH) / 2;
        for (int i = 0; i < SWITCHES.length; i++) {
            String name = (String)SWITCHES[i][0];
            BooleanValue value = (BooleanValue)SWITCHES[i][1];
            this.addRenderableWidget(
                CycleButton.onOffBuilder(value.get())
                    .withTooltip(on -> Tooltip.create(Component.translatable("option.starkarmory." + name + ".tooltip")))
                    .create(this.column(i, perColumn, left, width), top + 22 * (i % perColumn), width, 20, Component.translatable("option.starkarmory." + name), (button, on) -> value.set(on))
            );
        }

        int i = SWITCHES.length;
        ForgeSlider intensity = this.addRenderableWidget(
            new ForgeSlider(
                this.column(i, perColumn, left, width), top + 22 * (i % perColumn), width, 20,
                Component.translatable("option.starkarmory.jet_intensity").append(": "), Component.literal("%"),
                0, 200, Math.round(ClientConfig.JET_INTENSITY.get() * 100.0), 5.0, 0, true
            ) {
                @Override
                protected void applyValue() {
                    ClientConfig.JET_INTENSITY.set(this.getValueInt() / 100.0);
                }
            }
        );
        intensity.setTooltip(Tooltip.create(Component.translatable("option.starkarmory.jet_intensity.tooltip")));
        i++;
        this.addRenderableWidget(
            CycleButton.<Integer>builder(level -> Component.translatable("option.starkarmory.jet_quality." + level))
                .withValues(0, 1, 2)
                .withInitialValue(ClientConfig.JET_QUALITY.get())
                .withTooltip(level -> Tooltip.create(Component.translatable("option.starkarmory.jet_quality.tooltip")))
                .create(this.column(i, perColumn, left, width), top + 22 * (i % perColumn), width, 20, Component.translatable("option.starkarmory.jet_quality"), (button, level) -> ClientConfig.JET_QUALITY.set(level))
        );
        i++;
        this.addRenderableWidget(
            CycleButton.onOffBuilder(ClientConfig.JET_PLUME_ADDED.get())
                .withTooltip(on -> Tooltip.create(Component.translatable("option.starkarmory.jet_plume_added.tooltip")))
                .create(this.column(i, perColumn, left, width), top + 22 * (i % perColumn), width, 20, Component.translatable("option.starkarmory.jet_plume_added"), (button, on) -> ClientConfig.JET_PLUME_ADDED.set(on))
        );

        int bottom = top + 22 * perColumn + 4;
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds((this.width - WIDTH) / 2, bottom, WIDTH, 20).build());
    }

    private int column(int index, int perColumn, int left, int width) {
        return left + (index / perColumn) * (width + 8);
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

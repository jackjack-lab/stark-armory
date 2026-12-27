package com.starksolution.client.screen;

import com.starksolution.config.ClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import org.jetbrains.annotations.Nullable;

/** One switch for each group of visual details, reached from the options of the mod. */
public final class EffectsScreen extends Screen {
    private static final int WIDTH = 220;
    private static final Object[][] SWITCHES = {
        {"thruster_details", ClientConfig.THRUSTER_DETAILS}, {"scorch_marks", ClientConfig.SCORCH_MARKS}, {"water_details", ClientConfig.WATER_DETAILS},
        {"weather_details", ClientConfig.WEATHER_DETAILS}, {"shot_details", ClientConfig.SHOT_DETAILS}, {"visor_details", ClientConfig.VISOR_DETAILS},
        {"suit_shine", ClientConfig.SUIT_SHINE}, {"reduce_in_multiplayer", ClientConfig.REDUCE_IN_MULTIPLAYER}
    };
    @Nullable
    private final Screen parent;

    public EffectsScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.starkarmory.effects"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = (this.width - WIDTH) / 2;
        int y = Math.max(20, this.height / 6 - 14);
        for (int i = 0; i < SWITCHES.length; i++) {
            String name = (String)SWITCHES[i][0];
            BooleanValue value = (BooleanValue)SWITCHES[i][1];
            this.addRenderableWidget(
                CycleButton.onOffBuilder(value.get())
                    .withTooltip(on -> Tooltip.create(Component.translatable("option.starkarmory." + name + ".tooltip")))
                    .create(x, y + 22 * i, WIDTH, 20, Component.translatable("option.starkarmory." + name), (button, on) -> value.set(on))
            );
        }

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(x, y + 22 * SWITCHES.length + 4, WIDTH, 20).build());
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

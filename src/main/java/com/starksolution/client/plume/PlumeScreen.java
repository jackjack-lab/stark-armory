package com.starksolution.client.plume;

import java.nio.file.Path;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.widget.ForgeSlider;

/**
 * The sliders of the jet, on the left; the rest of the screen shows the jet itself, live. Three pages: the flame, the
 * Mach disks, the colours and the camera. "Save to JSON" writes the file the jet is read from.
 */
public final class PlumeScreen extends Screen {
    private static final int PANEL = 168;
    private static final int ROW = 16;
    private static final String[] PAGES = {"flame", "disks", "colours"};
    private static int page;

    public PlumeScreen() {
        super(Component.translatable("plume.starkarmory.title"));
    }

    @Override
    protected void init() {
        PlumeParams p = PlumeLibrary.get(PlumeTuner.state());
        int x = 6;
        int y = 6;
        this.addRenderableWidget(
            Button.builder(Component.translatable("plume.starkarmory.page." + PAGES[page]), button -> {
                page = (page + 1) % PAGES.length;
                this.rebuildWidgets();
            }).bounds(x, y, PANEL, 16).build()
        );
        y += 20;
        if (page == 0 || page == 1) {
            for (PlumeParams.Knob knob : page == 0 ? PlumeParams.FLAME : PlumeParams.DISKS) {
                this.slider(x, y, knob, p.get(knob.key()), value -> p.set(knob.key(), value));
                y += ROW;
            }
        } else {
            for (String key : PlumeParams.COLOURS) {
                EditBox box = new EditBox(this.font, x + PANEL - 62, y + 1, 60, ROW - 3, Component.translatable("plume.starkarmory." + key));
                box.setMaxLength(7);
                box.setValue(PlumeParams.hex(p.colour(key)));
                box.setResponder(text -> {
                    Integer rgb = PlumeParams.parse(text);
                    if (rgb != null) {
                        p.colour(key, rgb);
                    }
                });
                this.addRenderableWidget(box);
                y += ROW;
            }

            y += 4;
            this.slider(x, y, new PlumeParams.Knob("camera_orbit", 0.0, 360.0, 5.0), PlumeTuner.orbit, value -> PlumeTuner.orbit = (float)value);
            y += ROW;
            this.slider(x, y, new PlumeParams.Knob("camera_distance", 1.0, 10.0, 0.25), PlumeTuner.distance, value -> PlumeTuner.distance = (float)value);
            y += ROW;
            this.slider(x, y, new PlumeParams.Knob("camera_height", -4.0, 2.0, 0.1), PlumeTuner.height, value -> PlumeTuner.height = (float)value);
        }

        int bottom = this.height - 22;
        int third = (PANEL - 4) / 3;
        this.addRenderableWidget(Button.builder(Component.translatable("plume.starkarmory.save"), button -> this.save()).bounds(x, bottom, third, 18).build());
        this.addRenderableWidget(Button.builder(Component.translatable("plume.starkarmory.reload"), button -> {
            new PlumeLibrary().onResourceManagerReload(this.minecraft.getResourceManager());
            this.rebuildWidgets();
        }).bounds(x + third + 2, bottom, third, 18).build());
        this.addRenderableWidget(Button.builder(Component.translatable("plume.starkarmory.done"), button -> this.onClose()).bounds(x + 2 * (third + 2), bottom, third, 18).build());
    }

    private void slider(int x, int y, PlumeParams.Knob knob, double value, DoubleConsumer change) {
        int digits = knob.step() >= 1.0 ? 0 : knob.step() >= 0.1 ? 1 : 2;
        this.addRenderableWidget(
            new ForgeSlider(x, y, PANEL, ROW - 1, Component.translatable("plume.starkarmory." + knob.key()).append(": "), Component.empty(), knob.min(), knob.max(), value, knob.step(), digits, true) {
                @Override
                protected void applyValue() {
                    change.accept(this.getValue());
                }
            }
        );
    }

    private void save() {
        try {
            Path file = PlumeLibrary.save(PlumeTuner.state());
            this.minecraft.player.displayClientMessage(Component.translatable("plume.starkarmory.saved", file.toString()), false);
        } catch (Exception e) {
            this.minecraft.player.displayClientMessage(Component.translatable("plume.starkarmory.not_saved", e.toString()), false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Only behind the sliders: the jet must stay in sight.
        graphics.fill(0, 0, PANEL + 12, this.height, 0x90000000);
        if (page == 2) {
            int y = 26;
            for (String key : PlumeParams.COLOURS) {
                graphics.drawString(this.font, Component.translatable("plume.starkarmory." + key), 8, y + 4, 0xFFFFFF);
                int rgb = PlumeLibrary.get(PlumeTuner.state()).colour(key);
                graphics.fill(PANEL - 70, y + 3, PANEL - 62, y + ROW - 4, 0xFF000000 | rgb);
                y += ROW;
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

package com.starkarmory.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.client.armory.ClientArmory;
import com.starkarmory.client.glasses.GlassesConsole;
import com.starkarmory.client.screen.VesperScreen;
import com.starkarmory.client.screen.VesperTexts;
import com.starkarmory.config.ClientConfig;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.energy.ChestReactor;
import com.starkarmory.gadget.Glasses;
import com.starkarmory.item.GadgetItem;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.suit.SuitDefinition;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** What the glasses write in the air: the suits one can call, the chosen one as a hologram, the reactor. Under a closed helmet its visor shows the list. */
public final class GlassesHud {
    private static final int ROWS = 7;
    private static final int ROW = 10;
    private static final int WIDEST = 134;
    private static final int HOLO_WIDTH = 44;
    private static final int HOLO_HEIGHT = 54;

    private GlassesHud() {
    }

    /** A helmet over the face hides the glasses. */
    private static boolean covered(LocalPlayer player) {
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        return helmet.getItem() instanceof SuitArmorItem && !SuitArmorItem.isFaceplateOpen(helmet) || HudState.visorActive(Minecraft.getInstance());
    }

    /** Whether the glasses, and not a visor, tell about the reactor right now. */
    static boolean speaks(LocalPlayer player) {
        return GlassesConsole.active() && !covered(player) && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        float open = GlassesConsole.open(partialTick);
        if (player == null || open <= 0.0F || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        boolean visor = HudState.visorActive(mc);
        if (covered(player) && !visor) {
            return;
        }

        int color = HudState.color(visor ? HudState.helmetSuit(mc) : null);
        float scale = ClientConfig.HUD_SCALE.get().floatValue();
        int w = Math.round(width / scale);
        int h = Math.round(height / scale);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0F);
        if (!visor) {
            self(graphics, mc.font, player, color, open, ClientConfig.SUIT_LIST_LEFT.get() ? w : 0);
        }

        List<ArmoryEntry> suits = GlassesConsole.suits();
        ArmoryEntry chosen = GlassesConsole.selected();
        if (chosen != null) {
            boolean left = ClientConfig.SUIT_LIST_LEFT.get();
            // A visor has its own things along the edges: the list stands beside them.
            int margin = !visor ? 8 : left ? 78 : 24;
            int wide = Math.min(WIDEST, 8 + suits.stream().mapToInt(suit -> mc.font.width(name(suit))).max().orElse(0));
            list(graphics, mc.font, suits, chosen, left ? margin : w - margin - wide, h / 2 - 36, wide, left, color, open);
            boolean effects = !left && player.getActiveEffects().stream().anyMatch(MobEffectInstance::showIcon);
            chosen(graphics, mc.font, player, chosen, w, visor && left ? 32 : effects ? 26 : 6, left, color, open, partialTick, effects ? 0.6F : 1.0F);
        }

        graphics.pose().popPose();
        RenderSystem.disableBlend();
    }

    /** The assistant, the reactor in the chest and the charge of the glasses, on the side the list leaves free. */
    private static void self(GuiGraphics graphics, Font font, LocalPlayer player, int color, float open, int right) {
        int alpha = Math.round(255.0F * open);
        int y = 8;
        write(graphics, font, Component.literal(ClientArmory.assistant()), 8, y, color, alpha, right);
        ChestReactor reactor = StarkPlayerData.get(player).map(StarkPlayerData::reactor).orElse(null);
        if (reactor != null && reactor.installed()) {
            y += 11;
            Component text = Component.translatable("hud.starkarmory.energy_reactor", Math.round(reactor.ratio() * 100.0F));
            int rgb = HudWidgets.levelColor(reactor.ratio(), color);
            write(graphics, font, text, 8, y, rgb, alpha, right);
            if (reactor.selfCharging()) {
                int x = 12 + font.width(text);
                HudWidgets.selfCharge(graphics, right > 0 ? right - x - 7 : x, y, rgb, reactor.ratio(), player.tickCount);
            }
        }

        ItemStack glasses = Glasses.worn(player);
        float charge = GadgetItem.capacity(glasses) == 0 ? 0.0F : (float)GadgetItem.energy(glasses) / GadgetItem.capacity(glasses);
        int x = right > 0 ? right - 48 : 8;
        graphics.fill(x, y + 12, x + 40, y + 13, HudWidgets.argb(color, Math.round(50.0F * open)));
        graphics.fill(x, y + 12, x + Math.round(40.0F * charge * open), y + 13, HudWidgets.argb(HudWidgets.levelColor(charge, color), Math.round(200.0F * open)));
    }

    private static void write(GuiGraphics graphics, Font font, Component text, int x, int y, int rgb, int alpha, int right) {
        if (alpha > 8) {
            graphics.drawString(font, text, right > 0 ? right - x - font.width(text) : x, y, HudWidgets.argb(rgb, alpha), true);
        }
    }

    private static String name(ArmoryEntry entry) {
        return Component.translatable(ModSuits.byId(entry.suitId()).translationKey()).getString();
    }

    /** Names only. */
    private static void list(GuiGraphics graphics, Font font, List<ArmoryEntry> suits, ArmoryEntry chosen, int x, int y, int wide, boolean left, int color, float open) {
        int at = suits.indexOf(chosen);
        int first = Mth.clamp(at - ROWS / 2, 0, Math.max(0, suits.size() - ROWS));
        for (int i = 0; i < ROWS && first + i < suits.size(); i++) {
            boolean picked = first + i == at;
            // One line after the other.
            float shown = Mth.clamp(open * 2.0F - (float)i / ROWS, 0.0F, 1.0F);
            int alpha = Math.round((picked ? 255.0F : 200.0F - 32.0F * Math.min(4, Math.abs(first + i - at))) * shown);
            if (alpha < 8) {
                continue;
            }

            String name = font.plainSubstrByWidth(name(suits.get(first + i)), wide - 8);
            int row = y + i * ROW;
            int slide = Math.round((1.0F - shown) * 14.0F) * (left ? -1 : 1);
            if (picked) {
                int far = Math.round(wide * shown);
                graphics.fill(left ? x : x + wide - far, row - 1, left ? x + far : x + wide, row + 9, HudWidgets.argb(color, 46));
                graphics.fill(left ? x : x + wide - 2, row - 1, left ? x + 2 : x + wide, row + 9, HudWidgets.argb(color, 230));
            }

            graphics.drawString(font, name, slide + (left ? x + 6 : x + wide - 6 - font.width(name)), row, HudWidgets.argb(picked ? 0xFFFFFF : color, alpha), true);
        }

        if (suits.size() > ROWS) {
            int track = ROWS * ROW;
            int size = Math.max(6, track * ROWS / suits.size());
            int top = y - 1 + (track - size) * first / (suits.size() - ROWS);
            int edge = left ? x - 3 : x + wide + 2;
            graphics.fill(edge, top, edge + 1, top + size, HudWidgets.argb(color, Math.round(150.0F * open)));
        }
    }

    /** The hologram and, beside it, what there is to know. */
    private static void chosen(
        GuiGraphics graphics, Font font, LocalPlayer player, ArmoryEntry entry, int w, int y, boolean left, int color, float open, float partialTick, float size
    ) {
        SuitDefinition suit = ModSuits.byId(entry.suitId());
        int middle = left ? 6 + HOLO_WIDTH / 2 : w - 6 - HOLO_WIDTH / 2;
        int feet = y + Math.round(HOLO_HEIGHT * size);
        int half = Math.round(HOLO_WIDTH * 0.36F * open);
        graphics.fill(middle - half, feet, middle + half, feet + 1, HudWidgets.argb(color, Math.round(200.0F * open)));
        graphics.fill(middle - half / 2, feet + 2, middle + half / 2, feet + 3, HudWidgets.argb(color, Math.round(110.0F * open)));
        if (open > 0.3F) {
            float turn = (player.tickCount + partialTick) * 2.0F % 360.0F;
            VesperScreen.drawSuit(graphics, suit, middle, feet, 26.0F * size * Mth.clamp(open * 1.4F - 0.4F, 0.05F, 1.0F), turn, 6.0F, partialTick, 0xB0000000 | 0x8FDCFF);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }

        int alpha = Math.round(255.0F * open);
        if (alpha < 8) {
            return;
        }

        int near = left ? 6 + HOLO_WIDTH + 4 : w - 6 - HOLO_WIDTH - 4;
        text(graphics, font, VesperTexts.state(entry), near, y, left, 0xFFFFFF, alpha);
        boolean here = entry.dimension().equals(player.level().dimension().location());
        boolean placed = entry.state() != ArmoryState.DEPOSIT;
        if (placed) {
            Component far = here
                ? Component.translatable("screen.starkarmory.vesper.distance", Math.round(Math.sqrt(entry.pos().distToCenterSqr(player.position()))))
                : Component.literal(entry.dimension().getPath());
            text(graphics, font, far, near, y + 11, left, color, alpha);
            text(graphics, font, Component.literal(entry.pos().getX() + " " + entry.pos().getY() + " " + entry.pos().getZ()), near, y + 22, left, color, Math.round(alpha * 0.75F));
        }

        text(graphics, font, Component.literal(entry.energy() / 10 + "%"), left ? near + 15 : near - 15, y + 36, left, HudWidgets.levelColor(entry.energy() / 1000.0F, color), alpha);
        body(graphics, left ? near : near - 10, y + 33, entry, alpha);
    }

    private static void text(GuiGraphics graphics, Font font, Component text, int near, int y, boolean left, int rgb, int alpha) {
        String line = font.plainSubstrByWidth(text.getString(), 92);
        if (alpha > 8) {
            graphics.drawString(font, line, left ? near : near - font.width(line), y, HudWidgets.argb(rgb, alpha), true);
        }
    }

    /** Helmet, chest, legs and boots, each with the colour of its state. */
    private static void body(GuiGraphics graphics, int x, int y, ArmoryEntry entry, int alpha) {
        int[] colors = new int[4];
        for (int i = 0; i < 4; i++) {
            int whole = entry.integrity(i);
            colors[i] = whole < 0 ? HudWidgets.argb(0xFFFFFF, alpha / 6) : HudWidgets.ratioColor(whole / 100.0F);
        }

        graphics.fill(x + 3, y, x + 7, y + 4, colors[0]);
        graphics.fill(x + 2, y + 5, x + 8, y + 11, colors[1]);
        graphics.fill(x, y + 5, x + 1, y + 11, colors[1]);
        graphics.fill(x + 9, y + 5, x + 10, y + 11, colors[1]);
        graphics.fill(x + 2, y + 12, x + 4, y + 17, colors[2]);
        graphics.fill(x + 6, y + 12, x + 8, y + 17, colors[2]);
        graphics.fill(x + 2, y + 18, x + 4, y + 20, colors[3]);
        graphics.fill(x + 6, y + 18, x + 8, y + 20, colors[3]);
    }
}

package com.starksolution.client.hud;

import java.util.ArrayList;
import java.util.UUID;
import com.starksolution.gadget.SuitMenu;
import org.jetbrains.annotations.Nullable;
import java.util.Locale;
import com.starksolution.client.input.SuitKeys;
import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.armory.ArmoryEntry;
import com.starksolution.armory.ArmoryState;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.client.glasses.GlassesConsole;
import com.starksolution.client.screen.AssistantScreen;
import com.starksolution.client.screen.AssistantTexts;
import com.starksolution.config.ClientConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.gadget.Glasses;
import com.starksolution.item.GadgetItem;
import com.starksolution.suit.ModSuits;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitDefinition;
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

/** What the glasses write in the air: the menu of the suits, the chosen one as a hologram, the reactor. */
public final class GlassesHud {
    private static final int ROW = 12;
    private static final int ORDER_ROW = 11;
    /** What is seen of the names before and after the whole ones. */
    private static final int HALF = ROW / 2;
    private static final int HOLO_WIDTH = 58;
    private static final int HOLO_HEIGHT = 72;
    private static final int INSIDE_SUIT = 30;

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

        // Inside a suit the visor shows the rest: only the list of the suits.
        boolean inSuit = GlassesConsole.inSuit() || !GlassesConsole.active() && covered(player);
        if (covered(player) && !inSuit) {
            return;
        }

        int color = HudState.color(null);
        float scale = ClientConfig.HUD_SCALE.get().floatValue();
        int w = Math.round(width / scale);
        int h = Math.round(height / scale);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0F);
        if (!inSuit) {
            self(graphics, mc.font, player, color, open, ClientConfig.SUIT_LIST_LEFT.get() ? w : 0);
            // Under the bars of the bosses.
            TroopMarks.base(graphics, mc.font, player, w, 42, open);
        }

        boolean left = ClientConfig.SUIT_LIST_LEFT.get();
        boolean effects = !left && player.getActiveEffects().stream().anyMatch(MobEffectInstance::showIcon);
        SuitMenu menu = GlassesConsole.menu();
        if (menu.size() > 0) {
            // Not as far as what is written beside the crosshair.
            int wide = Math.min(w * 3 / 10, 12 + widest(mc.font, menu));
            // Inside a suit clear of the bars of the visor along the edges.
            int edge = inSuit ? INSIDE_SUIT : 8;
            int x = left ? edge : w - edge - wide;
            float shown = open * GlassesConsole.turned(partialTick);
            if (menu.level() == SuitMenu.Level.ACTIONS) {
                actions(graphics, mc.font, menu, x, h / 2 - 22, wide, left, color, shown);
            } else {
                list(graphics, mc.font, menu, x, h / 2 - 22, wide, left, color, shown, scale, partialTick);
            }
        }

        ArmoryEntry chosen = GlassesConsole.selected();
        if (chosen != null) {
            chosen(graphics, mc.font, player, chosen, w, effects ? 26 : 6, left, color, open, partialTick, effects ? 0.6F : 1.0F);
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
        Component look = Component.translatable(ClientConfig.BLOCK_NOTE.get() ? "hud.starkarmory.glasses.look_off" : "hud.starkarmory.glasses.look_on", SuitKeys.DETAILS.getTranslatedKeyMessage());
        HudWidgets.small(graphics, font, look, right > 0 ? right - 8.0F - font.width(look) * 0.75F : 8.0F, y + 17, color, Math.round(220.0F * open));
    }

    private static void write(GuiGraphics graphics, Font font, Component text, int x, int y, int rgb, int alpha, int right) {
        if (alpha > 8) {
            graphics.drawString(font, text, right > 0 ? right - x - font.width(text) : x, y, HudWidgets.argb(rgb, alpha), true);
        }
    }

    private static String name(@Nullable UUID suit) {
        ArmoryEntry entry = suit == null ? null : ClientArmory.find(suit);
        return entry == null ? "" : Component.translatable(ModSuits.byId(entry.suitId()).translationKey()).getString();
    }

    private static String name(SuitMenu.Group group) {
        return switch (group.kind()) {
            case PLACE -> group.place().name().getString();
            case HIDDEN -> Component.translatable("hud.starkarmory.glasses.hidden").getString();
            case PARTY -> Component.translatable("screen.starkarmory.core.house_party").getString();
        };
    }

    private static String name(SuitMenu.Action action, SuitMenu.Level level) {
        String key = action == SuitMenu.Action.BACK && level == SuitMenu.Level.SUITS ? "places" : action.name().toLowerCase(Locale.ROOT);
        return Component.translatable("screen.starkarmory.suit_orders." + key).getString();
    }

    /** The places, or the suits of one and the way back. */
    private static List<String> names(SuitMenu menu) {
        if (menu.level() == SuitMenu.Level.PLACES) {
            return menu.groups().stream()
                .map(group -> group.kind() == SuitMenu.Kind.PARTY ? name(group) : Component.translatable("hud.starkarmory.glasses.place", name(group), group.suits().size()).getString())
                .toList();
        }

        if (menu.group().kind() == SuitMenu.Kind.PARTY) {
            return menu.actions().stream().map(action -> name(action, menu.level())).toList();
        }

        List<String> names = new ArrayList<>();
        menu.group().suits().forEach(suit -> names.add(name(suit)));
        menu.forAll().forEach(action -> names.add(name(action, menu.level())));
        names.add(name(SuitMenu.Action.BACK, menu.level()));
        return names;
    }

    private static int widest(Font font, SuitMenu menu) {
        List<String> lines = menu.level() == SuitMenu.Level.ACTIONS ? menu.actions().stream().map(action -> name(action, menu.level())).toList() : names(menu);
        String title = menu.level() == SuitMenu.Level.ACTIONS ? name(menu.suit()) : menu.level() == SuitMenu.Level.SUITS ? name(menu.group()) : "";
        return Math.max(font.width(title), lines.stream().mapToInt(font::width).max().orElse(0));
    }

    private static int slide(float open, boolean left) {
        return Math.round((1.0F - open) * 14.0F) * (left ? -1 : 1);
    }

    /** Three names, and half of the one before and of the one after: there is more that way. */
    private static void list(GuiGraphics graphics, Font font, SuitMenu menu, int x, int y, int wide, boolean left, int color, float open, float scale, float partialTick) {
        List<String> names = names(menu);
        int shown = Math.min(GlassesConsole.NAMES, names.size());
        float first = Mth.clamp(GlassesConsole.first(partialTick), 0.0F, names.size() - shown);
        int slide = slide(open, left);
        int bottom = y + shown * ROW;
        if (menu.level() == SuitMenu.Level.SUITS) {
            title(graphics, font, name(menu.group()), x, y - HALF - 2, wide, left, color, open);
        }

        // The window knows nothing of the size of the display.
        graphics.enableScissor(
            Mth.floor((x - 16) * scale), Mth.floor((y - HALF) * scale), Mth.ceil((x + wide + 16) * scale), Mth.ceil((bottom + HALF) * scale)
        );
        for (int i = Math.max(0, Mth.floor(first) - 1); i < names.size() && i <= first + shown + 1.0F; i++) {
            float row = y + (i - first) * ROW;
            // Fades towards the halves.
            float out = Mth.clamp(Math.max(y - row, row + ROW - bottom) / ROW, 0.0F, 1.0F);
            line(graphics, font, names.get(i), x + slide, row, wide, ROW, left, i == menu.at(), color, open * (1.0F - 0.45F * out));
        }

        graphics.disableScissor();
        if (names.size() > shown) {
            int track = shown * ROW;
            int size = Math.max(6, track * shown / names.size());
            int top = y + Math.round((track - size) * first / (names.size() - shown));
            int edge = left ? x - 3 : x + wide + 2;
            graphics.fill(edge, top, edge + 1, top + size, HudWidgets.argb(color, Math.round(150.0F * open)));
        }

        SuitMenu.Action marked = menu.marked();
        boolean doing = menu.level() == SuitMenu.Level.SUITS
            && (menu.group().kind() == SuitMenu.Kind.PARTY || marked == SuitMenu.Action.CALL_ALL || marked == SuitMenu.Action.HOME_ALL);
        hint(graphics, font, doing ? "hud.starkarmory.glasses.confirm" : "hud.starkarmory.glasses.open", x, bottom + HALF + 5, wide, left, color, open);
    }

    /** Whose list this is, with a line under it. */
    private static void title(GuiGraphics graphics, Font font, String text, int x, int bottom, int wide, boolean left, int color, float open) {
        line(graphics, font, text, x + slide(open, left), bottom - ROW, wide, ROW, left, false, 0xFFFFFF, open);
        graphics.fill(x, bottom - 1, x + wide, bottom, HudWidgets.argb(color, Math.round(150.0F * open)));
    }

    /** All of them, under the name of the suit; what it cannot do now is dim, and asked anyway it says why. */
    private static void actions(GuiGraphics graphics, Font font, SuitMenu menu, int x, int y, int wide, boolean left, int color, float open) {
        List<SuitMenu.Action> actions = menu.actions();
        ArmoryEntry suit = GlassesConsole.selected();
        title(graphics, font, name(menu.suit()), x, y, wide, left, color, open);
        for (int i = 0; i < actions.size(); i++) {
            SuitMenu.Action action = actions.get(i);
            line(
                graphics, font, name(action, menu.level()), x + slide(open, left), y + 2 + i * ORDER_ROW, wide, ORDER_ROW, left, i == menu.at(), color,
                open * (suit != null && possible(suit, action) ? 1.0F : 0.45F)
            );
        }

        hint(graphics, font, "hud.starkarmory.glasses.confirm", x, y + 7 + actions.size() * ORDER_ROW, wide, left, color, open);
    }

    private static boolean possible(ArmoryEntry suit, SuitMenu.Action action) {
        return switch (action) {
            case FOLLOW, DEFEND -> ModSuits.byId(suit.suitId()).sentry();
            case STAY, PILOT -> suit.state() == ArmoryState.SHELL;
            default -> true;
        };
    }

    /** One line of either; a name too long for it is written smaller, never cut. */
    private static void line(GuiGraphics graphics, Font font, String text, int x, float y, int wide, int high, boolean left, boolean picked, int color, float open) {
        int alpha = Math.round((picked ? 255.0F : 190.0F) * open);
        if (alpha < 8) {
            return;
        }

        float size = Math.min(1.0F, (wide - 12.0F) / Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        if (picked) {
            graphics.fill(0, 0, wide, high, HudWidgets.argb(color, Math.round(46.0F * open)));
            graphics.fill(left ? 0 : wide - 2, 0, left ? 2 : wide, high, HudWidgets.argb(color, Math.round(230.0F * open)));
        }

        graphics.pose().translate(left ? 6.0F : wide - 6.0F - font.width(text) * size, (high - 8.0F * size) / 2.0F, 0.0F);
        graphics.pose().scale(size, size, 1.0F);
        graphics.drawString(font, text, 0, 0, HudWidgets.argb(picked ? 0xFFFFFF : color, alpha), true);
        graphics.pose().popPose();
    }

    /** Which keys go on from here. */
    private static void hint(GuiGraphics graphics, Font font, String key, int x, int y, int wide, boolean left, int color, float open) {
        Component[] lines = {Component.translatable(key, SuitKeys.GLASSES_ORDERS.getTranslatedKeyMessage()), Component.translatable("hud.starkarmory.glasses.wheel")};
        for (int i = 0; i < lines.length; i++) {
            HudWidgets.small(graphics, font, lines[i], left ? x + 6.0F : x + wide - 6.0F - font.width(lines[i]) * 0.75F, y + i * 8, color, Math.round(180.0F * open));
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
        int top = feet - Math.round((HOLO_HEIGHT - 4) * size * open);
        graphics.fillGradient(middle - half, top, middle + half, feet, 0x00FFFFFF & color, HudWidgets.argb(color, Math.round(56.0F * open)));
        if (open > 0.3F) {
            float turn = (player.tickCount + partialTick) * 2.0F % 360.0F;
            AssistantScreen.drawSuit(graphics, suit, middle, feet, 35.0F * size * Mth.clamp(open * 1.4F - 0.4F, 0.05F, 1.0F), turn, 6.0F, partialTick, 0);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            // The beam that draws it goes up and down in front.
            int beam = Mth.floor(Mth.lerp(0.5F - 0.5F * Mth.cos((player.tickCount + partialTick) * 0.06F), (float)top, feet - 1.0F));
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 260.0F);
            graphics.fill(middle - half, beam, middle + half, beam + 1, HudWidgets.argb(color, Math.round(120.0F * open)));
            graphics.pose().popPose();
        }

        int alpha = Math.round(255.0F * open);
        if (alpha < 8) {
            return;
        }

        int near = left ? 6 + HOLO_WIDTH + 4 : w - 6 - HOLO_WIDTH - 4;
        text(graphics, font, entry.state() == ArmoryState.HALL ? entry.place().name() : AssistantTexts.state(entry), near, y, left, 0xFFFFFF, alpha);
        boolean here = entry.dimension().equals(player.level().dimension().location());
        boolean placed = entry.state() != ArmoryState.DEPOSIT && entry.state() != ArmoryState.ORBIT;
        if (placed) {
            Component far = here
                ? Component.translatable("screen.starkarmory.assistant.distance", Math.round(Math.sqrt(entry.pos().distToCenterSqr(player.position()))))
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

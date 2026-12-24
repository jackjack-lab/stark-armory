package com.starkarmory.client.screen;

import com.starkarmory.vesper.VesperOrders;
import com.starkarmory.network.VesperOrderPacket;
import net.minecraft.world.level.ItemLike;
import java.util.TreeMap;
import java.util.Map;
import com.starkarmory.armory.SuitPlace;
import com.mojang.blaze3d.systems.RenderSystem;
import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.client.armory.ClientArmory;
import com.starkarmory.client.hud.HudState;
import com.starkarmory.client.hud.HudWidgets;
import com.starkarmory.client.protocol.ProtocolScreens;
import com.starkarmory.client.protocol.RemoteView;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.RecallActionPacket;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModItems;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ArmorItem.Type;
import org.jetbrains.annotations.Nullable;

public class SuitWheelScreen extends Screen {
    private static final int INNER = 30;
    private static final int OUTER = 90;
    private static final int HOUSE_PARTY_TICKS = 55;
    /** More than these next to each other cannot be told apart. */
    private static final int PER_PAGE = 12;
    /** With more slices than these the names of the places no longer fit in them. */
    private static final int NAMED = 8;
    private static final int NAME_WIDTH = 84;
    @Nullable
    private final UUID wornRegistered;
    @Nullable
    private final SuitDefinition wornSuit;
    private final boolean piloting;
    private final int color;
    private List<SuitWheelScreen.Option> options = List.of();
    private List<ArmoryEntry> shown = List.of();
    private boolean legion;
    /** The place whose suits are on the wheel; without one, the places themselves. */
    @Nullable
    private SuitPlace open;
    private boolean showsHidden;
    /** The key no longer matters: from here on everything is chosen with a click. */
    private boolean stays;
    private int page;
    private int pages = 1;
    private int hovered = -1;
    private boolean centered = true;
    private int holdTicks;

    private SuitWheelScreen(@Nullable UUID wornRegistered, @Nullable SuitDefinition wornSuit, boolean piloting) {
        super(Component.translatable("screen.starkarmory.suit_wheel"));
        this.wornRegistered = wornRegistered;
        this.wornSuit = wornSuit;
        this.piloting = piloting;
        this.color = HudState.color(wornSuit);
        this.fill();
    }

    @Nullable
    public static SuitWheelScreen create(@Nullable UUID wornRegistered, @Nullable SuitDefinition wornSuit, boolean piloting) {
        SuitWheelScreen screen = new SuitWheelScreen(wornRegistered, wornSuit, piloting);
        return screen.options.isEmpty() ? null : screen;
    }

    /** Open without anybody holding the key. */
    public void stay() {
        this.stays = true;
    }

    private void fill() {
        this.shown = ClientArmory.suits();
        this.pages = 1;
        List<SuitWheelScreen.Option> options = new ArrayList<>();
        List<ArmoryEntry> known = this.shown.stream().filter(entry -> ModSuits.byId(entry.suitId()) != null).toList();
        List<ArmoryEntry> hidden = known.stream().filter(ArmoryEntry::hidden).toList();
        Map<SuitPlace, List<ArmoryEntry>> places = new TreeMap<>(SuitPlace.ORDER);
        known.stream().filter(entry -> !entry.hidden()).forEach(entry -> places.computeIfAbsent(entry.place(), k -> new ArrayList<>()).add(entry));
        List<ArmoryEntry> inside = this.showsHidden ? hidden : this.open == null ? List.of() : places.getOrDefault(this.open, List.of());
        if (!inside.isEmpty()) {
            this.pages = (inside.size() + PER_PAGE - 1) / PER_PAGE;
            this.page = Mth.clamp(this.page, 0, this.pages - 1);
            options.add(simple(SuitWheelScreen.Kind.BACK, new ItemStack(Items.ARROW), "back"));
            inside.stream().skip((long)this.page * PER_PAGE).limit(PER_PAGE).forEach(entry -> options.add(suit(entry)));
            this.options = List.copyOf(options);
            return;
        }

        this.open = null;
        this.showsHidden = false;
        this.page = 0;
        ArmoryEntry worn = this.wornRegistered == null ? null : ClientArmory.find(this.wornRegistered);
        if (this.piloting || worn != null && worn.hasHome()) {
            options.add(simple(SuitWheelScreen.Kind.SEND_BACK, new ItemStack(ModItems.RECALL_IMPLANT.get()), "send_back"));
        }

        if (this.wornSuit != null || this.piloting) {
            options.add(simple(SuitWheelScreen.Kind.LEAVE, new ItemStack(Items.ARMOR_STAND), "leave"));
        }

        boolean direct = places.size() == 1 && places.values().iterator().next().size() <= PER_PAGE;
        places.forEach((place, suits) -> {
            boolean last = suits.stream().anyMatch(entry -> entry.id().equals(ClientArmory.last()));
            if (direct) {
                for (ArmoryEntry entry : suits) {
                    SuitWheelScreen.Option option = suit(entry);
                    if (entry.id().equals(ClientArmory.last()) && option.usable && this.hovered < 0) {
                        this.hovered = options.size();
                    }

                    options.add(option);
                }
            } else {
                if (last && this.hovered < 0) {
                    this.hovered = options.size();
                }

                options.add(new SuitWheelScreen.Option(
                    SuitWheelScreen.Kind.PLACE, null, place, new ItemStack(icon(place), suits.size()), place.name(),
                    Component.translatable("screen.starkarmory.suit_wheel.place.detail", suits.size()), true
                ));
            }
        });
        if (!hidden.isEmpty()) {
            options.add(new SuitWheelScreen.Option(
                SuitWheelScreen.Kind.HIDDEN, null, null, new ItemStack(Items.BARRIER, hidden.size()), Component.translatable("screen.starkarmory.suit_wheel.hidden"),
                Component.translatable("screen.starkarmory.suit_wheel.hidden.detail", hidden.size()), true
            ));
        }

        this.legion = addProtocolOptions(options);
        this.options = List.copyOf(options);
    }

    private static ItemLike icon(SuitPlace place) {
        return switch (place.kind()) {
            case CAROUSEL -> ModBlocks.CAROUSEL.get();
            case HALL -> ModBlocks.HALL_OF_ARMOR.get();
            case PLATFORM -> ModBlocks.DRESSING_PLATFORM.get();
            case ELSEWHERE -> Items.COMPASS;
            case DEPOSIT -> Items.CHEST;
        };
    }

    private static SuitWheelScreen.Option suit(ArmoryEntry entry) {
        SuitDefinition suit = ModSuits.byId(entry.suitId());
        return new SuitWheelScreen.Option(
            SuitWheelScreen.Kind.SUIT, entry, null, ModItems.icon(suit), Component.translatable(suit.translationKey()), detail(entry),
            entry.hidden() || entry.state().recallable()
        );
    }

    private static SuitWheelScreen.Option simple(SuitWheelScreen.Kind kind, ItemStack icon, String name) {
        return new SuitWheelScreen.Option(
            kind, null, null, icon, Component.translatable("screen.starkarmory.suit_wheel." + name), Component.translatable("screen.starkarmory.suit_wheel." + name + ".detail"), true
        );
    }

    private static boolean addProtocolOptions(List<SuitWheelScreen.Option> options) {
        if (RemoteView.active()) {
            options.add(simple(SuitWheelScreen.Kind.STOP_PILOT, new ItemStack(Items.ENDER_EYE), "stop_pilot"));
        }

        boolean sentries = false;
        boolean legion = false;

        for (ArmoryEntry entry : ClientArmory.suits()) {
            SuitDefinition suit = ModSuits.byId(entry.suitId());
            if (suit != null) {
                legion |= suit.legion();
                if (entry.state() == ArmoryState.SHELL) {
                    sentries |= suit.sentry();
                    if (suit.remotePilot() && !RemoteView.active()) {
                        options.add(
                            new SuitWheelScreen.Option(
                                SuitWheelScreen.Kind.PILOT,
                                entry,
                                null,
                                new ItemStack(Items.ENDER_EYE),
                                Component.translatable("screen.starkarmory.suit_wheel.pilot", Component.translatable(suit.translationKey())),
                                Component.translatable("screen.starkarmory.suit_wheel.pilot.detail"),
                                true
                            )
                        );
                    }
                }
            }
        }

        if (sentries) {
            options.add(simple(SuitWheelScreen.Kind.ORDER_FOLLOW, new ItemStack(Items.LEAD), "order_follow"));
            options.add(simple(SuitWheelScreen.Kind.ORDER_GUARD, new ItemStack(Items.SHIELD), "order_guard"));
            options.add(simple(SuitWheelScreen.Kind.ORDER_RETURN, new ItemStack(ModBlocks.HALL_OF_ARMOR.get()), "order_return"));
        }

        return legion;
    }

    private static Component detail(ArmoryEntry entry) {
        Component state = Component.translatable("armory.starkarmory.state." + entry.state().name().toLowerCase(Locale.ROOT));
        return entry.state() == ArmoryState.DESTROYED
            ? state
            : Component.translatable(
                "screen.starkarmory.suit_wheel.detail", state, entry.energy() / 10, entry.pos().getX(), entry.pos().getY(), entry.pos().getZ()
            );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (this.shown != ClientArmory.suits()) {
            // What is under the pointer is known again once it has been drawn.
            this.hovered = -1;
            this.fill();
            if (this.options.isEmpty()) {
                this.onClose();
            }

            return;
        }

        if (this.stays) {
            return;
        }

        if (this.minecraft != null && RadialMenu.isHeld(this.minecraft, this.minecraft.options.keyPickItem)) {
            this.holdTicks = this.legion && this.centered ? this.holdTicks + 1 : 0;
            if (this.holdTicks >= HOUSE_PARTY_TICKS) {
                ProtocolScreens.houseParty();
                this.onClose();
            }
        } else {
            this.confirm();
        }
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (!this.stays && this.minecraft.options.keyPickItem.matches(keyCode, scanCode)) {
            this.confirm();
            return true;
        } else {
            return super.keyReleased(keyCode, scanCode, modifiers);
        }
    }

    private int under(double mouseX, double mouseY, int otherwise) {
        return RadialMenu.hover(mouseX, mouseY, this.width / 2, this.height / 2, this.options.size(), INNER, otherwise);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.hovered = this.under(mouseX, mouseY, this.stays ? -1 : this.hovered);
            if (!this.stays || this.hovered >= 0) {
                this.confirm();
            }

            return true;
        }

        int at = this.under(mouseX, mouseY, -1);
        ArmoryEntry entry = at < 0 || this.options.get(at).kind != SuitWheelScreen.Kind.SUIT ? null : this.options.get(at).entry;
        if (button == 1 && entry != null) {
            this.hide(entry);
        } else if (this.inside()) {
            this.enter(null, false);
        } else {
            this.onClose();
        }

        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int next = Mth.clamp(this.page + (delta > 0.0 ? -1 : 1), 0, this.pages - 1);
        if (next != this.page) {
            this.page = next;
            this.fill();
        }

        return true;
    }

    private boolean inside() {
        return this.open != null || this.showsHidden;
    }

    private void enter(@Nullable SuitPlace place, boolean hidden) {
        this.open = place;
        this.showsHidden = hidden;
        this.stays = true;
        this.holdTicks = 0;
        this.page = 0;
        this.hovered = -1;
        this.fill();
    }

    /** Off the wheel, or back on it if it already was; the list comes back from the server. */
    private void hide(ArmoryEntry entry) {
        this.stays = true;
        ModNetwork.sendToServer(new RecallActionPacket(entry.hidden() ? RecallActionPacket.Action.SHOW : RecallActionPacket.Action.HIDE, entry.id()));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.hovered = Math.min(this.under(mouseX, mouseY, this.stays ? -1 : this.hovered), this.options.size() - 1);
        int cx = this.width / 2;
        int cy = this.height / 2;
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        this.centered = dx * dx + dy * dy < 900.0;
        boolean[] dimmed = new boolean[this.options.size()];

        for (int i = 0; i < this.options.size(); i++) {
            dimmed[i] = !this.options.get(i).usable;
        }

        RadialMenu.drawSlices(graphics, cx, cy, this.options.size(), this.hovered, this.color, 30, 90, dimmed);
        float radius = 60.0F;
        RenderSystem.enableBlend();

        for (int i = 0; i < this.options.size(); i++) {
            SuitWheelScreen.Option option = this.options.get(i);
            float angle = RadialMenu.angle(i, this.options.size());
            int x = cx + Math.round(Mth.cos(angle) * radius);
            int y = cy + Math.round(Mth.sin(angle) * radius);
            graphics.renderItem(option.icon, x - 8, y - 12);
            graphics.renderItemDecorations(this.font, option.icon, x - 8, y - 12);
            if (this.options.size() <= NAMED && (option.kind == SuitWheelScreen.Kind.PLACE || option.kind == SuitWheelScreen.Kind.HIDDEN)) {
                graphics.pose().pushPose();
                graphics.pose().translate(x, y + 8, 0.0F);
                graphics.pose().scale(0.7F, 0.7F, 1.0F);
                String name = option.name.getString();
                String cut = this.font.plainSubstrByWidth(name, NAME_WIDTH);
                graphics.drawCenteredString(this.font, cut.equals(name) ? name : cut.strip() + "...", 0, 0, 0xFFFFFFFF);
                graphics.pose().popPose();
            }

            if (option.kind == SuitWheelScreen.Kind.SUIT && option.entry != null) {
                this.energyBar(graphics, x, y + 6, option.entry.energy());
            }
        }

        RenderSystem.disableBlend();
        int text = HudWidgets.argb(this.color, 255);
        if (this.hovered >= 0 && this.hovered < this.options.size()) {
            SuitWheelScreen.Option option = this.options.get(this.hovered);
            graphics.drawCenteredString(this.font, option.name, cx, cy - 9, option.usable ? text : -7303024);
            graphics.drawCenteredString(this.font, option.detail, cx, cy + 90 + 10, -520093697);
        } else {
            graphics.drawCenteredString(
                this.font, this.showsHidden ? Component.translatable("screen.starkarmory.suit_wheel.hidden") : this.open != null ? this.open.name() : this.title, cx, cy - 4, text
            );
        }

        String hint = this.showsHidden ? "hint_hidden" : this.stays ? "hint_click" : "hint";
        graphics.drawCenteredString(
            this.font, Component.translatable("screen.starkarmory.suit_wheel." + hint, this.minecraft.options.keyPickItem.getTranslatedKeyMessage()), cx, cy + OUTER + 22, -1593835521
        );
        boolean suits = this.options.stream().anyMatch(option -> option.kind == SuitWheelScreen.Kind.SUIT);
        if (suits && !this.showsHidden) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.starkarmory.suit_wheel.hint_hide"), cx, cy - OUTER - 14, -1593835521);
        }

        if (this.pages > 1) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.starkarmory.suit_wheel.page", this.page + 1, this.pages), cx, cy - OUTER - 25, -1593835521);
        }

        if (this.legion && this.holdTicks > 10) {
            int width = 120;
            int filled = Math.round(width * Math.min(1.0F, this.holdTicks / 55.0F));
            int y = cy - 90 - 22;
            graphics.drawCenteredString(this.font, Component.translatable("screen.starkarmory.suit_wheel.house_party"), cx, y - 11, text);
            graphics.fill(cx - width / 2, y, cx + width / 2, y + 3, -1610612736);
            graphics.fill(cx - width / 2, y, cx - width / 2 + filled, y + 3, text);
        }
    }

    private void energyBar(GuiGraphics graphics, int x, int y, int permille) {
        int width = 18;
        int filled = Math.round(width * Mth.clamp(permille / 1000.0F, 0.0F, 1.0F));
        graphics.fill(x - width / 2, y, x + width / 2, y + 2, -1610612736);
        int barColor = permille < 200 ? -2080704 : HudWidgets.argb(this.color, 255);
        graphics.fill(x - width / 2, y, x - width / 2 + filled, y + 2, barColor);
    }

    private void confirm() {
        if (this.hovered >= 0 && this.hovered < this.options.size()) {
            SuitWheelScreen.Option option = this.options.get(this.hovered);
            if (this.stays && !option.usable) {
                return;
            }

            if (option.usable) {
                switch (option.kind) {
                    case PLACE:
                        this.enter(option.place, false);
                        return;
                    case HIDDEN:
                        this.enter(null, true);
                        return;
                    case BACK:
                        this.enter(null, false);
                        return;
                    case SUIT:
                        if (option.entry != null && option.entry.hidden()) {
                            this.hide(option.entry);
                            return;
                        }

                        if (option.entry != null) {
                            ModNetwork.sendToServer(new VesperOrderPacket(VesperOrders.Order.CALL, List.of(option.entry.id()), null));
                        }
                        break;
                    case SEND_BACK:
                        ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.SEND_BACK));
                        break;
                    case LEAVE:
                        ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.LEAVE));
                        break;
                    case PILOT:
                        if (option.entry != null) {
                            ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.PILOT, option.entry.id()));
                        }
                        break;
                    case STOP_PILOT:
                        ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.STOP_PILOT));
                        break;
                    case ORDER_FOLLOW:
                        ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.ORDER_FOLLOW));
                        break;
                    case ORDER_GUARD:
                        ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.ORDER_GUARD));
                        break;
                    case ORDER_RETURN:
                        ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.ORDER_RETURN));
                }
            }
        }

        this.onClose();
    }

    private enum Kind {
        SUIT,
        PLACE,
        HIDDEN,
        BACK,
        SEND_BACK,
        LEAVE,
        PILOT,
        STOP_PILOT,
        ORDER_FOLLOW,
        ORDER_GUARD,
        ORDER_RETURN;
    }

    private record Option(SuitWheelScreen.Kind kind, @Nullable ArmoryEntry entry, @Nullable SuitPlace place, ItemStack icon, Component name, Component detail, boolean usable) {
    }
}

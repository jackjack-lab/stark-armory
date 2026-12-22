package com.starkarmory.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.client.armory.ClientArmory;
import com.starkarmory.client.hud.HudState;
import com.starkarmory.client.hud.HudWidgets;
import com.starkarmory.client.input.SuitKeys;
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
    private final List<SuitWheelScreen.Option> options;
    private final int color;
    private final boolean legion;
    private int hovered;
    private boolean centered = true;
    private int holdTicks;

    private SuitWheelScreen(List<SuitWheelScreen.Option> options, int color, int hovered, boolean legion) {
        super(Component.translatable("screen.starkarmory.suit_wheel"));
        this.options = options;
        this.color = color;
        this.hovered = hovered;
        this.legion = legion;
    }

    @Nullable
    public static SuitWheelScreen create(@Nullable UUID wornRegistered, @Nullable SuitDefinition wornSuit, boolean piloting) {
        List<SuitWheelScreen.Option> options = new ArrayList<>();
        int hovered = -1;
        ArmoryEntry worn = wornRegistered == null ? null : ClientArmory.find(wornRegistered);
        if (piloting || worn != null && worn.hasHome()) {
            options.add(
                new SuitWheelScreen.Option(
                    SuitWheelScreen.Kind.SEND_BACK,
                    worn,
                    new ItemStack(ModItems.RECALL_IMPLANT.get()),
                    Component.translatable("screen.starkarmory.suit_wheel.send_back"),
                    Component.translatable("screen.starkarmory.suit_wheel.send_back.detail"),
                    true
                )
            );
        }

        if (wornSuit != null || piloting) {
            options.add(
                new SuitWheelScreen.Option(
                    SuitWheelScreen.Kind.LEAVE,
                    null,
                    new ItemStack(Items.ARMOR_STAND),
                    Component.translatable("screen.starkarmory.suit_wheel.leave"),
                    Component.translatable("screen.starkarmory.suit_wheel.leave.detail"),
                    true
                )
            );
        }

        for (ArmoryEntry entry : ClientArmory.suits()) {
            SuitDefinition suit = ModSuits.byId(entry.suitId());
            if (suit != null) {
                boolean usable = entry.state().recallable() && ClientArmory.implant();
                if (entry.id().equals(ClientArmory.last()) && hovered < 0 && usable) {
                    hovered = options.size();
                }

                options.add(
                    new SuitWheelScreen.Option(
                        SuitWheelScreen.Kind.SUIT,
                        entry,
                        new ItemStack(ModItems.piece(suit, Type.HELMET)),
                        Component.translatable(suit.translationKey()),
                        detail(entry),
                        usable
                    )
                );
            }
        }

        boolean legion = addProtocolOptions(options);
        return options.isEmpty() ? null : new SuitWheelScreen(List.copyOf(options), HudState.color(wornSuit), hovered, legion);
    }

    private static boolean addProtocolOptions(List<SuitWheelScreen.Option> options) {
        if (RemoteView.active()) {
            options.add(
                new SuitWheelScreen.Option(
                    SuitWheelScreen.Kind.STOP_PILOT,
                    null,
                    new ItemStack(Items.ENDER_EYE),
                    Component.translatable("screen.starkarmory.suit_wheel.stop_pilot"),
                    Component.translatable("screen.starkarmory.suit_wheel.stop_pilot.detail"),
                    true
                )
            );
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
            options.add(order(SuitWheelScreen.Kind.ORDER_FOLLOW, new ItemStack(Items.LEAD), "follow"));
            options.add(order(SuitWheelScreen.Kind.ORDER_GUARD, new ItemStack(Items.SHIELD), "guard"));
            options.add(order(SuitWheelScreen.Kind.ORDER_RETURN, new ItemStack(ModBlocks.HALL_OF_ARMOR.get()), "return"));
        }

        return legion;
    }

    private static SuitWheelScreen.Option order(SuitWheelScreen.Kind kind, ItemStack icon, String name) {
        return new SuitWheelScreen.Option(
            kind,
            null,
            icon,
            Component.translatable("screen.starkarmory.suit_wheel.order_" + name),
            Component.translatable("screen.starkarmory.suit_wheel.order_" + name + ".detail"),
            true
        );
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
        if (this.minecraft != null && RadialMenu.isHeld(this.minecraft, SuitKeys.RECALL)) {
            this.holdTicks = this.legion && this.centered ? this.holdTicks + 1 : 0;
            if (this.holdTicks >= 55) {
                ProtocolScreens.houseParty();
                this.onClose();
            }
        } else {
            this.confirm();
        }
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (SuitKeys.RECALL.matches(keyCode, scanCode)) {
            this.confirm();
            return true;
        } else {
            return super.keyReleased(keyCode, scanCode, modifiers);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.hovered = RadialMenu.hover(mouseX, mouseY, this.width / 2, this.height / 2, this.options.size(), 30, this.hovered);
            this.confirm();
        } else {
            this.onClose();
        }

        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.hovered = RadialMenu.hover(mouseX, mouseY, this.width / 2, this.height / 2, this.options.size(), 30, this.hovered);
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
            graphics.drawCenteredString(this.font, this.title, cx, cy - 4, text);
        }

        graphics.drawCenteredString(
            this.font, Component.translatable("screen.starkarmory.suit_wheel.hint", SuitKeys.RECALL.getTranslatedKeyMessage()), cx, cy + 90 + 22, -1593835521
        );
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
            if (option.usable) {
                switch (option.kind) {
                    case SUIT:
                        if (option.entry != null) {
                            ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.CALL, option.entry.id(), -1));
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
                            ModNetwork.sendToServer(new RecallActionPacket(RecallActionPacket.Action.PILOT, option.entry.id(), -1));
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
        SEND_BACK,
        LEAVE,
        PILOT,
        STOP_PILOT,
        ORDER_FOLLOW,
        ORDER_GUARD,
        ORDER_RETURN;
    }

    private record Option(SuitWheelScreen.Kind kind, @Nullable ArmoryEntry entry, ItemStack icon, Component name, Component detail, boolean usable) {
    }
}

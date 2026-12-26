package com.starksolution.client.screen;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starksolution.armory.ArmoryEntry;
import com.starksolution.armory.ArmoryState;
import com.starksolution.block.entity.HoloTableBlockEntity;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.client.armory.ZoneMap;
import com.starksolution.client.render.block.SuitDisplay;
import com.starksolution.network.AssistantNamePacket;
import com.starksolution.network.DepositActionPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.TablePagePacket;
import com.starksolution.network.AssistantOrderPacket;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.assistant.Assistant;
import com.starksolution.assistant.AssistantOrders;
import com.starksolution.assistant.AssistantOrders.Order;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/** The assistant: the suits and their orders on a tablet; on a table also the map, the energy and the missions. */
public class AssistantScreen extends Screen {
    private static final int WIDTH = 312;
    private static final int HEIGHT = 212;
    private static final int ROW = 21;
    private static final int ROWS = 7;
    private static final int LIST_WIDTH = 154;
    private static final int LIST_TOP = 36;
    private static final int VIEW_LEFT = 164;
    private static final int VIEW_WIDTH = 142;
    private static final int VIEW_HEIGHT = 90;
    private static final int IDLE_TICKS = 300;
    private static final String KEY = "screen.starkarmory.assistant.";
    private static final String[] TABS = {"suits", "map", "energy"};
    @Nullable
    private final BlockPos table;
    private final Set<UUID> chosen = new LinkedHashSet<>();
    /** Where a selection with SHIFT starts. */
    private UUID anchor;
    private int page;
    private int scroll;
    private int left;
    private int top;
    private int age;
    private int remark = Minecraft.getInstance().level == null ? 0 : (int)(Minecraft.getInstance().level.getGameTime() / 20L);
    private boolean choosingFriend;
    private int friendScroll;
    @Nullable
    private UUID looked;
    private float yaw = 200.0F;
    private float pitch = 8.0F;
    private boolean turning;
    private boolean turned;
    @Nullable
    private EditBox name;
    @Nullable
    private HoldButton destruct;
    private final List<Button> orders = new ArrayList<>();
    private final List<Button> alone = new ArrayList<>();

    public AssistantScreen(@Nullable BlockPos table) {
        super(Component.literal(ClientArmory.assistant()));
        this.table = table;
        HoloTableBlockEntity block = this.block();
        this.page = block == null ? 0 : block.page();
    }

    public static void open(@Nullable BlockPos table) {
        Minecraft.getInstance().setScreen(new AssistantScreen(table));
    }

    @Nullable
    private HoloTableBlockEntity block() {
        Minecraft mc = Minecraft.getInstance();
        return this.table != null && mc.level != null && mc.level.getBlockEntity(this.table) instanceof HoloTableBlockEntity block ? block : null;
    }

    private static List<ArmoryEntry> suits() {
        return ClientArmory.suits()
            .stream()
            .filter(entry -> ModSuits.byId(entry.suitId()) != null)
            .sorted(Comparator.comparing(entry -> entry.state() == ArmoryState.DESTROYED))
            .toList();
    }

    /** For pictures and tests. */
    public void choose(UUID suit) {
        this.chosen.add(suit);
        this.looked = suit;
    }

    public void turnTo(int next) {
        this.page = next;
        this.choosingFriend = false;
        if (this.table != null) {
            ModNetwork.sendToServer(new TablePagePacket(this.table, next));
        }

        this.rebuildWidgets();
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        this.orders.clear();
        this.alone.clear();
        this.destruct = null;
        String typed = this.name == null ? ClientArmory.assistant() : this.name.getValue();
        this.name = new EditBox(this.font, this.left + 8, this.top + 7, 74, 12, Component.translatable(KEY + "name"));
        this.name.setMaxLength(Assistant.NAME_LENGTH);
        this.name.setBordered(false);
        this.name.setTextColor(HoloStyle.ACCENT);
        this.name.setValue(typed);
        this.name.setTooltip(Tooltip.create(Component.translatable(KEY + "name.tooltip")));
        this.addRenderableWidget(this.name);
        boolean speaks = com.starksolution.config.ClientConfig.VOICE.get();
        boolean female = com.starksolution.config.ClientConfig.VOICE_FEMALE.get();
        this.addRenderableWidget(Button.builder(Component.literal("\u266a").withStyle(speaks ? net.minecraft.ChatFormatting.AQUA : net.minecraft.ChatFormatting.DARK_GRAY), button -> {
            com.starksolution.client.voice.AssistantVoice.turn(!speaks);
            this.sample();
        }).bounds(this.left + 84, this.top + 4, 13, 14).tooltip(Tooltip.create(Component.translatable(KEY + (speaks ? "voice.on" : "voice.off")))).build());
        this.addRenderableWidget(Button.builder(Component.literal(female ? "\u2640" : "\u2642"), button -> {
            com.starksolution.client.voice.AssistantVoice.setFemale(!female);
            this.sample();
        }).bounds(this.left + 98, this.top + 4, 13, 14).tooltip(Tooltip.create(Component.translatable(KEY + (female ? "voice.female" : "voice.male")))).build());
        if (this.page != 0) {
            return;
        }

        if (this.choosingFriend) {
            this.friends();
            return;
        }

        int x = this.left + VIEW_LEFT;
        int y = this.top + 117;
        this.order(Order.CALL, x, y, 70, false);
        this.order(Order.HOME, x + 72, y, 70, false);
        this.order(Order.FOLLOW, x, y + 16, 46, true);
        this.order(Order.DEFEND, x + 48, y + 16, 46, true);
        this.order(Order.STAY, x + 96, y + 16, 46, false);
        this.orders.add(this.addRenderableWidget(this.button("platform", x, y + 32, 142, button -> this.send(Order.PLATFORM, null))));
        this.orders.add(this.addRenderableWidget(this.button("send", x, y + 48, 60, button -> {
            this.choosingFriend = true;
            this.friendScroll = 0;
            this.rebuildWidgets();
        })));
        this.destruct = this.addRenderableWidget(
            new HoldButton(x + 62, y + 48, 80, 16, Component.translatable(KEY + "destruct"), AssistantOrders.HOLD_TICKS, () -> this.send(Order.ARM, null), () -> this.send(Order.DESTRUCT, null))
        );
        this.destruct.setTooltip(Tooltip.create(Component.translatable(KEY + "destruct.tooltip")));
        this.refresh();
    }

    /** A few words, to hear how it sounds now. */
    private void sample() {
        com.starksolution.client.voice.AssistantVoice.say(Component.translatable(KEY + "voice.sample", this.name.getValue()).getString(), true);
        this.rebuildWidgets();
    }

    private Button button(String text, int x, int y, int width, Button.OnPress press) {
        return Button.builder(Component.translatable(KEY + text), press)
            .bounds(x, y, width, 16)
            .tooltip(Tooltip.create(Component.translatable(KEY + text + ".tooltip")))
            .build();
    }

    private void order(Order order, int x, int y, int width, boolean needsMind) {
        Button button = this.addRenderableWidget(this.button(order.name().toLowerCase(java.util.Locale.ROOT), x, y, width, pressed -> this.send(order, null)));
        this.orders.add(button);
        if (needsMind) {
            this.alone.add(button);
        }
    }

    private void friends() {
        int x = this.left + VIEW_LEFT;
        List<PlayerInfo> players = this.others();
        for (int i = 0; i < 6 && this.friendScroll + i < players.size(); i++) {
            PlayerInfo friend = players.get(this.friendScroll + i);
            this.addRenderableWidget(Button.builder(Component.literal(friend.getProfile().getName()), button -> {
                this.send(Order.SEND, friend.getProfile().getId());
                this.choosingFriend = false;
                this.rebuildWidgets();
            }).bounds(x + 4, this.top + 38 + i * 18, VIEW_WIDTH - 8, 16).build());
        }

        this.addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> {
            this.choosingFriend = false;
            this.rebuildWidgets();
        }).bounds(x + 4, this.top + 150, VIEW_WIDTH - 8, 16).build());
    }

    private List<PlayerInfo> others() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getConnection() == null || mc.player == null
            ? List.of()
            : mc.getConnection()
                .getOnlinePlayers()
                .stream()
                .filter(info -> !info.getProfile().getId().equals(mc.player.getUUID()))
                .sorted(Comparator.comparing(info -> info.getProfile().getName(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private void send(Order order, @Nullable UUID friend) {
        List<UUID> wanted = this.chosen.stream().filter(id -> ClientArmory.find(id) != null).limit(AssistantOrders.MOST_SUITS).toList();
        if (!wanted.isEmpty()) {
            ModNetwork.sendToServer(new AssistantOrderPacket(order, wanted, friend));
        }
    }

    private void refresh() {
        List<ArmoryEntry> picked = suits().stream().filter(entry -> this.chosen.contains(entry.id()) && entry.state() != ArmoryState.DESTROYED).toList();
        this.orders.forEach(button -> button.active = !picked.isEmpty());
        boolean minds = picked.stream().anyMatch(entry -> ModSuits.byId(entry.suitId()).sentry());
        this.alone.forEach(button -> button.active = minds);
        if (this.destruct != null) {
            this.destruct.active = !picked.isEmpty();
        }
    }

    @Override
    public void tick() {
        this.age++;
        if (this.age % IDLE_TICKS == 0) {
            this.remark++;
        }

        if (this.name != null) {
            this.name.tick();
        }

        if (this.destruct != null) {
            this.destruct.tick();
        }

        this.refresh();
        if (this.table != null && this.block() == null) {
            this.onClose();
        }
    }

    @Override
    public void removed() {
        if (this.name != null && !this.name.getValue().equals(ClientArmory.assistant())) {
            ModNetwork.sendToServer(new AssistantNamePacket(this.name.getValue()));
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (this.name != null && this.name.isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            if (!this.name.getValue().equals(ClientArmory.assistant())) {
                ModNetwork.sendToServer(new AssistantNamePacket(this.name.getValue()));
            }

            this.setFocused(null);
            return true;
        }

        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean inList(double x, double y) {
        return this.page == 0 && x >= this.left + 6 && x < this.left + 6 + LIST_WIDTH && y >= this.top + LIST_TOP && y < this.top + LIST_TOP + ROWS * ROW;
    }

    private boolean inView(double x, double y) {
        return this.page == 0 && !this.choosingFriend && x >= this.left + VIEW_LEFT && x < this.left + VIEW_LEFT + VIEW_WIDTH && y >= this.top + 22 && y < this.top + 22 + VIEW_HEIGHT;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (this.name != null && !this.name.isMouseOver(x, y)) {
            this.setFocused(null);
        }

        int tab = this.tabAt(x, y);
        if (tab >= 0) {
            if (tab == TABS.length) {
                ModNetwork.sendToServer(new DepositActionPacket(null, false));
            } else {
                this.turnTo(tab);
            }

            return true;
        }

        if (this.page == 0 && x >= this.left + 6 && x < this.left + 6 + LIST_WIDTH && y >= this.top + 23 && y < this.top + LIST_TOP) {
            List<ArmoryEntry> whole = suits().stream().filter(entry -> entry.state() != ArmoryState.DESTROYED).toList();
            if (whole.stream().allMatch(entry -> this.chosen.contains(entry.id()))) {
                this.chosen.clear();
            } else {
                whole.forEach(entry -> this.chosen.add(entry.id()));
            }

            return true;
        }

        if (this.inList(x, y)) {
            List<ArmoryEntry> suits = suits();
            int row = this.scroll + (int)((y - this.top - LIST_TOP) / ROW);
            if (row < suits.size()) {
                ArmoryEntry entry = suits.get(row);
                this.looked = entry.id();
                this.anchor = Selection.click(suits.stream().map(ArmoryEntry::id).toList(), this.chosen, entry.id(), this.anchor, hasControlDown(), hasShiftDown());
            }

            return true;
        }

        if (this.inView(x, y)) {
            this.turning = true;
            this.turned = true;
            return true;
        }

        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        this.turning = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (this.turning) {
            this.yaw += (float)dx * 1.6F;
            this.pitch = Mth.clamp(this.pitch + (float)dy, -35.0F, 45.0F);
            return true;
        }

        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        int step = -(int)Math.signum(delta);
        if (this.choosingFriend) {
            this.friendScroll = Mth.clamp(this.friendScroll + step, 0, Math.max(0, this.others().size() - 6));
            this.rebuildWidgets();
        } else {
            this.scroll = Mth.clamp(this.scroll + step, 0, Math.max(0, suits().size() - ROWS));
        }

        return true;
    }

    /** A tablet has no room for the map and the energy. */
    private boolean shows(int tab) {
        return this.table != null || tab == 0 || tab == TABS.length;
    }

    /** From right to left: the deposit, then the pages. */
    private int tabAt(double x, double y) {
        if (y < this.top + 5 || y > this.top + 17) {
            return -1;
        }

        int right = this.left + WIDTH - 8;
        for (int tab = TABS.length; tab >= 0; tab--) {
            if (!this.shows(tab)) {
                continue;
            }

            int width = this.font.width(tab(tab));
            if (x >= right - width && x <= right) {
                return tab;
            }

            right -= width + 9;
        }

        return -1;
    }

    private static Component tab(int tab) {
        return Component.translatable(tab == TABS.length ? "screen.starkarmory.deposit" : KEY + "tab." + TABS[tab]);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        HoloStyle.window(graphics, this.left, this.top, WIDTH, HEIGHT);
        int right = this.left + WIDTH - 8;
        for (int tab = TABS.length; tab >= 0; tab--) {
            if (this.shows(tab)) {
                Component label = tab(tab);
                right -= this.font.width(label);
                graphics.drawString(this.font, label, right, this.top + 7, tab == this.page ? HoloStyle.ACCENT : HoloStyle.MUTED, false);
                right -= 9;
            }
        }

        switch (this.page) {
            case HoloTableBlockEntity.MAP -> this.map(graphics);
            case HoloTableBlockEntity.ENERGY -> this.energy(graphics);
            default -> this.suitPage(graphics, mouseX, mouseY, partialTick);
        }

        int y = this.top + HEIGHT - 27;
        graphics.fill(this.left + 6, y - 3, this.left + WIDTH - 6, y - 2, 0x603C8CA8);
        List<FormattedCharSequence> said = this.font.split(AssistantTexts.idle(this.remark), WIDTH - 20);
        for (int i = 0; i < Math.min(2, said.size()); i++) {
            graphics.drawString(this.font, said.get(i), this.left + 10, y + 2 + i * 10, HoloStyle.ACCENT, false);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void suitPage(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        List<ArmoryEntry> suits = suits();
        int x = this.left + 6;
        HoloStyle.panel(graphics, x, this.top + 22, LIST_WIDTH, LIST_TOP - 22 + ROWS * ROW + 1);
        long picked = suits.stream().filter(entry -> this.chosen.contains(entry.id())).count();
        graphics.drawString(this.font, Component.translatable(KEY + "chosen", picked, suits.size()), x + 5, this.top + 25, HoloStyle.MUTED, false);
        Component all = Component.translatable(KEY + "all");
        graphics.drawString(this.font, all, x + LIST_WIDTH - 5 - this.font.width(all), this.top + 25, HoloStyle.ACCENT, false);
        this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, suits.size() - ROWS));
        if (suits.isEmpty()) {
            int line = 0;
            for (FormattedCharSequence text : this.font.split(Component.translatable("screen.starkarmory.core.none_registered"), LIST_WIDTH - 12)) {
                graphics.drawString(this.font, text, x + 6, this.top + LIST_TOP + 6 + line++ * 10, HoloStyle.MUTED, false);
            }
        }

        for (int i = 0; i < ROWS && this.scroll + i < suits.size(); i++) {
            ArmoryEntry entry = suits.get(this.scroll + i);
            int y = this.top + LIST_TOP + i * ROW;
            boolean gone = entry.state() == ArmoryState.DESTROYED;
            boolean marked = !gone && this.chosen.contains(entry.id());
            if (marked) {
                graphics.fill(x + 1, y, x + LIST_WIDTH - 1, y + ROW - 1, 0x5030A0D0);
            } else if (mouseX >= x && mouseX < x + LIST_WIDTH && mouseY >= y && mouseY < y + ROW) {
                graphics.fill(x + 1, y, x + LIST_WIDTH - 1, y + ROW - 1, 0x2830A0D0);
            }

            graphics.renderOutline(x + 4, y + 5, 9, 9, gone ? 0xFF4A4650 : HoloStyle.EDGE);
            if (marked) {
                graphics.fill(x + 6, y + 7, x + 11, y + 12, HoloStyle.ACCENT);
            }

            SuitDefinition suit = ModSuits.byId(entry.suitId());
            graphics.drawString(this.font, this.font.plainSubstrByWidth(Component.translatable(suit.translationKey()).getString(), 132), x + 17, y + 2, gone ? HoloStyle.MUTED : HoloStyle.TEXT, false);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(AssistantTexts.state(entry).getString(), 98), x + 17, y + 11, gone ? HoloStyle.BAD : HoloStyle.MUTED, false);
            if (!gone) {
                HoloStyle.bar(graphics, x + 119, y + 13, 30, 3, entry.energy() / 1000.0F, entry.energy() < 150 ? HoloStyle.BAD : HoloStyle.GOOD);
            }
        }

        if (suits.size() > ROWS) {
            int track = ROWS * ROW - 2;
            int size = Math.max(8, track * ROWS / suits.size());
            int at = this.top + LIST_TOP + (track - size) * this.scroll / (suits.size() - ROWS);
            graphics.fill(x + LIST_WIDTH - 3, at, x + LIST_WIDTH - 1, at + size, HoloStyle.EDGE);
        }

        int viewX = this.left + VIEW_LEFT;
        if (this.choosingFriend) {
            HoloStyle.panel(graphics, viewX, this.top + 22, VIEW_WIDTH, 148);
            graphics.drawString(this.font, Component.translatable(KEY + (this.others().isEmpty() ? "nobody" : "to_whom")), viewX + 5, this.top + 26, HoloStyle.MUTED, false);
            return;
        }

        HoloStyle.panel(graphics, viewX, this.top + 22, VIEW_WIDTH, VIEW_HEIGHT);
        ArmoryEntry entry = this.looked == null ? null : ClientArmory.find(this.looked);
        if (entry == null && !suits.isEmpty()) {
            entry = suits.get(0);
        }

        SuitDefinition suit = entry == null ? null : ModSuits.byId(entry.suitId());
        if (suit != null) {
            float turn = this.turned ? this.yaw : this.yaw + (this.age + partialTick) * 1.2F;
            graphics.enableScissor(viewX + 1, this.top + 23, viewX + VIEW_WIDTH - 1, this.top + 21 + VIEW_HEIGHT);
            drawSuit(graphics, suit, viewX + VIEW_WIDTH / 2, this.top + 101, 37.0F, turn, this.pitch, partialTick);
            graphics.disableScissor();
            String where = entry.state() == ArmoryState.DEPOSIT || entry.state() == ArmoryState.ORBIT
                ? ""
                : entry.pos().getX() + " " + entry.pos().getY() + " " + entry.pos().getZ() + "  " + entry.dimension().getPath();
            graphics.drawString(this.font, where, viewX + VIEW_WIDTH - 4 - this.font.width(where), this.top + 102, HoloStyle.MUTED, false);
        }
    }

    /** Feet at the given point; yaw turns it on itself, pitch looks at it from above or below. */
    static void drawSuit(GuiGraphics graphics, SuitDefinition suit, int x, int feet, float scale, float yaw, float pitch, float partialTick) {
        drawSuit(graphics, suit, x, feet, scale, yaw, pitch, partialTick, 0);
    }

    /** As a see-through projection when argb is not zero. */
    public static void drawSuit(GuiGraphics graphics, SuitDefinition suit, int x, int feet, float scale, float yaw, float pitch, float partialTick, int argb) {
        Minecraft mc = Minecraft.getInstance();
        float size = suit.mech() ? scale * 0.7F : scale;
        float middle = suit.mech() ? 1.35F : 0.93F;
        PoseStack pose = graphics.pose();
        graphics.flush();
        pose.pushPose();
        pose.translate(x, feet - middle * size, 150.0F);
        pose.mulPoseMatrix(new Matrix4f().scaling(size, size, -size));
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.translate(0.0F, -middle, 0.0F);
        Lighting.setupForEntityInInventory();
        SuitDisplay.model(mc.level, suit, yaw, partialTick, pose, graphics.bufferSource(), argb);
        graphics.flush();
        pose.popPose();
        Lighting.setupFor3DItems();
    }

    private void map(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        HoloTableBlockEntity block = this.block();
        if (mc.level == null || block == null) {
            return;
        }

        BlockPos center = BlockPos.containing(block.center());
        ZoneMap zone = ZoneMap.around(mc.level, center);
        int cell = 2;
        int size = ZoneMap.SIDE * cell;
        int x = this.left + 8;
        int y = this.top + 30;
        HoloStyle.panel(graphics, x - 2, y - 2, size + 4, size + 4);
        graphics.drawManaged(() -> {
            for (int row = 0; row < ZoneMap.SIDE; row++) {
                for (int column = 0; column < ZoneMap.SIDE; column++) {
                    if (zone.height(column, row) != ZoneMap.UNKNOWN) {
                        int px = x + column * cell;
                        int py = y + row * cell;
                        graphics.fill(px, py, px + cell, py + cell, 0xFF000000 | zone.color(column, row));
                    }
                }
            }
        });
        graphics.drawString(this.font, Component.translatable(KEY + "north"), x + size / 2 - 3, y + 1, HoloStyle.TEXT, true);
        int line = 0;
        int listX = x + size + 10;
        for (ArmoryEntry entry : suits()) {
            if (entry.state() == ArmoryState.ORBIT || entry.state() == ArmoryState.DEPOSIT) {
                continue;
            }

            int dx = entry.pos().getX() - center.getX();
            int dz = entry.pos().getZ() - center.getZ();
            boolean here = entry.dimension().equals(mc.level.dimension().location());
            boolean shown = here && Math.abs(dx) < ZoneMap.RADIUS && Math.abs(dz) < ZoneMap.RADIUS;
            int color = 0xFF000000 | ModSuits.byId(entry.suitId()).palette().primary();
            if (shown) {
                int px = x + (dx + ZoneMap.RADIUS) * cell;
                int py = y + (dz + ZoneMap.RADIUS) * cell;
                graphics.fill(px - 3, py - 3, px + 4, py + 4, 0xFFFFFFFF);
                graphics.fill(px - 2, py - 2, px + 3, py + 3, color);
            }

            if (line < 7) {
                int ly = y + line * 19;
                graphics.fill(listX, ly + 1, listX + 6, ly + 7, 0xFFFFFFFF);
                graphics.fill(listX + 1, ly + 2, listX + 5, ly + 6, color);
                graphics.drawString(this.font, this.font.plainSubstrByWidth(Component.translatable(ModSuits.byId(entry.suitId()).translationKey()).getString(), 146), listX + 10, ly, HoloStyle.TEXT, false);
                Component far = here
                    ? Component.translatable(KEY + "distance", Math.round(Math.sqrt(dx * (double)dx + dz * (double)dz)))
                    : Component.literal(entry.dimension().getPath());
                graphics.drawString(this.font, far, listX + 10, ly + 9, HoloStyle.MUTED, false);
                line++;
            }
        }
    }

    private void energy(GuiGraphics graphics) {
        HoloTableBlockEntity block = this.block();
        List<HoloTableBlockEntity.Reactor> reactors = block == null ? List.of() : block.reactors();
        if (reactors.isEmpty()) {
            graphics.drawString(this.font, Component.translatable(KEY + "energy.none"), this.left + 12, this.top + 34, HoloStyle.MUTED, false);
            return;
        }

        long made = 0L;
        long spent = 0L;
        for (int i = 0; i < reactors.size(); i++) {
            HoloTableBlockEntity.Reactor reactor = reactors.get(i);
            made += reactor.output();
            spent += reactor.spent();
            int y = this.top + 40 + i * 24;
            graphics.drawString(this.font, Component.translatable(KEY + "energy.reactor", i + 1, reactor.blocks()), this.left + 12, y, HoloStyle.TEXT, false);
            String stored = AssistantTexts.amount(reactor.stored()) + " / " + AssistantTexts.amount(reactor.capacity()) + " FE";
            graphics.drawString(this.font, stored, this.left + WIDTH - 12 - this.font.width(stored), y, HoloStyle.MUTED, false);
            HoloStyle.bar(graphics, this.left + 13, y + 11, WIDTH - 26, 5, reactor.ratio(), reactor.ratio() < 0.15F ? HoloStyle.BAD : HoloStyle.ACCENT);
        }

        graphics.drawString(this.font, Component.translatable(KEY + "energy.flow", AssistantTexts.amount(made), AssistantTexts.amount(spent)), this.left + 12, this.top + 26, HoloStyle.GOOD, false);
    }
}

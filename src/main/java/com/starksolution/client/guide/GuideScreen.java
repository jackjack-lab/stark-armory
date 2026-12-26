package com.starksolution.client.guide;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starksolution.client.screen.HoloStyle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class GuideScreen extends Screen {
    private static final int CHAPTER_ROW = 18;
    private static final int ENTRY_ROW = 11;
    private static final int HEADER = -2;
    private static final int INTRO = -1;
    private static int lastChapter;
    private static int lastEntry;
    private static int lastPage;
    private final GuideBook book;
    private final Deque<int[]> history = new ArrayDeque<>();
    private final List<int[]> rows = new ArrayList<>();
    private List<List<GuideLayout.Element>> pages = List.of(List.of());
    private int chapter;
    private int entry;
    private int page;
    private int sideHeight;
    private double sideScroll;
    private int left;
    private int top;
    private int windowWidth;
    private int windowHeight;
    private int sideX;
    private int sideY;
    private int sideWidth;
    private int sideViewHeight;
    private int contentX;
    private int contentY;
    private int contentWidth;
    private int contentHeight;

    private GuideScreen() {
        super(Component.translatable("item.starkarmory.stark_manual"));
        this.book = GuideBook.load();
        this.chapter = lastChapter;
        this.entry = lastEntry;
        this.page = lastPage;
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideScreen());
    }

    /** Opens the manual on a page of the given entry. */
    public static void open(String target, int page) {
        open();
        if (Minecraft.getInstance().screen instanceof GuideScreen screen && screen.open(target)) {
            screen.show(screen.chapter, screen.entry, page);
        }
    }

    @Override
    protected void init() {
        this.windowWidth = Math.min(this.width - 16, 480);
        this.windowHeight = Math.min(this.height - 16, 300);
        this.left = (this.width - this.windowWidth) / 2;
        this.top = (this.height - this.windowHeight) / 2;
        this.sideX = this.left + 6;
        this.sideY = this.top + 22;
        this.sideWidth = Mth.clamp(this.windowWidth / 3, 96, 150);
        this.sideViewHeight = this.windowHeight - 28;
        this.contentX = this.sideX + this.sideWidth + 10;
        this.contentWidth = this.left + this.windowWidth - 10 - this.contentX;
        this.contentY = this.top + 40;
        this.contentHeight = this.windowHeight - 40 - 20;
        this.show(this.chapter, this.entry, this.page);
    }

    private void show(int chapterIndex, int entryIndex, int pageIndex) {
        List<GuideBook.Chapter> chapters = this.book.chapters();
        if (!chapters.isEmpty()) {
            this.chapter = Mth.clamp(chapterIndex, 0, chapters.size() - 1);
            GuideBook.Chapter open = chapters.get(this.chapter);
            int lowest = open.intro() != null ? -1 : 0;
            this.entry = Mth.clamp(entryIndex, lowest, Math.max(lowest, open.entries().size() - 1));
            GuideBook.Entry shown = this.current();
            GuideLayout.Writer writer = new GuideLayout.Writer(this.font, this.contentWidth);
            if (shown != null) {
                shown.content().accept(writer);
            }

            this.pages = GuideLayout.paginate(writer.elements(), this.contentHeight);
            this.page = Mth.clamp(pageIndex, 0, this.pages.size() - 1);
            lastChapter = this.chapter;
            lastEntry = this.entry;
            lastPage = this.page;
            this.layoutRows();
        }
    }

    private void go(int chapterIndex, int entryIndex) {
        if (chapterIndex != this.chapter || entryIndex != this.entry) {
            this.history.push(new int[]{this.chapter, this.entry, this.page});
            this.show(chapterIndex, entryIndex, 0);
            this.revealSelected();
            this.pageSound();
        }
    }

    private void back() {
        if (!this.history.isEmpty()) {
            int[] previous = this.history.pop();
            this.show(previous[0], previous[1], previous[2]);
            this.revealSelected();
            this.pageSound();
        }
    }

    private void turn(int delta) {
        int next = Mth.clamp(this.page + delta, 0, this.pages.size() - 1);
        if (next != this.page) {
            this.page = next;
            lastPage = this.page;
            this.pageSound();
        }
    }

    private boolean open(String target) {
        int slash = target.indexOf(47);
        String chapterId = slash < 0 ? target : target.substring(0, slash);
        String entryId = slash < 0 ? null : target.substring(slash + 1);
        List<GuideBook.Chapter> chapters = this.book.chapters();

        for (int c = 0; c < chapters.size(); c++) {
            GuideBook.Chapter candidate = chapters.get(c);
            if (candidate.id().equals(chapterId)) {
                int index = candidate.intro() != null ? -1 : 0;
                if (entryId != null) {
                    GuideBook.Entry found = candidate.entry(entryId);
                    if (found == null) {
                        return false;
                    }

                    index = found == candidate.intro() ? -1 : candidate.entries().indexOf(found);
                }

                this.go(c, index);
                return true;
            }
        }

        return false;
    }

    @Nullable
    private GuideBook.Entry current() {
        if (this.book.chapters().isEmpty()) {
            return null;
        } else {
            GuideBook.Chapter open = this.book.chapters().get(this.chapter);
            if (this.entry == -1) {
                return open.intro();
            } else {
                return this.entry >= 0 && this.entry < open.entries().size() ? open.entries().get(this.entry) : null;
            }
        }
    }

    private void pageSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    private void layoutRows() {
        this.rows.clear();
        int y = 0;
        List<GuideBook.Chapter> chapters = this.book.chapters();

        for (int c = 0; c < chapters.size(); c++) {
            this.rows.add(new int[]{c, -2, y, 18});
            y += 18;
            if (c == this.chapter) {
                GuideBook.Chapter open = chapters.get(c);
                if (open.intro() != null) {
                    this.rows.add(new int[]{c, -1, y, 11});
                    y += 11;
                }

                for (int e = 0; e < open.entries().size(); e++) {
                    this.rows.add(new int[]{c, e, y, 11});
                    y += 11;
                }
            }
        }

        this.sideHeight = y;
        this.sideScroll = Mth.clamp(this.sideScroll, 0.0, this.maxSideScroll());
    }

    private double maxSideScroll() {
        return Math.max(0, this.sideHeight - (this.sideViewHeight - 6));
    }

    private void revealSelected() {
        for (int[] row : this.rows) {
            if (row[0] == this.chapter && row[1] == this.entry) {
                int view = this.sideViewHeight - 6;
                if (row[2] < this.sideScroll) {
                    this.sideScroll = Math.max(0, row[2] - 18);
                }

                if (row[2] + row[3] > this.sideScroll + view) {
                    this.sideScroll = row[2] + row[3] - view;
                }

                this.sideScroll = Mth.clamp(this.sideScroll, 0.0, this.maxSideScroll());
                return;
            }
        }
    }

    @Nullable
    private int[] rowAt(double mouseX, double mouseY) {
        if (!(mouseX < this.sideX)
            && !(mouseX >= this.sideX + this.sideWidth)
            && !(mouseY < this.sideY + 2)
            && !(mouseY >= this.sideY + this.sideViewHeight - 2)) {
            double local = mouseY - (this.sideY + 3) + this.sideScroll;

            for (int[] row : this.rows) {
                if (local >= row[2] && local < row[2] + row[3]) {
                    return row;
                }
            }

            return null;
        } else {
            return null;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        HoloStyle.window(graphics, this.left, this.top, this.windowWidth, this.windowHeight);
        graphics.drawString(this.font, this.book.title(), this.left + 10, this.top + 7, -11544321, false);
        int subtitleX = this.left + 18 + this.font.width(this.book.title());
        if (subtitleX + this.font.width(this.book.subtitle()) < this.left + this.windowWidth - 70) {
            graphics.drawString(this.font, this.book.subtitle(), subtitleX, this.top + 7, -8743260, false);
        }

        graphics.fill(this.left + 6, this.top + 18, this.left + this.windowWidth - 6, this.top + 19, -13730151);
        if (!this.history.isEmpty()) {
            Component label = Component.literal("< ").append(Component.translatable("guide.starkarmory.back"));
            int x = this.left + this.windowWidth - 10 - this.font.width(label);
            boolean hover = inside(mouseX, mouseY, x - 2, this.top + 4, this.font.width(label) + 4, 12);
            graphics.drawString(this.font, label, x, this.top + 7, hover ? -11544321 : -2558721, false);
        }

        this.renderSide(graphics, mouseX, mouseY);
        GuideLayout.Hover hover = this.renderPage(graphics, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (!hover.stack.isEmpty()) {
            graphics.renderTooltip(this.font, hover.stack, mouseX, mouseY);
        } else if (hover.style != null) {
            graphics.renderComponentHoverEffect(this.font, hover.style, mouseX, mouseY);
        }
    }

    private void renderSide(GuiGraphics graphics, int mouseX, int mouseY) {
        HoloStyle.panel(graphics, this.sideX, this.sideY, this.sideWidth, this.sideViewHeight);
        int[] hovered = this.rowAt(mouseX, mouseY);
        graphics.enableScissor(this.sideX + 1, this.sideY + 2, this.sideX + this.sideWidth - 1, this.sideY + this.sideViewHeight - 2);
        int base = this.sideY + 3 - (int)Math.round(this.sideScroll);
        List<GuideBook.Chapter> chapters = this.book.chapters();

        for (int[] row : this.rows) {
            int y = base + row[2];
            if (y + row[3] >= this.sideY && y <= this.sideY + this.sideViewHeight) {
                GuideBook.Chapter owner = chapters.get(row[0]);
                boolean hover = hovered == row;
                if (row[1] == -2) {
                    boolean selected = row[0] == this.chapter;
                    if (selected || hover) {
                        graphics.fill(this.sideX + 2, y, this.sideX + this.sideWidth - 2, y + 18 - 1, selected ? 1345224345 : 674135705);
                    }

                    if (!owner.icon().isEmpty()) {
                        graphics.renderItem(owner.icon(), this.sideX + 4, y + 1);
                    }

                    graphics.drawString(
                        this.font, this.trim(owner.title(), this.sideWidth - 30), this.sideX + 23, y + 5, selected ? -11544321 : -2558721, false
                    );
                } else {
                    GuideBook.Entry shown = row[1] == -1 ? owner.intro() : owner.entries().get(row[1]);
                    if (shown != null) {
                        boolean selected = row[0] == this.chapter && row[1] == this.entry;
                        if (selected) {
                            graphics.fill(this.sideX + 10, y, this.sideX + this.sideWidth - 3, y + 11 - 1, 1345224345);
                        }

                        graphics.drawString(
                            this.font,
                            this.trim(shown.title(), this.sideWidth - 20),
                            this.sideX + 13,
                            y + 1,
                            selected ? -11544321 : (hover ? -2558721 : -8743260),
                            false
                        );
                    }
                }
            }
        }

        graphics.disableScissor();
        double max = this.maxSideScroll();
        if (max > 0.0) {
            int track = this.sideViewHeight - 6;
            int bar = Math.max(12, track * track / this.sideHeight);
            int barY = this.sideY + 3 + (int)((track - bar) * this.sideScroll / max);
            graphics.fill(this.sideX + this.sideWidth - 3, barY, this.sideX + this.sideWidth - 1, barY + bar, -13730151);
        }
    }

    private GuideLayout.Hover renderPage(GuiGraphics graphics, int mouseX, int mouseY) {
        GuideLayout.Hover hover = new GuideLayout.Hover();
        GuideBook.Entry shown = this.current();
        if (shown == null) {
            return hover;
        }

        int titleX = this.contentX;
        if (!shown.icon().isEmpty()) {
            graphics.renderItem(shown.icon(), this.contentX, this.top + 21);
            titleX += 20;
        } else if (shown.glyph() != null) {
            RenderSystem.enableBlend();
            graphics.setColor(0.31F, 0.85F, 1.0F, 1.0F);
            graphics.blit(shown.glyph(), this.contentX, this.top + 21, 16, 16, 0.0F, 0.0F, 32, 32, 32, 32);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            titleX += 20;
        }

        Component title = GuideText.colored(shown.title(), 5232895).withStyle(s -> s.withBold(true));
        int room = this.contentX + this.contentWidth - titleX;
        if (this.font.width(title) <= room) {
            graphics.drawString(this.font, title, titleX, this.top + 25, -11544321, false);
        } else {
            graphics.drawString(this.font, this.trim(shown.title(), room), titleX, this.top + 25, -11544321, false);
        }

        graphics.fill(this.contentX, this.top + 37, this.contentX + this.contentWidth, this.top + 38, 1613659801);
        int y = this.contentY;

        for (GuideLayout.Element element : this.pages.get(this.page)) {
            element.render(graphics, this.font, this.contentX, y, this.contentWidth, mouseX, mouseY, hover);
            y += element.height();
        }

        int footer = this.top + this.windowHeight - 15;
        if (this.pages.size() > 1) {
            Component counter = Component.translatable("guide.starkarmory.page", this.page + 1, this.pages.size());
            graphics.drawString(this.font, counter, this.contentX + (this.contentWidth - this.font.width(counter)) / 2, footer, -8743260, false);
            if (this.page > 0) {
                this.arrow(graphics, this.contentX, footer, false, inside(mouseX, mouseY, this.contentX - 2, footer - 3, 16, 13));
            }

            if (this.page < this.pages.size() - 1) {
                int x = this.contentX + this.contentWidth - 12;
                this.arrow(graphics, x, footer, true, inside(mouseX, mouseY, x - 2, footer - 3, 16, 13));
            }
        }

        return hover;
    }

    private void arrow(GuiGraphics graphics, int x, int y, boolean right, boolean hover) {
        int color = hover ? -1 : -11544321;

        for (int i = 0; i < 5; i++) {
            int column = right ? x + 3 + i : x + 7 - i;
            graphics.fill(column, y + i, column + 1, y + 9 - i, color);
        }
    }

    private String trim(Component text, int maxWidth) {
        String plain = text.getString();
        return this.font.width(text) <= maxWidth ? plain : this.font.plainSubstrByWidth(plain, Math.max(0, maxWidth - this.font.width("..."))) + "...";
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (!this.history.isEmpty()) {
            Component label = Component.literal("< ").append(Component.translatable("guide.starkarmory.back"));
            int x = this.left + this.windowWidth - 10 - this.font.width(label);
            if (inside(mouseX, mouseY, x - 2, this.top + 4, this.font.width(label) + 4, 12)) {
                this.back();
                return true;
            }
        }

        int[] row = this.rowAt(mouseX, mouseY);
        if (row != null) {
            if (row[1] == -2) {
                GuideBook.Chapter target = this.book.chapters().get(row[0]);
                this.go(row[0], target.intro() != null ? -1 : 0);
            } else {
                this.go(row[0], row[1]);
            }

            return true;
        } else {
            int footer = this.top + this.windowHeight - 15;
            if (this.pages.size() > 1) {
                if (this.page > 0 && inside(mouseX, mouseY, this.contentX - 2, footer - 3, 16, 13)) {
                    this.turn(-1);
                    return true;
                }

                int x = this.contentX + this.contentWidth - 12;
                if (this.page < this.pages.size() - 1 && inside(mouseX, mouseY, x - 2, footer - 3, 16, 13)) {
                    this.turn(1);
                    return true;
                }
            }

            Style style = this.styleAt(mouseX, mouseY);
            return style != null && this.handleComponentClicked(style) ? true : super.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Nullable
    private Style styleAt(double mouseX, double mouseY) {
        if (!(mouseX < this.contentX) && !(mouseX >= this.contentX + this.contentWidth)) {
            int y = this.contentY;

            for (GuideLayout.Element element : this.pages.get(this.page)) {
                if (mouseY >= y && mouseY < y + element.height()) {
                    return element.styleAt(this.font, (int)mouseX - this.contentX, (int)mouseY - y);
                }

                y += element.height();
            }

            return null;
        } else {
            return null;
        }
    }

    @Override
    public boolean handleComponentClicked(@Nullable Style style) {
        ClickEvent click = style == null ? null : style.getClickEvent();
        return click != null && click.getAction() == Action.CHANGE_PAGE && click.getValue().startsWith("starkarmory:")
            ? this.open(click.getValue().substring("starkarmory:".length()))
            : super.handleComponentClicked(style);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.rowAt(mouseX, mouseY) == null && !inside(mouseX, mouseY, this.sideX, this.sideY, this.sideWidth, this.sideViewHeight)) {
            if (inside(mouseX, mouseY, this.contentX, this.top + 20, this.contentWidth, this.windowHeight - 20)) {
                this.turn(delta < 0.0 ? 1 : -1);
                return true;
            } else {
                return super.mouseScrolled(mouseX, mouseY, delta);
            }
        } else {
            this.sideScroll = Mth.clamp(this.sideScroll - delta * 11.0 * 3.0, 0.0, this.maxSideScroll());
            return true;
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case 259:
                this.back();
                return true;
            case 260:
            case 261:
            case 264:
            case 265:
            default:
                return super.keyPressed(key, scanCode, modifiers);
            case 262:
            case 267:
                this.turn(1);
                return true;
            case 263:
            case 266:
                this.turn(-1);
                return true;
        }
    }
}

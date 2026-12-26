package com.starksolution.client.guide;

import java.util.Map;
import com.starksolution.client.screen.HoloStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.common.crafting.IShapedRecipe;
import org.jetbrains.annotations.Nullable;

final class GuideLayout {
    static final int LINE = 10;
    private static final int SLOT = 18;

    private GuideLayout() {
    }

    private static ItemStack cycle(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[(int)(Util.getMillis() / 1000L % items.length)];
    }

    private static void slot(GuiGraphics graphics, Font font, ItemStack stack, int x, int y, int mouseX, int mouseY, GuideLayout.Hover hover) {
        HoloStyle.slot(graphics, x, y);
        if (!stack.isEmpty()) {
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(font, stack, x, y);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                hover.stack = stack;
            }
        }
    }

    private static void arrow(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y + 3, x + 12, y + 5, -11544321);

        for (int i = 0; i < 4; i++) {
            graphics.fill(x + 12 + i, y + i, x + 13 + i, y + 8 - i, -11544321);
        }
    }

    static List<List<GuideLayout.Element>> paginate(List<GuideLayout.Element> elements, int pageHeight) {
        List<List<GuideLayout.Element>> pages = new ArrayList<>();
        List<GuideLayout.Element> page = new ArrayList<>();
        int used = 0;

        for (GuideLayout.Element element : elements) {
            if (element.pageBreak()) {
                if (!page.isEmpty()) {
                    pages.add(page);
                    page = new ArrayList<>();
                    used = 0;
                }
            } else if (!page.isEmpty() || !(element instanceof GuideLayout.Gap)) {
                int needed = element.height() + element.keepWithNext();
                if (!page.isEmpty() && used + needed > pageHeight) {
                    pages.add(page);
                    page = new ArrayList<>();
                    used = 0;
                    if (element instanceof GuideLayout.Gap) {
                        continue;
                    }
                }

                page.add(element);
                used += element.height();
            }
        }

        if (!page.isEmpty() || pages.isEmpty()) {
            pages.add(page);
        }

        return pages;
    }

    interface Element {
        int height();

        void render(GuiGraphics var1, Font var2, int var3, int var4, int var5, int var6, int var7, GuideLayout.Hover var8);

        @Nullable
        default Style styleAt(Font font, int localX, int localY) {
            return null;
        }

        default int keepWithNext() {
            return 0;
        }

        default boolean pageBreak() {
            return false;
        }
    }

    record Gap(int height) implements GuideLayout.Element {
        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int width, int mouseX, int mouseY, GuideLayout.Hover hover) {
        }
    }

    static final class Hover {
        ItemStack stack = ItemStack.EMPTY;
        @Nullable
        Style style;
    }

    record ItemRow(List<Supplier<ItemStack>> stacks, int perRow) implements GuideLayout.Element {
        @Override
        public int height() {
            return (this.stacks.size() + this.perRow - 1) / this.perRow * 18 + 2;
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int width, int mouseX, int mouseY, GuideLayout.Hover hover) {
            for (int i = 0; i < this.stacks.size(); i++) {
                int sx = x + 1 + i % this.perRow * 18;
                int sy = y + 1 + i / this.perRow * 18;
                GuideLayout.slot(graphics, font, this.stacks.get(i).get(), sx, sy, mouseX, mouseY, hover);
            }
        }
    }

    /** Drawings made of blocks, side by side and standing on the same line; a space leaves its place empty. */
    record Drawings(List<List<String>> drawings, Map<Character, ItemStack> key) implements GuideLayout.Element {
        @Override
        public int height() {
            return this.drawings.stream().mapToInt(List::size).max().orElse(0) * 18 + 2;
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int width, int mouseX, int mouseY, GuideLayout.Hover hover) {
            int left = x + 1;
            for (List<String> rows : this.drawings) {
                int top = y + this.height() - 1 - rows.size() * 18;
                int wide = 0;
                for (int row = 0; row < rows.size(); row++) {
                    String letters = rows.get(row);
                    wide = Math.max(wide, letters.length());
                    for (int column = 0; column < letters.length(); column++) {
                        ItemStack stack = this.key.get(letters.charAt(column));
                        if (stack != null) {
                            GuideLayout.slot(graphics, font, stack, left + column * 18, top + row * 18, mouseX, mouseY, hover);
                        }
                    }
                }

                left += (wide + 1) * 18;
            }
        }
    }

    private record PageBreak() implements GuideLayout.Element {
        @Override
        public int height() {
            return 0;
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int width, int mouseX, int mouseY, GuideLayout.Hover hover) {
        }

        @Override
        public boolean pageBreak() {
            return true;
        }
    }

    record RecipeView(Recipe<?> recipe) implements GuideLayout.Element {
        @Override
        public int height() {
            return this.recipe instanceof AbstractCookingRecipe ? 22 : 58;
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int width, int mouseX, int mouseY, GuideLayout.Hover hover) {
            ItemStack result = this.recipe.getResultItem(Minecraft.getInstance().level.registryAccess());
            List<Ingredient> ingredients = this.recipe.getIngredients();
            if (this.recipe instanceof AbstractCookingRecipe) {
                GuideLayout.slot(
                    graphics, font, GuideLayout.cycle(ingredients.isEmpty() ? Ingredient.EMPTY : ingredients.get(0)), x + 1, y + 2, mouseX, mouseY, hover
                );
                graphics.drawString(font, Component.translatable("guide.starkarmory.recipe.cooking"), x + 24, y + 6, -8743260, false);
                int arrowX = x + 26 + font.width(Component.translatable("guide.starkarmory.recipe.cooking"));
                GuideLayout.arrow(graphics, arrowX, y + 6);
                GuideLayout.slot(graphics, font, result, arrowX + 22, y + 2, mouseX, mouseY, hover);
            } else {
                for (int i = 0; i < 9; i++) {
                    HoloStyle.slot(graphics, x + 1 + i % 3 * 18, y + 1 + i / 3 * 18);
                }

                int columns = this.recipe instanceof IShapedRecipe<?> shaped ? Math.max(1, shaped.getRecipeWidth()) : 3;

                for (int i = 0; i < ingredients.size() && i < 9; i++) {
                    int sx = x + 1 + i % columns * 18;
                    int sy = y + 1 + i / columns * 18;
                    GuideLayout.slot(graphics, font, GuideLayout.cycle(ingredients.get(i)), sx, sy, mouseX, mouseY, hover);
                }

                GuideLayout.arrow(graphics, x + 54 + 8, y + 18 + 6);
                GuideLayout.slot(graphics, font, result, x + 54 + 32, y + 18 + 1, mouseX, mouseY, hover);
            }
        }
    }

    record TextLine(FormattedCharSequence text, int indent, boolean bullet, int keepWithNext) implements GuideLayout.Element {
        @Override
        public int height() {
            return 10;
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int width, int mouseX, int mouseY, GuideLayout.Hover hover) {
            if (this.bullet) {
                graphics.fill(x + this.indent - 6, y + 3, x + this.indent - 3, y + 6, -11544321);
            }

            graphics.drawString(font, this.text, x + this.indent, y, -2558721, false);
            Style style = mouseY >= y && mouseY < y + 10 - 1 ? this.styleAt(font, mouseX - x, 0) : null;
            if (style != null && style.getHoverEvent() != null) {
                hover.style = style;
            }
        }

        @Nullable
        @Override
        public Style styleAt(Font font, int localX, int localY) {
            return localY >= 0 && localY < 10 && localX >= this.indent ? font.getSplitter().componentStyleAtWidth(this.text, localX - this.indent) : null;
        }
    }

    static final class Writer {
        private final Font font;
        private final int width;
        private final List<GuideLayout.Element> elements = new ArrayList<>();
        private boolean afterBullet;

        Writer(Font font, int width) {
            this.font = font;
            this.width = width;
        }

        Font font() {
            return this.font;
        }

        int width() {
            return this.width;
        }

        List<GuideLayout.Element> elements() {
            return this.elements;
        }

        void paragraph(Component text) {
            if (this.afterBullet) {
                this.gap(3);
            }

            this.afterBullet = false;
            this.lines(text, 0, false, 0);
            this.gap(4);
        }

        void detail(Component text) {
            this.lines(text, 9, false, 0);
            this.gap(3);
        }

        void bullet(Component text) {
            this.lines(text, 9, true, 0);
            this.gap(1);
            this.afterBullet = true;
        }

        void heading(Component text) {
            this.afterBullet = false;
            if (!this.elements.isEmpty() && !this.elements.get(this.elements.size() - 1).pageBreak()) {
                this.gap(4);
            }

            this.lines(GuideText.colored(text, 5232895).withStyle(s -> s.withBold(true)), 0, false, 20);
            this.gap(2);
        }

        void lines(Component text, int indent, boolean bullet, int keepWithNext) {
            List<FormattedCharSequence> split = this.font.split(text, Math.max(20, this.width - indent));

            for (int i = 0; i < split.size(); i++) {
                this.elements.add(new GuideLayout.TextLine(split.get(i), indent, bullet && i == 0, keepWithNext));
            }
        }

        void gap(int height) {
            this.elements.add(new GuideLayout.Gap(height));
        }

        void pageBreak() {
            this.elements.add(new GuideLayout.PageBreak());
        }

        void items(List<Supplier<ItemStack>> stacks) {
            if (!stacks.isEmpty()) {
                this.elements.add(new GuideLayout.ItemRow(List.copyOf(stacks), Math.max(1, (this.width - 2) / 18)));
                this.gap(3);
            }
        }

        void drawings(List<List<String>> drawings, Map<Character, ItemStack> key) {
            this.elements.add(new GuideLayout.Drawings(drawings, key));
            this.gap(3);
        }

        void recipe(Recipe<?> recipe) {
            this.elements.add(new GuideLayout.RecipeView(recipe));
            this.gap(4);
        }
    }
}

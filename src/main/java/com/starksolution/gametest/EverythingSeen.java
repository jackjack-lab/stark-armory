package com.starksolution.gametest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starksolution.StarkSolution;
import com.starksolution.client.guide.GuideScreen;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;

/** Everything a player can look at, drawn once: pages, names, tooltips, models, creatures, sounds. What is wrong ends up in the log. */
final class EverythingSeen {
    private static final Minecraft MC = Minecraft.getInstance();
    /** A key without words, a token nobody has read, a hole that was not filled, a name the suits no longer have. */
    private static final Pattern RAW = Pattern.compile("[a-z]+\\.starkarmory\\.|\\{[a-z]+:|\\*\\*|%s|%[0-9]\\$s|starkarmory:|\\bMark [0-9]");
    /** The engine is one sound in several layers: only the first says what it is. */
    private static final java.util.Set<String> LAYERS = java.util.Set.of("flight_turbine", "flight_turbine_inside", "flight_wind", "flight_wind_inside", "thruster_loop_inside");
    private static final Map<String, Integer> WRONG = new TreeMap<>();

    private EverythingSeen() {
    }

    private static void wrong(String what) {
        WRONG.merge(what, 1, Integer::sum);
    }

    private static <T> List<Map.Entry<net.minecraft.resources.ResourceKey<T>, T>> ours(IForgeRegistry<T> registry) {
        return registry.getEntries().stream().filter(entry -> entry.getKey().location().getNamespace().equals(StarkSolution.MOD_ID)).toList();
    }

    static void language(String name) {
        MC.getLanguageManager().setSelected(name);
        MC.getLanguageManager().onResourceManagerReload(MC.getResourceManager());
    }

    private static void words(String where, String text) {
        if (RAW.matcher(text).find()) {
            wrong(where + ": raw text \"" + text + "\"");
        }
    }

    private static void named(String key) {
        if (!I18n.exists(key)) {
            wrong("no name for " + key);
        }
    }

    private static Object get(Object of, String field) throws ReflectiveOperationException {
        Field found = of.getClass().getDeclaredField(field);
        found.setAccessible(true);
        return found.get(of);
    }

    private static Object call(Object of, String method) throws ReflectiveOperationException {
        Method found = of.getClass().getDeclaredMethod(method);
        found.setAccessible(true);
        return found.invoke(of);
    }

    /** Every page of every entry of the manual, really drawn. */
    static void pages(String language) {
        language(language);
        GuideScreen.open();
        GuideScreen screen = (GuideScreen) MC.screen;
        int drawn = 0;
        try {
            Method show = GuideScreen.class.getDeclaredMethod("show", int.class, int.class, int.class);
            show.setAccessible(true);
            int width = (int) get(screen, "contentWidth");
            List<?> chapters = (List<?>) call(get(screen, "book"), "chapters");
            for (int c = 0; c < chapters.size(); c++) {
                List<?> entries = (List<?>) call(chapters.get(c), "entries");
                int first = call(chapters.get(c), "intro") == null ? 0 : -1;
                for (int e = first; e < entries.size(); e++) {
                    Object entry = e < 0 ? call(chapters.get(c), "intro") : entries.get(e);
                    String where = language + " " + call(chapters.get(c), "id") + "/" + call(entry, "id");
                    try {
                        words(where, ((Component) call(entry, "title")).getString());
                        show.invoke(screen, c, e, 0);
                        List<?> pages = (List<?>) get(screen, "pages");
                        for (int p = 0; p < pages.size(); p++) {
                            show.invoke(screen, c, e, p);
                            GuiGraphics graphics = new GuiGraphics(MC, MC.renderBuffers().bufferSource());
                            screen.render(graphics, screen.width / 2, screen.height / 2, 0.0F);
                            graphics.flush();
                            drawn++;
                            StringBuilder text = new StringBuilder();
                            for (Object element : (List<?>) pages.get(p)) {
                                if (element.getClass().getSimpleName().equals("TextLine")) {
                                    FormattedCharSequence line = (FormattedCharSequence) call(element, "text");
                                    line.accept((index, style, point) -> {
                                        text.appendCodePoint(point);
                                        return true;
                                    });
                                    text.append(' ');
                                    if (MC.font.width(line) > width) {
                                        wrong(where + ": a line is too wide");
                                    }
                                }
                            }

                            words(where + " page " + p, text.toString());
                            if (((List<?>) pages.get(p)).isEmpty()) {
                                wrong(where + " page " + p + ": empty");
                            }
                        }
                    } catch (Throwable error) {
                        Throwable cause = error.getCause() == null ? error : error.getCause();
                        wrong(where + ": " + cause + " at " + cause.getStackTrace()[0]);
                    }
                }
            }
        } catch (ReflectiveOperationException error) {
            wrong(language + " manual: " + error);
        }

        StarkSolution.LOGGER.info("EVERY page: {} drawn in {}", drawn, language);
        MC.setScreen(null);
    }

    /** Names and tooltips. */
    static void texts(String language) {
        language(language);
        int widest = 0;
        for (var entry : ours(ForgeRegistries.ITEMS)) {
            ItemStack stack = new ItemStack(entry.getValue());
            for (TooltipFlag flag : new TooltipFlag[]{TooltipFlag.NORMAL, TooltipFlag.ADVANCED}) {
                for (Component line : stack.getTooltipLines(MC.player, flag)) {
                    String text = line.getString();
                    if (!text.startsWith("starkarmory:")) {
                        words(language + " tooltip of " + entry.getKey().location().getPath(), text);
                    }

                    widest = Math.max(widest, MC.font.width(text));
                    if (MC.font.width(text) > 260) {
                        wrong(language + " tooltip of " + entry.getKey().location().getPath() + ": a line of " + MC.font.width(text));
                    }
                }
            }
        }

        ours(ForgeRegistries.BLOCKS).forEach(entry -> words(language + " block", entry.getValue().getName().getString()));
        ours(ForgeRegistries.ENTITY_TYPES).forEach(entry -> named(entry.getValue().getDescriptionId()));
        ours(ForgeRegistries.MOB_EFFECTS).forEach(entry -> named(entry.getValue().getDescriptionId()));
        for (var key : MC.options.keyMappings) {
            if (key.getName().contains("starkarmory")) {
                named(key.getName());
                named(key.getCategory());
            }
        }

        var options = new com.starksolution.client.screen.OptionsScreen(null);
        options.init(MC, MC.getWindow().getGuiScaledWidth(), MC.getWindow().getGuiScaledHeight());
        for (var child : options.children()) {
            if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget && widget.getMessage() != net.minecraft.network.chat.CommonComponents.GUI_DONE && widget.getTooltip() == null) {
                wrong(language + " option without a word: " + widget.getMessage().getString());
            }
        }

        StarkSolution.LOGGER.info("EVERY text: widest line of a tooltip {} in {}", widest, language);
    }

    /** Models, creatures and sounds. */
    static void looks() {
        BakedModel missing = MC.getModelManager().getMissingModel();
        GuiGraphics graphics = new GuiGraphics(MC, MC.renderBuffers().bufferSource());
        for (var entry : ours(ForgeRegistries.ITEMS)) {
            String id = entry.getKey().location().getPath();
            try {
                ItemStack stack = new ItemStack(entry.getValue());
                if (MC.getItemRenderer().getModel(stack, MC.level, MC.player, 0) == missing) {
                    wrong("no model for the item " + id);
                }

                graphics.renderItem(stack, 10, 10);
                graphics.flush();
            } catch (Throwable error) {
                wrong("item " + id + ": " + error);
            }
        }

        for (var entry : ours(ForgeRegistries.BLOCKS)) {
            for (BlockState state : entry.getValue().getStateDefinition().getPossibleStates()) {
                if (state.getRenderShape() == RenderShape.MODEL && MC.getModelManager().getModel(BlockModelShaper.stateToModelLocation(state)) == missing) {
                    wrong("no model for " + entry.getKey().location().getPath());
                }
            }
        }

        for (var entry : ours(ForgeRegistries.ENTITY_TYPES)) {
            String id = entry.getKey().location().getPath();
            try {
                Entity entity = entry.getValue().create(MC.level);
                entity.setPos(MC.player.position());
                MC.getEntityRenderDispatcher().render(entity, 0.0, 0.0, 0.0, 0.0F, 0.0F, new PoseStack(), MC.renderBuffers().bufferSource(), LightTexture.FULL_BRIGHT);
                MC.renderBuffers().bufferSource().endBatch();
            } catch (Throwable error) {
                wrong("entity " + id + ": " + error + " at " + error.getStackTrace()[0]);
            }
        }

        for (var entry : ours(ForgeRegistries.SOUND_EVENTS)) {
            var sounds = MC.getSoundManager().getSoundEvent(entry.getKey().location());
            if (sounds == null) {
                wrong("no sound for " + entry.getKey().location().getPath());
            } else if (sounds.getSubtitle() == null && !LAYERS.contains(entry.getKey().location().getPath())) {
                wrong("no subtitle for the sound " + entry.getKey().location().getPath());
            } else if (sounds.getSubtitle() != null && sounds.getSubtitle().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents words) {
                named(words.getKey());
            }
        }
    }

    static void report() {
        List<String> lines = new ArrayList<>();
        WRONG.forEach((what, times) -> lines.add(what + (times > 1 ? " (x" + times + ")" : "")));
        StarkSolution.LOGGER.info("EVERY thing seen, wrong: {}", lines.size());
        lines.forEach(line -> StarkSolution.LOGGER.info("SEEN WRONG {}", line));
    }
}

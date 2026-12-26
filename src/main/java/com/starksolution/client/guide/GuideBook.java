package com.starksolution.client.guide;

import net.minecraft.world.item.TooltipFlag;
import net.minecraft.client.resources.language.I18n;
import java.util.stream.Collectors;
import com.starksolution.item.ItemNotes;
import com.starksolution.item.GadgetItem;
import org.apache.commons.io.IOUtils;
import com.starksolution.client.armory.ClientArmory;
import com.starksolution.ability.AbilityTuning;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.starksolution.StarkSolution;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.ability.ModAbilities;
import com.starksolution.registry.ModItems;
import com.starksolution.research.Fabrication;
import com.starksolution.research.MaterialCost;
import com.starksolution.research.ResearchProject;
import com.starksolution.research.ResearchProjects;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitStats;
import com.starksolution.suit.SuitTrait;
import java.io.Reader;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

final class GuideBook {
    private final Component title;
    private final Component subtitle;
    private final List<GuideBook.Chapter> chapters = new ArrayList<>();
    private final Map<String, String> flavor = new HashMap<>();

    private GuideBook(JsonObject json) {
        this.title = Component.literal(GsonHelper.getAsString(json, "title", "Stark Manual"));
        this.subtitle = Component.literal(GsonHelper.getAsString(json, "subtitle", ""));
        JsonObject suits = GsonHelper.getAsJsonObject(json, "suits", new JsonObject());

        for (Map.Entry<String, JsonElement> e : suits.entrySet()) {
            this.flavor.put(e.getKey(), e.getValue().getAsString());
        }

        for (JsonElement element : GsonHelper.getAsJsonArray(json, "chapters", new JsonArray())) {
            this.chapters.add(this.chapter(element.getAsJsonObject()));
        }
    }

    static GuideBook load() {
        Minecraft minecraft = Minecraft.getInstance();
        JsonObject json = read(minecraft.getLanguageManager().getSelected());
        if (json == null) {
            json = read("en_us");
        }

        return new GuideBook(json != null ? json : new JsonObject());
    }

    @Nullable
    private static JsonObject read(String language) {
        ResourceLocation location = StarkSolution.id("guide/" + language + ".json");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isEmpty()) {
            return null;
        }

        try (Reader reader = resource.get().openAsReader()) {
            // The manual has a place for the name of the assistant, wherever it speaks of it.
            String name = new com.google.gson.JsonPrimitive(ClientArmory.assistant().replaceAll("[*{}]", "")).toString();
            return GsonHelper.parse(IOUtils.toString(reader).replace("{assistant}", name.substring(1, name.length() - 1)));
        } catch (Exception e) {
            StarkSolution.LOGGER.error("Could not read the manual {}", location, e);
            return null;
        }
    }

    Component title() {
        return this.title;
    }

    Component subtitle() {
        return this.subtitle;
    }

    List<GuideBook.Chapter> chapters() {
        return this.chapters;
    }

    private GuideBook.Chapter chapter(JsonObject json) {
        String id = GsonHelper.getAsString(json, "id");
        Component name = Component.literal(GsonHelper.getAsString(json, "title", id));
        ItemStack icon = stack(GsonHelper.getAsString(json, "icon", ""));
        String auto = GsonHelper.getAsString(json, "auto", "");
        if (!auto.isEmpty()) {
            JsonArray intro = GsonHelper.getAsJsonArray(json, "intro", new JsonArray());
            GuideBook.Entry introEntry = new GuideBook.Entry(
                "intro", Component.translatable("guide.starkarmory.intro"), icon, null, writer -> blocks(writer, intro)
            );
            return new GuideBook.Chapter(id, name, icon, introEntry, this.autoEntries(auto));
        }

        List<GuideBook.Entry> entries = new ArrayList<>();

        for (JsonElement element : GsonHelper.getAsJsonArray(json, "entries", new JsonArray())) {
            JsonObject entry = element.getAsJsonObject();
            JsonArray content = GsonHelper.getAsJsonArray(entry, "content", new JsonArray());
            String entryId = GsonHelper.getAsString(entry, "id");
            entries.add(
                new GuideBook.Entry(
                    entryId,
                    Component.literal(GsonHelper.getAsString(entry, "title", entryId)),
                    stack(GsonHelper.getAsString(entry, "icon", "")),
                    null,
                    writer -> blocks(writer, content)
                )
            );
        }

        return new GuideBook.Chapter(id, name, icon, null, entries);
    }

    private List<GuideBook.Entry> autoEntries(String kind) {
        List<GuideBook.Entry> entries = new ArrayList<>();
        switch (kind) {
            case "suits":
                for (SuitDefinition suit : ModSuits.all()) {
                    entries.add(
                        new GuideBook.Entry(
                            suit.id(),
                            Component.translatable(suit.translationKey()),
                            ModItems.icon(suit),
                            null,
                            writer -> this.suitPage(writer, suit)
                        )
                    );
                }
                break;
            case "abilities":
                List<Ability> abilities = new ArrayList<>(ModAbilities.REGISTRY.get().getValues());
                abilities.sort(Comparator.comparing(a -> a.displayName().getString()));

                for (Ability ability : abilities) {
                    entries.add(
                        new GuideBook.Entry(
                            ModAbilities.key(ability).getPath(), ability.displayName(), ItemStack.EMPTY, ability.icon(), writer -> abilityPage(writer, ability)
                        )
                    );
                }
                break;
            case "traits":
                List<SuitTrait> traits = new ArrayList<>(List.of(SuitTrait.values()));
                traits.sort(Comparator.comparing(t -> Component.translatable(traitKey(t)).getString()));

                for (SuitTrait trait : traits) {
                    entries.add(
                        new GuideBook.Entry(
                            trait.name().toLowerCase(Locale.ROOT),
                            Component.translatable(traitKey(trait)),
                            ItemStack.EMPTY,
                            null,
                            writer -> traitPage(writer, trait)
                        )
                    );
                }
                break;
            case "things":
                List<Item> things = new ArrayList<>(ItemNotes.things());
                things.sort(Comparator.comparing(item -> new ItemStack(item).getHoverName().getString()));

                for (Item item : things) {
                    ItemStack stack = new ItemStack(item);
                    entries.add(new GuideBook.Entry(ItemNotes.path(item), stack.getHoverName(), stack, null, writer -> thingPage(writer, stack)));
                }
                break;
            case "recipes":
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.level != null) {
                    List<Recipe<?>> recipes = new ArrayList<>();

                    for (Recipe<?> recipe : minecraft.level.getRecipeManager().getRecipes()) {
                        if (recipe.getId().getNamespace().equals("starkarmory")) {
                            recipes.add(recipe);
                        }
                    }

                    recipes.sort(Comparator.comparing(r -> result((Recipe<?>)r).getHoverName().getString()));

                    for (Recipe<?> recipe : recipes) {
                        ItemStack result = result(recipe);
                        entries.add(new GuideBook.Entry(recipe.getId().getPath(), result.getHoverName(), result, null, writer -> writer.recipe(recipe)));
                    }
                }
                break;
            default:
                StarkSolution.LOGGER.warn("Unknown manual chapter kind {}", kind);
        }

        return entries;
    }

    /** What it is for, then every way to get it. */
    private static void thingPage(GuideLayout.Writer writer, ItemStack stack) {
        writer.items(List.of(() -> stack));
        String key = ItemNotes.key(stack);
        if (I18n.exists(key)) {
            writer.paragraph(GuideText.colored(GuideText.tr(key), 14218495));
        }

        List<Component> notes = new ArrayList<>();
        stack.getItem().appendHoverText(stack, Minecraft.getInstance().level, notes, TooltipFlag.NORMAL);
        notes.forEach(note -> writer.paragraph(GuideText.colored(note, 9416895)));
        for (ResearchProject project : ResearchProjects.all()) {
            if (project.fabrications().stream().anyMatch(made -> made.create().is(stack.getItem()))) {
                Component name = project.suit() != null ? GuideText.suit(project.suit()) : GuideText.colored(project.name(), 16777215);
                writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.things.research", name), 14218495));
            }
        }

        if (stack.getItem() instanceof GadgetItem) {
            writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.things.gadget"), 14218495));
        }

        if (Minecraft.getInstance().level != null) {
            List<Recipe<?>> recipes = Minecraft.getInstance().level.getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.getId().getNamespace().equals("starkarmory") && result(recipe).is(stack.getItem()))
                .sorted(Comparator.comparing(recipe -> recipe.getId().getPath()))
                .collect(Collectors.toList());
            if (!recipes.isEmpty()) {
                writer.heading(GuideText.tr("guide.starkarmory.things.recipe"));
                recipes.forEach(writer::recipe);
            }
        }
    }

    private static ItemStack result(Recipe<?> recipe) {
        return recipe.getResultItem(Minecraft.getInstance().level.registryAccess());
    }

    private static ItemStack stack(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        Item item = location != null && !id.isEmpty() ? ForgeRegistries.ITEMS.getValue(location) : null;
        return item != null && item != Items.AIR ? new ItemStack(item) : ItemStack.EMPTY;
    }

    private static String traitKey(SuitTrait trait) {
        return "trait.starkarmory." + trait.name().toLowerCase(Locale.ROOT);
    }

    static void blocks(GuideLayout.Writer writer, JsonArray content) {
        for (JsonElement block : content) {
            block(writer, block);
        }
    }

    private static void block(GuideLayout.Writer writer, JsonElement block) {
        if (block.isJsonPrimitive()) {
            String text = block.getAsString();
            if (text.equals("---")) {
                writer.pageBreak();
            } else if (text.startsWith("# ")) {
                writer.heading(GuideText.parse(text.substring(2), 5232895));
            } else if (text.startsWith("- ")) {
                writer.bullet(GuideText.parse(text.substring(2), 14218495));
            } else {
                writer.paragraph(GuideText.parse(text, 14218495));
            }
        } else if (block.isJsonObject()) {
            JsonObject object = block.getAsJsonObject();
            if (object.has("recipe")) {
                recipe(writer, GsonHelper.getAsString(object, "recipe"));
            } else if (object.has("items")) {
                List<Supplier<ItemStack>> stacks = new ArrayList<>();

                for (JsonElement id : GsonHelper.getAsJsonArray(object, "items")) {
                    ItemStack stack = stack(id.getAsString());
                    if (!stack.isEmpty()) {
                        stacks.add(() -> stack);
                    }
                }

                writer.items(stacks);
                if (object.has("caption")) {
                    writer.paragraph(GuideText.parse(GsonHelper.getAsString(object, "caption"), 9416895));
                }
            } else if (object.has("drawings")) {
                List<List<String>> drawings = new ArrayList<>();
                for (JsonElement drawing : GsonHelper.getAsJsonArray(object, "drawings")) {
                    List<String> rows = new ArrayList<>();
                    drawing.getAsJsonArray().forEach(row -> rows.add(row.getAsString()));
                    drawings.add(rows);
                }

                Map<Character, ItemStack> key = new HashMap<>();
                GsonHelper.getAsJsonObject(object, "key").entrySet().forEach(letter -> key.put(letter.getKey().charAt(0), stack(letter.getValue().getAsString())));
                writer.drawings(drawings, key);
                if (object.has("caption")) {
                    writer.paragraph(GuideText.parse(GsonHelper.getAsString(object, "caption"), 9416895));
                }
            } else if (object.has("research")) {
                String id = GsonHelper.getAsString(object, "research");
                research(writer, ResearchProjects.get(StarkSolution.id(id)), id);
            }
        }
    }

    private static void recipe(GuideLayout.Writer writer, String id) {
        Minecraft minecraft = Minecraft.getInstance();
        ResourceLocation location = ResourceLocation.tryParse(id);
        Optional<? extends Recipe<?>> recipe = minecraft.level != null && location != null
            ? minecraft.level.getRecipeManager().byKey(location)
            : Optional.empty();
        if (recipe.isPresent()) {
            writer.recipe((Recipe<?>)recipe.get());
        } else {
            writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.recipe.missing", id), 9416895));
        }
    }

    static void research(GuideLayout.Writer writer, @Nullable ResearchProject project, String id) {
        if (project == null) {
            writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.research.missing", id), 9416895));
        } else {
            writer.paragraph(GuideText.colored(project.name(), 16777215).withStyle(s -> s.withBold(true)));
            List<Component> requires = new ArrayList<>();

            for (ResourceLocation required : project.requires()) {
                ResearchProject before = ResearchProjects.get(required);
                if (before != null) {
                    requires.add(before.suit() != null ? GuideText.suit(before.suit()) : GuideText.colored(before.name(), 16777215));
                }
            }

            writer.paragraph(
                GuideText.colored(
                    requires.isEmpty()
                        ? GuideText.tr("guide.starkarmory.requires_none")
                        : GuideText.tr("guide.starkarmory.requires", ComponentUtils.formatList(requires, Component.literal(", "))),
                    14218495
                )
            );
            writer.lines(GuideText.colored(GuideText.tr("guide.starkarmory.research.cost"), 9416895), 0, false, 28);
            List<Supplier<ItemStack>> cost = new ArrayList<>();

            for (MaterialCost material : project.cost()) {
                cost.add(() -> material.display(Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime()));
            }

            writer.items(cost);
            writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.research.time", Math.round(project.ticks() / 20.0F)), 14218495));
            if (project.crude()) {
                writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.research.crude"), 9416895));
            }

            if (project.blueprintOnly()) {
                writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.research.blueprint"), 9416895));
            }

            if (!project.fabrications().isEmpty()) {
                writer.lines(GuideText.colored(GuideText.tr("guide.starkarmory.research.builds"), 9416895), 0, false, 28);
                List<Supplier<ItemStack>> built = new ArrayList<>();

                for (Fabrication fabrication : project.fabrications()) {
                    ItemStack result = fabrication.create();
                    built.add(() -> result);
                }

                writer.items(built);
            }
        }
    }

    private void suitPage(GuideLayout.Writer writer, SuitDefinition suit) {
        String text = this.flavor.get(suit.id());
        if (text != null) {
            writer.paragraph(GuideText.parse(text, 14218495));
        }

        writer.paragraph(
            GuideText.colored(GuideText.tr("guide.starkarmory.tier", GuideText.tr("tier.starkarmory." + suit.tier().name().toLowerCase(Locale.ROOT))), 9416895)
        );
        String deploy = suit.deployType().name().toLowerCase(Locale.ROOT);
        writer.paragraph(
            GuideText.colored(GuideText.tr("guide.starkarmory.deploy", GuideText.colored(GuideText.tr("deploy.starkarmory." + deploy), 16777215)), 14218495)
        );
        writer.paragraph(GuideText.colored(GuideText.tr("deploy.starkarmory." + deploy + ".desc"), 9416895));
        if (suit.mech()) {
            writer.paragraph(GuideText.colored(GuideText.tr("deploy.starkarmory.mech.desc"), 9416895));
        }

        List<Component> requires = suit.requires().stream().<Component>map(id -> GuideText.suit(id)).toList();
        writer.paragraph(
            GuideText.colored(
                requires.isEmpty()
                    ? GuideText.tr("guide.starkarmory.requires_none")
                    : GuideText.tr("guide.starkarmory.requires", ComponentUtils.formatList(requires, Component.literal(", "))),
                14218495
            )
        );
        writer.heading(GuideText.tr("guide.starkarmory.powers"));
        Ability signature = suit.signature() == null ? null : ModAbilities.get(suit.signature());
        List<Ability> abilities = new ArrayList<>(ModAbilities.of(suit));
        if (signature != null && abilities.remove(signature)) {
            abilities.add(0, signature);
        }

        for (Ability ability : abilities) {
            MutableComponent line = Component.empty();
            if (ability == signature) {
                line.append(GuideText.colored(Component.literal("★ "), 16766287));
            }

            line.append(GuideText.link(ability.displayName(), "abilities/" + ModAbilities.key(ability).getPath()));
            line.append(GuideText.colored(Component.literal(" · "), 9416895)).append(keyLabel(ability));
            writer.bullet(line);
            if (ability == signature) {
                writer.detail(GuideText.colored(GuideText.tr("guide.starkarmory.signature"), 16766287));
            }

            writer.detail(GuideText.colored(GuideText.tr(ability.translationKey() + ".desc"), 9416895));
            Component numbers = numbers(suit, ability);
            if (numbers != null) {
                writer.detail(GuideText.colored(numbers, 14218495));
            }
        }

        writer.heading(GuideText.tr("guide.starkarmory.traits"));
        AbilityTuning.sheet(suit).forEach((key, value) -> {
            if (key.startsWith("passive.")) {
                writer.bullet(GuideText.colored(GuideText.tr("passive.starkarmory." + key.substring(8), decimal(value)), 14218495));
            }
        });
        if (suit.traits().isEmpty() && AbilityTuning.sheet(suit).keySet().stream().noneMatch(key -> key.startsWith("passive."))) {
            writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.no_traits"), 9416895));
        }

        for (SuitTrait trait : SuitTrait.values()) {
            if (suit.has(trait)) {
                writer.bullet(GuideText.trait(trait.name()));
                writer.detail(GuideText.colored(GuideText.tr(traitKey(trait) + ".desc"), 9416895));
            }
        }

        writer.heading(GuideText.tr("guide.starkarmory.stats"));
        SuitStats stats = suit.stats();
        int armor = stats.helmetArmor() + stats.chestArmor() + stats.legsArmor() + stats.bootsArmor();
        stat(writer, GuideText.tr("guide.starkarmory.stat.armor", armor, decimal(stats.toughness())));
        if (stats.canFly()) {
            Object ceiling = stats.maxAltitude() != Integer.MAX_VALUE && !suit.has(SuitTrait.STRATOSPHERE) && !suit.has(SuitTrait.FREEZE_IMMUNE)
                ? number(stats.maxAltitude())
                : GuideText.tr("guide.starkarmory.stat.no_ceiling");
            stat(writer, GuideText.tr("guide.starkarmory.stat.flight", decimal(stats.flightSpeed()), ceiling));
        } else {
            stat(writer, GuideText.tr("guide.starkarmory.stat.no_flight"));
        }

        stat(writer, GuideText.tr("guide.starkarmory.stat.energy", number(stats.energyCapacity())));
        stat(writer, GuideText.tr("guide.starkarmory.stat.integrity", number(stats.integrity())));
        if (stats.damageMultiplier() != 1.0F) {
            stat(writer, GuideText.tr("guide.starkarmory.stat.damage", decimal(stats.damageMultiplier())));
        }

        if (stats.knockbackResistance() > 0.0F) {
            stat(writer, GuideText.tr("guide.starkarmory.stat.knockback", Math.round(stats.knockbackResistance() * 100.0F)));
        }

        writer.heading(GuideText.tr("guide.starkarmory.research"));
        research(writer, ResearchProjects.forSuit(suit), suit.id());
    }

    /** Damage, energy and recharge of an ability on this very suit. */
    @Nullable
    private static Component numbers(SuitDefinition suit, Ability ability) {
        MutableComponent line = Component.empty();
        if (AbilityTuning.has(suit, ability, "damage")) {
            line.append(GuideText.tr("guide.starkarmory.ability.damage", decimal(AbilityTuning.value(suit, ability, "damage", 0.0F)))).append(" · ");
        }

        if (AbilityTuning.has(suit, ability, "nanites")) {
            line.append(GuideText.tr("guide.starkarmory.ability.nanites", decimal(AbilityTuning.value(suit, ability, "nanites", 0.0F)))).append(" · ");
        }

        float seconds = AbilityTuning.value(suit, ability, "recharge", AbilityTuning.value(suit, ability, "cooldown", ability.cooldown(1.0F) / 20.0F));
        return line.append(GuideText.tr("guide.starkarmory.ability.cost", number(ability.energyCost(suit, 1.0F)), decimal(seconds)));
    }

    private static void stat(GuideLayout.Writer writer, Component text) {
        writer.bullet(GuideText.colored(text, 14218495));
    }

    private static void abilityPage(GuideLayout.Writer writer, Ability ability) {
        writer.paragraph(GuideText.colored(GuideText.tr(ability.translationKey() + ".desc"), 14218495));
        writer.paragraph(keyLabel(ability));
        writer.paragraph(
            GuideText.colored(
                GuideText.tr("guide.starkarmory.ability.cost", number(ability.energyCost(1.0F)), decimal(ability.cooldown(1.0F) / 20.0F)), 9416895
            )
        );
        if (ability.input() == InputType.TOGGLE && ability.upkeep() > 0) {
            writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.ability.upkeep", number(ability.upkeep() * 20L)), 9416895));
        }

        writer.heading(GuideText.tr("guide.starkarmory.used_by"));
        ResourceLocation id = ModAbilities.key(ability);
        boolean any = false;

        for (SuitDefinition suit : ModSuits.all()) {
            if (ModAbilities.has(suit, ability)) {
                any = true;
                MutableComponent line = GuideText.suit(suit);
                if (id.equals(suit.signature())) {
                    line = Component.empty()
                        .append(line)
                        .append(GuideText.colored(Component.literal(" ★ ").append(GuideText.tr("guide.starkarmory.signature")), 16766287));
                }

                writer.bullet(line);
            }
        }

        if (!any) {
            writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.used_by_none"), 9416895));
        }
    }

    private static void traitPage(GuideLayout.Writer writer, SuitTrait trait) {
        writer.paragraph(GuideText.colored(GuideText.tr(traitKey(trait) + ".desc"), 14218495));
        writer.heading(GuideText.tr("guide.starkarmory.used_by"));
        boolean any = false;

        for (SuitDefinition suit : ModSuits.all()) {
            if (suit.has(trait)) {
                any = true;
                writer.bullet(GuideText.suit(suit));
            }
        }

        if (!any) {
            writer.paragraph(GuideText.colored(GuideText.tr("guide.starkarmory.used_by_none"), 9416895));
        }
    }

    static MutableComponent keyLabel(Ability ability) {
        String mapping = switch (ability.slot()) {
            case REPULSOR -> "key.starkarmory.repulsor";
            case UNIBEAM -> "key.starkarmory.unibeam";
            case MISSILES -> "key.starkarmory.missiles";
            case SECONDARY -> "key.starkarmory.ability_wheel";
        };
        String where = ability.slot() == AbilitySlot.SECONDARY ? "guide.starkarmory.wheel" : "guide.starkarmory.key";
        return GuideText.colored(GuideText.tr(where, GuideText.key(mapping)), 14218495)
            .append(GuideText.colored(Component.literal(" · "), 9416895))
            .append(GuideText.colored(GuideText.tr("guide.starkarmory.input." + ability.input().name().toLowerCase(Locale.ROOT)), 9416895));
    }

    private static Locale locale() {
        return Locale.forLanguageTag(Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-'));
    }

    private static String number(long value) {
        return NumberFormat.getIntegerInstance(locale()).format(value);
    }

    private static String decimal(float value) {
        NumberFormat format = NumberFormat.getNumberInstance(locale());
        format.setMaximumFractionDigits(2);
        return format.format(value);
    }

    record Chapter(String id, Component title, ItemStack icon, @Nullable GuideBook.Entry intro, List<GuideBook.Entry> entries) {
        @Nullable
        GuideBook.Entry entry(String entryId) {
            if (this.intro != null && this.intro.id().equals(entryId)) {
                return this.intro;
            }

            for (GuideBook.Entry entry : this.entries) {
                if (entry.id().equals(entryId)) {
                    return entry;
                }
            }

            return null;
        }
    }

    record Entry(String id, Component title, ItemStack icon, @Nullable ResourceLocation glyph, Consumer<GuideLayout.Writer> content) {
    }
}

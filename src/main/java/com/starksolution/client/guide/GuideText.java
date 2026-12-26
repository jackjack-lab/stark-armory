package com.starksolution.client.guide;

import com.starksolution.item.ItemNotes;
import com.starksolution.StarkSolution;
import com.starksolution.ability.Ability;
import com.starksolution.ability.ModAbilities;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.HoverEvent.Action;
import net.minecraft.network.chat.HoverEvent.ItemStackInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

final class GuideText {
    static final String LINK = "starkarmory:";
    static final int TEXT = 14218495;
    static final int MUTED = 9416895;
    static final int HEADING = 5232895;
    static final int STRONG = 16777215;
    static final int KEY = 16766287;
    static final int ITEM = 16757338;
    static final int LINK_COLOR = 8382207;
    static final int SIGNATURE = 16766287;

    private GuideText() {
    }

    static Style color(int rgb) {
        return Style.EMPTY.withColor(TextColor.fromRgb(rgb));
    }

    static MutableComponent colored(Component text, int rgb) {
        return text.copy().withStyle(color(rgb));
    }

    static MutableComponent tr(String key, Object... args) {
        return Component.translatable(key, args);
    }

    static MutableComponent parse(String text, int rgb) {
        MutableComponent out = Component.empty();
        Style plainStyle = color(rgb);
        Style boldStyle = color(16777215).withBold(true);
        boolean bold = false;
        StringBuilder plain = new StringBuilder();
        int i = 0;

        while (i < text.length()) {
            if (text.startsWith("**", i)) {
                flush(out, plain, bold ? boldStyle : plainStyle);
                bold = !bold;
                i += 2;
            } else {
                if (text.charAt(i) == '{') {
                    int end = text.indexOf(125, i);
                    MutableComponent token = end > i ? token(text.substring(i + 1, end)) : null;
                    if (token != null) {
                        flush(out, plain, bold ? boldStyle : plainStyle);
                        out.append(bold ? token.withStyle(s -> s.withBold(true)) : token);
                        i = end + 1;
                        continue;
                    }
                }

                plain.append(text.charAt(i));
                i++;
            }
        }

        flush(out, plain, bold ? boldStyle : plainStyle);
        return out;
    }

    private static void flush(MutableComponent out, StringBuilder plain, Style style) {
        if (!plain.isEmpty()) {
            out.append(Component.literal(plain.toString()).withStyle(style));
            plain.setLength(0);
        }
    }

    @Nullable
    private static MutableComponent token(String token) {
        int colon = token.indexOf(58);
        if (colon < 0) {
            return null;
        }

        String value = token.substring(colon + 1);

        return switch (token.substring(0, colon)) {
            case "key" -> key(value);
            case "item" -> item(value);
            case "suit" -> suit(value);
            case "ability" -> ability(value);
            case "trait" -> trait(value);
            case "entry" -> entry(value);
            default -> null;
        };
    }

    static MutableComponent key(String mapping) {
        Component bound = Component.literal(mapping);

        for (KeyMapping key : Minecraft.getInstance().options.keyMappings) {
            if (key.getName().equals(mapping)) {
                bound = key.getTranslatedKeyMessage();
                break;
            }
        }

        return Component.literal("[").append(bound.copy()).append("]").withStyle(color(16766287));
    }

    static MutableComponent item(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        Item item = location == null ? null : ForgeRegistries.ITEMS.getValue(location);
        if (item != null && item != Items.AIR) {
            ItemStack stack = new ItemStack(item);
            Style style = color(16757338).withHoverEvent(new HoverEvent(Action.SHOW_ITEM, new ItemStackInfo(stack)));
            if (ItemNotes.known(item)) {
                style = style.withUnderlined(true).withClickEvent(new ClickEvent(net.minecraft.network.chat.ClickEvent.Action.CHANGE_PAGE, "starkarmory:things/" + ItemNotes.path(item)));
            }

            return stack.getHoverName().copy().withStyle(style);
        } else {
            return Component.literal(id).withStyle(color(16757338));
        }
    }

    static MutableComponent link(Component label, String target) {
        return label.copy()
            .withStyle(
                color(8382207)
                    .withUnderlined(true)
                    .withClickEvent(new ClickEvent(net.minecraft.network.chat.ClickEvent.Action.CHANGE_PAGE, "starkarmory:" + target))
            );
    }

    static MutableComponent suit(String id) {
        SuitDefinition suit = ModSuits.byId(id);
        return suit == null ? Component.literal(id) : link(Component.translatable(suit.translationKey()), "suits/" + id);
    }

    static MutableComponent suit(SuitDefinition suit) {
        return link(Component.translatable(suit.translationKey()), "suits/" + suit.id());
    }

    static MutableComponent ability(String id) {
        Ability ability = ModAbilities.get(StarkSolution.id(id));
        return ability == null ? Component.literal(id) : link(ability.displayName(), "abilities/" + id);
    }

    static MutableComponent trait(String id) {
        String name = id.toLowerCase(Locale.ROOT);
        return link(Component.translatable("trait.starkarmory." + name), "traits/" + name);
    }

    private static MutableComponent entry(String value) {
        int bar = value.indexOf(124);
        String target = bar < 0 ? value : value.substring(0, bar);
        String label = bar < 0 ? value : value.substring(bar + 1);
        return link(Component.literal(label), target);
    }
}

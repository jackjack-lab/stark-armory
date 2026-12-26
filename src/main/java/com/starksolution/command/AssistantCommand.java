package com.starksolution.command;

import java.util.List;
import java.util.LinkedHashSet;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.starksolution.recall.SuitOffers;
import com.starksolution.assistant.Assistant;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** For everybody: the answer to a friend's offer and the assistant's name. */
public final class AssistantCommand {
    /** Always there, unlike a name that can change. */
    public static final String NAME = "assistant";

    private AssistantCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // The last one is the first name of the assistant, whatever the server calls it.
        String first = Assistant.defaultName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        for (String name : new LinkedHashSet<>(List.of(NAME, "assistente", first))) {
            if (!name.isEmpty() && dispatcher.getRoot().getChild(name) == null) {
                register(dispatcher, name);
            }
        }
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String command) {
        var root = Commands.literal(command);
        for (SuitOffers.Answer answer : SuitOffers.Answer.values()) {
            root.then(
                Commands.literal(answer.name().toLowerCase(Locale.ROOT))
                    .executes(ctx -> SuitOffers.answer(ctx.getSource().getPlayerOrException(), answer) ? 1 : 0)
                    .then(Commands.argument("rest", StringArgumentType.greedyString()).executes(ctx -> {
                        com.starksolution.assistant.AssistantChat.order(
                            ctx.getSource().getPlayerOrException(), answer.name().toLowerCase(Locale.ROOT) + " " + StringArgumentType.getString(ctx, "rest")
                        );
                        return 1;
                    }))
            );
        }

        root.then(Commands.literal("name").then(Commands.argument("name", StringArgumentType.greedyString()).executes(ctx -> {
            Assistant.rename(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "name"));
            return 1;
        })));
        root.then(Commands.argument("order", StringArgumentType.greedyString()).executes(ctx -> {
            com.starksolution.assistant.AssistantChat.order(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "order"));
            return 1;
        }));
        dispatcher.register(root);
    }
}

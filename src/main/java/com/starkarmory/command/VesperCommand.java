package com.starkarmory.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.starkarmory.recall.SuitOffers;
import com.starkarmory.vesper.Vesper;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** For everybody: the answer to a friend's offer and the assistant's name. */
public final class VesperCommand {
    private VesperCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // The old name still works.
        for (String name : new String[]{"jarvis", "vesper"}) {
            register(dispatcher, name);
        }
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String command) {
        var root = Commands.literal(command);
        for (SuitOffers.Answer answer : SuitOffers.Answer.values()) {
            root.then(
                Commands.literal(answer.name().toLowerCase(Locale.ROOT))
                    .executes(ctx -> SuitOffers.answer(ctx.getSource().getPlayerOrException(), answer) ? 1 : 0)
                    .then(Commands.argument("rest", StringArgumentType.greedyString()).executes(ctx -> {
                        com.starkarmory.vesper.VesperChat.order(
                            ctx.getSource().getPlayerOrException(), answer.name().toLowerCase(Locale.ROOT) + " " + StringArgumentType.getString(ctx, "rest")
                        );
                        return 1;
                    }))
            );
        }

        root.then(Commands.literal("name").then(Commands.argument("name", StringArgumentType.greedyString()).executes(ctx -> {
            Vesper.rename(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "name"));
            return 1;
        })));
        root.then(Commands.argument("order", StringArgumentType.greedyString()).executes(ctx -> {
            com.starkarmory.vesper.VesperChat.order(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "order"));
            return 1;
        }));
        dispatcher.register(root);
    }
}

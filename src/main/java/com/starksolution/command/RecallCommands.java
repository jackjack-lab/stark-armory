package com.starksolution.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.recall.RecallImplant;
import com.starksolution.suit.SuitDefinition;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class RecallCommands {
    private RecallCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> implant() {
        return Commands.literal("implant")
            .executes(ctx -> implant(ctx, List.of(ctx.getSource().getPlayerOrException()), true))
            .then(
                Commands.argument("targets", EntityArgument.players())
                    .executes(ctx -> implant(ctx, EntityArgument.getPlayers(ctx, "targets"), true))
                    .then(Commands.literal("remove").executes(ctx -> implant(ctx, EntityArgument.getPlayers(ctx, "targets"), false)))
            );
    }

    static LiteralArgumentBuilder<CommandSourceStack> armory() {
        return Commands.literal("armory").executes(RecallCommands::list);
    }

    private static int implant(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets, boolean install) {
        int changed = 0;

        for (ServerPlayer player : targets) {
            if (RecallImplant.set(player, install)) {
                changed++;
            }
        }

        int count = changed;
        ctx.getSource()
            .sendSuccess(() -> Component.translatable(install ? "commands.starkarmory.implant.installed" : "commands.starkarmory.implant.removed", count), true);
        return changed;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        List<ArmoryRecord> owned = com.starksolution.armory.ArmorySync.listed(ArmorySavedData.get(player.server), player.getUUID());
        if (owned.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("commands.starkarmory.armory.empty"));
            return 0;
        }

        for (ArmoryRecord record : owned) {
            SuitDefinition suit = record.suit();
            Component name = suit == null ? Component.literal(record.suitId()) : Component.translatable(suit.translationKey());
            Component state = Component.translatable("armory.starkarmory.state." + record.state().name().toLowerCase(Locale.ROOT));
            ctx.getSource()
                .sendSuccess(
                    () -> Component.translatable(
                        "commands.starkarmory.armory.entry",
                        name,
                        state,
                        record.dimension().location().toString(),
                        record.pos().getX(),
                        record.pos().getY(),
                        record.pos().getZ(),
                        record.energy() / 10
                    ),
                    false
                );
        }

        return owned.size();
    }
}

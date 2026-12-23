package com.starkarmory.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.starkarmory.acheron.base.AcheronBases;
import com.starkarmory.acheron.base.BaseBuilder;
import com.starkarmory.acheron.base.BaseKind;
import com.starkarmory.story.Story;
import com.starkarmory.story.StoryProgress;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** For operators: a base where there is none, and a chapter to start from. */
final class StoryCommands {
    /** Blocks from the factory floor to the feet of whoever asks for it. */
    private static final int DEPTH = 24;
    private static final int ALTITUDE = 40;

    private StoryCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> base() {
        LiteralArgumentBuilder<CommandSourceStack> base = Commands.literal("base");
        for (BaseKind kind : BaseKind.values()) {
            base.then(Commands.literal(kind.id()).executes(ctx -> {
                CommandSourceStack source = ctx.getSource();
                BlockPos at = BlockPos.containing(source.getPosition()).below();
                int floor = kind == BaseKind.FACTORY ? Math.max(at.getY() - DEPTH, source.getLevel().getMinBuildHeight() + 3) : at.getY() + (kind == BaseKind.PLATFORM ? ALTITUDE : 0);
                BlockPos center = new BlockPos(at.getX(), floor, at.getZ());
                AcheronBases.build(new BaseBuilder(source.getLevel(), center, null, source.getLevel().random, kind), kind, Math.max(8, at.getY() - floor));
                source.sendSuccess(() -> Component.translatable("commands.starkarmory.base", center.getX(), center.getY(), center.getZ()), true);
                return 1;
            }));
        }

        return base;
    }

    static LiteralArgumentBuilder<CommandSourceStack> story() {
        return Commands.literal("story").then(Commands.argument("chapter", IntegerArgumentType.integer(1, 7)).executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            StoryProgress story = Story.of(player);
            int chapter = IntegerArgumentType.getInteger(ctx, "chapter");
            if (story == null) {
                return 0;
            }

            story.restart(chapter - 1);
            Story.sync(player);
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.starkarmory.story", chapter), true);
            return chapter;
        }));
    }
}

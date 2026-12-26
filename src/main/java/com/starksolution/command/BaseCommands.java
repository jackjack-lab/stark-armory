package com.starksolution.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.starksolution.acheron.base.BaseBuilder;
import com.starksolution.acheron.base.BaseKind;
import com.starksolution.acheron.base.BaseLook;
import com.starksolution.acheron.base.BasePlan;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** For operators: a base where there is none. */
final class BaseCommands {
    /** Blocks from the factory floor to the feet of whoever asks for it. */
    private static final int DEPTH = 34;
    private static final int ALTITUDE = 40;

    private BaseCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> base() {
        LiteralArgumentBuilder<CommandSourceStack> base = Commands.literal("base");
        for (BaseKind kind : BaseKind.values()) {
            base.then(Commands.literal(kind.id()).executes(ctx -> {
                CommandSourceStack source = ctx.getSource();
                BlockPos at = BlockPos.containing(source.getPosition()).below();
                int floor = kind == BaseKind.FACTORY ? Math.max(at.getY() - DEPTH, source.getLevel().getMinBuildHeight() + 3) : at.getY() + (kind == BaseKind.PLATFORM ? ALTITUDE : 0);
                BlockPos center = new BlockPos(at.getX(), floor, at.getZ());
                BasePlan.fresh(center.asLong() ^ source.getLevel().getSeed(), BaseLook.of(source.getLevel().getBiome(center)))
                    .build(new BaseBuilder(source.getLevel(), center, null, source.getLevel().random, kind), kind, Math.max(8, at.getY() - floor));
                source.sendSuccess(() -> Component.translatable("commands.starkarmory.base", center.getX(), center.getY(), center.getZ()), true);
                return 1;
            }));
        }

        return base;
    }
}

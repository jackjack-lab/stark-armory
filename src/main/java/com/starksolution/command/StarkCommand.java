package com.starksolution.command;

import com.starksolution.suit.NanoReactors;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.PalladiumHandler;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModItems;
import com.starksolution.research.Research;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;

public final class StarkCommand {
    private static final DynamicCommandExceptionType UNKNOWN_SUIT = new DynamicCommandExceptionType(
        id -> Component.translatable("commands.starkarmory.unknown_suit", id)
    );
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private StarkCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("starkarmory")
                .requires(source -> source.hasPermission(2))
                .then(
                    Commands.literal("give")
                        .then(
                            Commands.argument("targets", EntityArgument.players())
                                .then(
                                    Commands.argument("suit", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ModSuits.all().stream().map(SuitDefinition::id), builder))
                                        .executes(StarkCommand::give)
                                )
                        )
                )
                .then(
                    Commands.literal("energy")
                        .then(
                            Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                .executes(ctx -> energy(ctx, List.of(ctx.getSource().getPlayerOrException())))
                                .then(
                                    Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> energy(ctx, EntityArgument.getPlayers(ctx, "targets")))
                                )
                        )
                )
                .then(Commands.literal("integrity").then(Commands.argument("percent", IntegerArgumentType.integer(1, 100)).executes(StarkCommand::integrity)))
                .then(Commands.literal("repair").executes(StarkCommand::repair))
                .then(
                    Commands.literal("research")
                        .then(
                            Commands.literal("unlockall")
                                .executes(ctx -> unlockAll(ctx, List.of(ctx.getSource().getPlayerOrException())))
                                .then(
                                    Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> unlockAll(ctx, EntityArgument.getPlayers(ctx, "targets")))
                                )
                        )
                )
                .then(
                    Commands.literal("palladium")
                        .then(Commands.literal("cure").executes(StarkCommand::palladiumCure))
                        .then(Commands.argument("ticks", IntegerArgumentType.integer(0)).executes(StarkCommand::palladiumSet))
                )
                .then(
                    // Only while developing: the sliders of the jets.
                    Commands.literal("plume")
                        .requires(source -> developing())
                        .executes(ctx -> plume(ctx, "turbo"))
                        .then(
                            Commands.argument("state", StringArgumentType.word())
                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(new String[]{"hover", "flight", "charge", "turbo", "mega", "brake", "off"}, builder))
                                .executes(ctx -> plume(ctx, StringArgumentType.getString(ctx, "state")))
                        )
                )
                .then(BaseCommands.base())
                .then(RecallCommands.implant())
                .then(RecallCommands.armory())
        );
    }

    /** In the development workspace, or started with -Dstarkarmory.dev=true. */
    private static boolean developing() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.production || Boolean.getBoolean("starkarmory.dev");
    }

    private static int plume(CommandContext<CommandSourceStack> ctx, String state) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        com.starksolution.network.ModNetwork.sendToPlayer(player, new com.starksolution.network.PlumeTunerPacket(state));
        return 1;
    }

    private static int give(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String id = StringArgumentType.getString(ctx, "suit");
        SuitDefinition suit = ModSuits.byId(id);
        if (suit == null) {
            throw UNKNOWN_SUIT.create(id);
        }

        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");

        for (ServerPlayer player : targets) {
            if (NanoReactors.applies(suit)) {
                SuitDamage.giveOrDrop(player, new ItemStack(ModItems.nanoReactor(suit)));
                continue;
            }
            for (Type type : Type.values()) {
                SuitDamage.giveOrDrop(player, new ItemStack(ModItems.piece(suit, type)));
            }
        }

        ctx.getSource()
            .sendSuccess(() -> Component.translatable("commands.starkarmory.give.success", Component.translatable(suit.translationKey()), targets.size()), true);
        return targets.size();
    }

    private static int energy(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) {
        int percent = IntegerArgumentType.getInteger(ctx, "percent");
        int changed = 0;

        for (ServerPlayer player : targets) {
            if (SuitEnergy.setRatio(player, percent / 100.0F)) {
                changed++;
            }
        }

        if (changed == 0) {
            ctx.getSource().sendFailure(Component.translatable("commands.starkarmory.no_suit"));
            return 0;
        } else {
            int count = changed;
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.starkarmory.energy.success", percent, count), true);
            return changed;
        }
    }

    private static int integrity(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        int percent = IntegerArgumentType.getInteger(ctx, "percent");
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int changed = 0;

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof SuitArmorItem) {
                SuitIntegrity.set(stack, Math.max(1, SuitIntegrity.max(stack) * percent / 100));
                changed++;
            }
        }

        if (changed == 0) {
            ctx.getSource().sendFailure(Component.translatable("commands.starkarmory.no_suit"));
            return 0;
        } else {
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.starkarmory.integrity.success", percent), true);
            return changed;
        }
    }

    private static int unlockAll(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> targets) {
        int unlocked = 0;

        for (ServerPlayer player : targets) {
            unlocked += Research.unlockAll(player);
        }

        int count = unlocked;
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.starkarmory.research.unlockall", count, targets.size()), true);
        return targets.size();
    }

    private static int repair(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int repaired = 0;

        for (ItemStack stack : player.getInventory().items) {
            repaired += repairStack(stack);
        }

        for (ItemStack stack : player.getInventory().armor) {
            repaired += repairStack(stack);
        }

        int count = repaired;
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.starkarmory.repair.success", count), true);
        return repaired;
    }

    private static int repairStack(ItemStack stack) {
        if (!(stack.getItem() instanceof SuitArmorItem)) {
            return 0;
        }

        SuitIntegrity.setDamaged(stack, false);
        SuitIntegrity.set(stack, SuitIntegrity.max(stack));
        return 1;
    }

    private static int palladiumSet(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
        StarkPlayerData.get(player).ifPresent(data -> {
            if (data.newElementReactor()) {
                data.reactor().install(1, Integer.MAX_VALUE);
            }

            data.setPalladiumExposure(ticks);
        });
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.starkarmory.palladium.set", ticks), true);
        return 1;
    }

    private static int palladiumCure(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        StarkPlayerData.get(player).ifPresent(data -> PalladiumHandler.cure(player, data));
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.starkarmory.palladium.cure"), true);
        return 1;
    }
}

package com.starksolution.item;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.registry.ModSounds;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** One step of capacity, generation or efficiency for the installed reactor; steps go in order. */
public final class ReactorUpgradeItem extends Item {
    private final ChestReactor.Upgrade kind;
    private final int tier;

    public ReactorUpgradeItem(ChestReactor.Upgrade kind, int tier, Properties properties) {
        super(properties.stacksTo(16));
        this.kind = kind;
        this.tier = tier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            StarkPlayerData.get(server).ifPresent(data -> this.apply(server, data.reactor(), stack));
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public boolean apply(ServerPlayer player, ChestReactor reactor, ItemStack stack) {
        int has = reactor.upgrade(this.kind);
        if (!reactor.installed()) {
            player.displayClientMessage(Component.translatable("message.starkarmory.no_chest_reactor"), true);
        } else if (has >= this.tier) {
            player.displayClientMessage(Component.translatable("message.starkarmory.upgrade_have"), true);
        } else if (has < this.tier - 1) {
            player.displayClientMessage(Component.translatable("message.starkarmory.upgrade_order", this.tier - 1), true);
        } else {
            reactor.setUpgrade(this.kind, this.tier);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }

            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.REPULSOR_CHARGE.get(), SoundSource.PLAYERS, 0.7F, 1.5F);
            player.displayClientMessage(Component.translatable("message.starkarmory.upgrade_done", stack.getHoverName(), reactor.capacity() / 1000, reactor.generation()), true);
            return true;
        }

        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starkarmory.reactor_" + this.kind.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        if (this.tier > 1) {
            tooltip.add(Component.translatable("message.starkarmory.upgrade_order", this.tier - 1).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

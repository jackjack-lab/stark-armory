package com.starksolution.item;

import com.starksolution.suit.NanoReactors;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.energy.PalladiumHandler;
import com.starksolution.registry.ModItems;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDamage;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A reactor to put in one's own chest. The one that was there comes back, with the energy that did not fit. */
public final class ChestReactorItem extends Item {
    private static final int INSTALL_TICKS = 40;
    private static final String ENERGY = "Energy";
    private final int level;

    public ChestReactorItem(int level, Properties properties) {
        super(properties.stacksTo(1));
        this.level = level;
    }

    public static ItemStack stack(int level) {
        return new ItemStack(level == ChestReactor.CLEAN_LEVEL ? ModItems.NEW_ELEMENT_REACTOR.get() : ModItems.CHEST_REACTORS.get(level).get());
    }

    public static ItemStack charged(int level, int energy) {
        ItemStack stack = stack(level);
        stack.getOrCreateTag().putInt(ENERGY, Math.min(energy, CommonConfig.CHEST_CAPACITY[level - 1].get()));
        return stack;
    }

    public int level() {
        return this.level;
    }

    /** A reactor fresh from the bench is charged. */
    public static int energy(ItemStack stack) {
        int full = stack.getItem() instanceof ChestReactorItem item ? CommonConfig.CHEST_CAPACITY[item.level - 1].get() : 0;
        return stack.hasTag() && stack.getTag().contains(ENERGY) ? Math.min(stack.getTag().getInt(ENERGY), full) : full;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return INSTALL_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            StarkPlayerData.get(player).ifPresent(data -> this.install(player, data, stack));
        }

        return stack;
    }

    public void install(ServerPlayer player, StarkPlayerData data, ItemStack stack) {
        ChestReactor reactor = data.reactor();
        if (reactor.nano() != null && player.isShiftKeyDown()) {
            NanoReactors.upgrade(player, stack);
            return;
        }

        if (reactor.nano() != null) {
            // A nanotech reactor keeps its energy and upgrades to itself.
            ItemStack nano = NanoReactors.remove(player);
            if (nano.isEmpty()) {
                return;
            }
            SuitDamage.giveOrDrop(player, nano);
        }
        if (reactor.level() == this.level) {
            player.displayClientMessage(Component.translatable("message.starkarmory.chest_reactor_same"), true);
            return;
        }

        int before = reactor.level();
        int total = energy(stack) + reactor.energy();
        reactor.install(this.level, total);
        if (before > 0) {
            SuitDamage.giveOrDrop(player, charged(before, total - reactor.energy()));
        }

        if (this.level >= ChestReactor.CLEAN_LEVEL) {
            PalladiumHandler.cleanse(player, data);
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SUIT_POWER_UP.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
        player.displayClientMessage(Component.translatable("message.starkarmory.chest_reactor_installed", this.level, reactor.capacity() / 1000, reactor.generation()), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starkarmory.chest_reactor", this.level).withStyle(ChatFormatting.AQUA));
        tooltip.add(
            Component.translatable(
                    "tooltip.starkarmory.chest_reactor.stats", energy(stack) / 1000, CommonConfig.CHEST_CAPACITY[this.level - 1].get() / 1000, CommonConfig.CHEST_GENERATION[this.level - 1].get()
                )
                .withStyle(ChatFormatting.YELLOW)
        );
        tooltip.add(Component.translatable("tooltip.starkarmory.chest_reactor.use").withStyle(ChatFormatting.GRAY));
        if (this.level >= ChestReactor.CLEAN_LEVEL) {
            tooltip.add(Component.translatable("tooltip.starkarmory.chest_reactor.clean").withStyle(ChatFormatting.GRAY));
        }

        if (this.level == ChestReactor.LEVELS) {
            tooltip.add(Component.translatable("tooltip.starkarmory.chest_reactor.self").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.starkarmory.chest_reactor.nano").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.starkarmory.chest_reactor.limit", Math.round(CommonConfig.SELF_CHARGE_LIMIT.get() * 100.0)).withStyle(ChatFormatting.GRAY));
        }
    }
}

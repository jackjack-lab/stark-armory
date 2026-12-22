package com.starkarmory.item;

import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.energy.PalladiumHandler;
import com.starkarmory.network.HudMessagePacket;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.registry.ModSounds;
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
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class NewElementReactorItem extends Item {
    private static final int INSTALL_TICKS = 40;

    public NewElementReactorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 40;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            StarkPlayerData.get(player).ifPresent(data -> {
                if (data.newElementReactor()) {
                    ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.reactor_already"), false));
                } else {
                    PalladiumHandler.cure(player, data);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.REPULSOR_CHARGE.get(), SoundSource.PLAYERS, 0.8F, 1.4F);
                    ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.reactor_installed"), false));
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
            });
        }

        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starkarmory.new_element_reactor").withStyle(ChatFormatting.GRAY));
    }
}

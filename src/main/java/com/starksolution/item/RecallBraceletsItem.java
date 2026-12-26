package com.starksolution.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class RecallBraceletsItem extends Item {
    public RecallBraceletsItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean carries(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof RecallBraceletsItem) {
                return true;
            }
        }

        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() instanceof RecallBraceletsItem) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starkarmory.recall_bracelets").withStyle(ChatFormatting.GRAY));
    }
}

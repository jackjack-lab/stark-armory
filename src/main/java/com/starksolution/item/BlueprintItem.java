package com.starksolution.item;

import com.starksolution.registry.ModItems;
import com.starksolution.research.Research;
import com.starksolution.research.ResearchProject;
import com.starksolution.research.ResearchProjects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class BlueprintItem extends Item {
    public static final String TAG_PROJECT = "Project";

    public BlueprintItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(ResearchProject project) {
        ItemStack stack = new ItemStack(ModItems.BLUEPRINT.get());
        stack.getOrCreateTag().putString("Project", project.id().toString());
        return stack;
    }

    @Nullable
    public static ResearchProject project(ItemStack stack) {
        if (stack.getTag() == null) {
            return null;
        }

        ResourceLocation id = ResourceLocation.tryParse(stack.getTag().getString("Project"));
        return id == null ? null : ResearchProjects.get(id);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ResearchProject project = project(stack);
        if (project == null) {
            return InteractionResultHolder.fail(stack);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            if (Research.isUnlocked(serverPlayer, project)) {
                serverPlayer.displayClientMessage(Component.translatable("message.starkarmory.blueprint_known", project.name()), true);
                return InteractionResultHolder.fail(stack);
            }

            Research.unlock(serverPlayer.server, serverPlayer.getUUID(), project);
            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        ResearchProject project = project(stack);
        return project == null ? super.getName(stack) : Component.translatable("item.starkarmory.blueprint.named", project.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starkarmory.blueprint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return project(stack) != null;
    }
}

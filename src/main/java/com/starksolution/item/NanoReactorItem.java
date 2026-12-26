package com.starksolution.item;

import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A nanotech suit: the reactor with everything inside. One without data is new. */
public final class NanoReactorItem extends Item {
    private static final int INSTALL_TICKS = 40;
    private static final String PIECES = "Pieces";
    private final SuitDefinition suit;

    public NanoReactorItem(SuitDefinition suit, Properties properties) {
        super(properties.stacksTo(1).fireResistant());
        this.suit = suit;
    }

    public SuitDefinition suit() {
        return this.suit;
    }

    /** The pieces inside, none for a new one. Use {@link NanoReactors#unpack}. */
    public static NonNullList<ItemStack> read(ItemStack reactor) {
        NonNullList<ItemStack> pieces = NonNullList.withSize(4, ItemStack.EMPTY);
        if (reactor.hasTag()) {
            ListTag list = reactor.getTag().getList(PIECES, 10);
            for (int i = 0; i < 4 && i < list.size(); i++) {
                pieces.set(i, ItemStack.of(list.getCompound(i)));
            }
        }
        return pieces;
    }

    public static void write(ItemStack reactor, List<ItemStack> pieces) {
        ListTag list = new ListTag();
        pieces.forEach(stack -> list.add(stack.save(new CompoundTag())));
        reactor.getOrCreateTag().put(PIECES, list);
        UUID id = SuitIds.any(pieces);
        if (id != null) {
            SuitIds.stamp(reactor, id);
        }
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
            NanoReactors.install(player, stack);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        NonNullList<ItemStack> pieces = NanoReactors.unpack(stack);
        ItemStack chest = pieces.get(SuitRack.index(EquipmentSlot.CHEST));
        tooltip.add(Component.translatable("tooltip.starkarmory.chest_reactor", NanoReactors.level(chest, this.suit)).withStyle(ChatFormatting.AQUA));
        int capacity = NanoReactors.carriedCapacity(chest, this.suit);
        int energy = stack.hasTag() ? NanoReactors.carriedEnergy(chest, this.suit) : capacity;
        tooltip.add(Component.translatable("tooltip.starkarmory.nano_reactor.energy", energy / 1000, capacity / 1000).withStyle(ChatFormatting.YELLOW));
        float whole = 0.0F;
        for (ItemStack piece : pieces) {
            whole += SuitIntegrity.ratio(piece) / pieces.size();
        }
        tooltip.add(Component.translatable("tooltip.starkarmory.integrity", Math.round(whole * 100.0F)).withStyle(whole < 0.3F ? ChatFormatting.RED : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.starkarmory.nano_reactor.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.starkarmory.nano_reactor.form", Component.keybind("key.starkarmory.recall")).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false;
    }
}

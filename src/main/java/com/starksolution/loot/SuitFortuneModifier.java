package com.starksolution.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starksolution.suit.SuitTrait;
import com.starksolution.suit.SuitTraits;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/** The golden suit digs as if the tool had Fortune I; better tools and Silk Touch keep their own. */
public final class SuitFortuneModifier extends LootModifier {
    public static final Codec<SuitFortuneModifier> CODEC = RecordCodecBuilder.create(i -> codecStart(i).apply(i, SuitFortuneModifier::new));

    public SuitFortuneModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        if (state == null
            || tool == null
            || loot.isEmpty()
            || !(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof LivingEntity digger)
            || !SuitTraits.has(digger, SuitTrait.LUCK)
            || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool) > 0
            || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) {
            return loot;
        }

        ItemStack lucky = tool.isEmpty() ? new ItemStack(Items.STICK) : tool.copy();
        lucky.enchant(Enchantments.BLOCK_FORTUNE, 1);
        LootParams params = new LootParams.Builder(context.getLevel())
            .withParameter(LootContextParams.ORIGIN, context.getParam(LootContextParams.ORIGIN))
            .withParameter(LootContextParams.BLOCK_STATE, state)
            .withParameter(LootContextParams.TOOL, lucky)
            .withOptionalParameter(LootContextParams.THIS_ENTITY, digger)
            .withOptionalParameter(LootContextParams.BLOCK_ENTITY, context.getParamOrNull(LootContextParams.BLOCK_ENTITY))
            .create(LootContextParamSets.BLOCK);
        ObjectArrayList<ItemStack> again = new ObjectArrayList<>();
        context.getLevel().getServer().getLootData().getLootTable(context.getQueriedLootTableId()).getRandomItemsRaw(params, again::add);
        return again;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}

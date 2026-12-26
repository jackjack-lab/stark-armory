package com.starksolution.block;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.ChatFormatting;
import java.util.List;
import com.starksolution.registry.ModBlocks;
import com.starksolution.block.entity.ArcReactorBlockEntity;
import com.starksolution.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class ArcReactorBlock extends MachineBlock {
    public static final EnumProperty<ReactorTier> TIER = EnumProperty.create("tier", ReactorTier.class);

    /** Part of a bigger shape: the block shows a bare panel and the leading one draws frame and core. */
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    public ArcReactorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(TIER, ReactorTier.PALLADIUM).setValue(FORMED, false));
    }

    public static int light(BlockState state) {
        return state.getValue(TIER).light();
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TIER, FORMED);
    }

    /** The block as an item, with its level and the energy it holds. */
    public static ItemStack stack(ReactorTier tier, int energy) {
        ItemStack stack = new ItemStack(ModBlocks.ARC_REACTOR.get());
        if (tier != ReactorTier.PALLADIUM) {
            stack.getOrCreateTagElement(BlockItem.BLOCK_STATE_TAG).putString(TIER.getName(), tier.getSerializedName());
        }

        if (energy > 0) {
            stack.getOrCreateTagElement(BlockItem.BLOCK_ENTITY_TAG).putInt("Energy", energy);
        }

        return stack;
    }

    public static ReactorTier tier(ItemStack stack) {
        CompoundTag state = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
        return state == null ? ReactorTier.PALLADIUM : TIER.getValue(state.getString(TIER.getName())).orElse(ReactorTier.PALLADIUM);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        int energy = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ArcReactorBlockEntity reactor ? reactor.stored() : 0;
        return super.getDrops(state, params).stream().map(drop -> drop.is(this.asItem()) ? stack(state.getValue(TIER), energy) : drop).toList();
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return stack(state.getValue(TIER), 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        ReactorTier tier = tier(stack);
        CompoundTag data = stack.getTagElement(BlockItem.BLOCK_ENTITY_TAG);
        tooltip.add(Component.translatable("tooltip.starkarmory.chest_reactor", tier.level()).withStyle(ChatFormatting.AQUA));
        tooltip.add(
            Component.translatable("tooltip.starkarmory.chest_reactor.stats", (data == null ? 0 : data.getInt("Energy")) / 1000, tier.capacity() / 1000, tier.output())
                .withStyle(ChatFormatting.YELLOW)
        );
        tooltip.add(Component.translatable("tooltip.starkarmory.arc_reactor").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcReactorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.ARC_REACTOR.get(), ArcReactorBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ArcReactorBlockEntity reactor) {
            reactor.placedBy(placer);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack other = player.getItemInHand(InteractionHand.OFF_HAND);
        boolean building = hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() && other.getItem() instanceof BlockItem;
        if (building || !ArcReactorBlockEntity.accepts(state, player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        } else if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        } else {
            return level.getBlockEntity(pos) instanceof ArcReactorBlockEntity reactor ? reactor.use(player, hand) : InteractionResult.PASS;
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0 && !level.getBlockState(pos.above()).is(this)) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, pos.getY() + 1.05, z, 0.0, 0.02, 0.0);
        }
    }
}

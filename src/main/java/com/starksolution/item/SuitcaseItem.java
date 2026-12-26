package com.starksolution.item;

import com.starksolution.suit.NanoReactors;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.SuitcaseEntity;
import com.starksolution.recall.AssemblyDelivery;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModItems;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SuitcaseItem extends Item {
    private static final String SUIT = "Suit";
    private static final String PIECES = "Pieces";

    public SuitcaseItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack holding(SuitDefinition suit, List<ItemStack> pieces) {
        ItemStack stack = new ItemStack(ModItems.SUITCASE.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("Suit", suit.id());
        ListTag list = new ListTag();

        for (ItemStack piece : pieces) {
            list.add(piece.save(new CompoundTag()));
        }

        tag.put("Pieces", list);
        return stack;
    }

    public static ItemStack fresh(SuitDefinition suit) {
        NonNullList<ItemStack> pieces = NonNullList.withSize(4, ItemStack.EMPTY);

        for (Type type : Type.values()) {
            pieces.set(SuitRack.index(type.getSlot()), new ItemStack(ModItems.piece(suit, type)));
        }

        return holding(suit, pieces);
    }

    @Nullable
    public static SuitDefinition suit(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? null : ModSuits.byId(tag.getString("Suit"));
    }

    public static NonNullList<ItemStack> pieces(ItemStack stack) {
        NonNullList<ItemStack> pieces = NonNullList.withSize(4, ItemStack.EMPTY);
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return pieces;
        }

        ListTag list = tag.getList("Pieces", 10);

        for (int i = 0; i < 4 && i < list.size(); i++) {
            pieces.set(i, ItemStack.of(list.getCompound(i)));
        }

        return pieces;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        Vec3 where = face == Direction.UP ? context.getClickLocation() : Vec3.atBottomCenterOf(pos.relative(face));
        return open(context.getLevel(), player, context.getHand(), where);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        Vec3 ahead = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(1.2));
        InteractionResult result = open(level, player, hand, ahead);
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    private static InteractionResult open(Level level, Player player, InteractionHand hand, Vec3 where) {
        ItemStack stack = player.getItemInHand(hand);
        SuitDefinition suit = suit(stack);
        if (suit == null) {
            return InteractionResult.FAIL;
        } else if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        } else {
            NonNullList<ItemStack> pieces = pieces(stack);
            UUID recordId = SuitIds.common(pieces);
            if (NanoReactors.worn(player)) {
                NanoReactors.say(player, "nano_compress_first");
                return InteractionResult.FAIL;
            }
            if (DeliveryManager.isBusy(recordId)) {
                return InteractionResult.FAIL;
            }

            ArmorySavedData data = ArmorySavedData.get(server.getServer());
            ArmoryRecord record = data.get(recordId);
            if (record != null) {
                record.setInFlight(server.dimension(), BlockPos.containing(where));
                data.changed(record);
            }

            server.addFreshEntity(SuitcaseEntity.create(server, where, player.getYRot() + 180.0F));
            Map<SuitPiece, Vec3> spawns = new EnumMap<>(SuitPiece.class);

            for (SuitPiece piece : SuitPiece.BODY) {
                spawns.put(piece, where.add((server.random.nextDouble() - 0.5) * 0.4, 0.35, (server.random.nextDouble() - 0.5) * 0.4));
            }

            DeliveryManager.start(new AssemblyDelivery(server, recordId, player, player.getUUID(), suit, pieces, AssemblyDelivery.Style.FLY, spawns, false));
            stack.shrink(1);
            server.playSound(null, where.x, where.y, where.z, ModSounds.FACEPLATE_OPEN.get(), SoundSource.PLAYERS, 1.0F, 1.5F);
            server.playSound(null, where.x, where.y, where.z, ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
            return InteractionResult.CONSUME;
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        SuitDefinition suit = suit(stack);
        tooltip.add(
            suit == null
                ? Component.translatable("tooltip.starkarmory.suitcase.empty").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.starkarmory.suitcase.holds", Component.translatable(suit.translationKey())).withStyle(ChatFormatting.GRAY)
        );
        tooltip.add(Component.translatable("tooltip.starkarmory.suitcase.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}

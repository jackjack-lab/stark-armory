package com.starkarmory.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.ArmoryState;
import com.starkarmory.armory.SuitIds;
import com.starkarmory.client.render.NanoHousingClientExtensions;
import com.starkarmory.registry.ModItems;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class NanoHousingItem extends ArmorItem implements GeoItem {
    public static final String TAG_SUIT = "Suit";
    private static final int CHECK_INTERVAL = 20;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public NanoHousingItem(Properties properties) {
        super(NanoHousingItem.HousingMaterial.INSTANCE, Type.CHESTPLATE, properties.stacksTo(1).fireResistant());
    }

    public static ItemStack create(UUID recordId, SuitDefinition suit) {
        ItemStack stack = new ItemStack(ModItems.NANO_HOUSING.get());
        SuitIds.stamp(stack, recordId);
        stack.getOrCreateTag().putString("Suit", suit.id());
        return stack;
    }

    @Nullable
    public static SuitDefinition suit(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("Suit") ? ModSuits.byId(tag.getString("Suit")) : null;
    }

    public static boolean holds(ItemStack stack, @Nullable UUID recordId) {
        return recordId != null && stack.getItem() instanceof NanoHousingItem && recordId.equals(SuitIds.get(stack));
    }

    private static boolean stale(MinecraftServer server, ItemStack stack) {
        UUID id = SuitIds.get(stack);
        ArmoryRecord record = id == null ? null : ArmorySavedData.get(server).get(id);
        return record == null || record.state() != ArmoryState.STOWED && record.state() != ArmoryState.IN_FLIGHT;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        MinecraftServer server = level.getServer();
        if (!level.isClientSide && server != null && entity.tickCount % 20 == 0) {
            if (stale(server, stack)) {
                stack.setCount(0);
            }
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        MinecraftServer server = entity.level().getServer();
        if (!entity.level().isClientSide && server != null && entity.tickCount % 20 == 0 && stale(server, stack)) {
            entity.discard();
            return true;
        } else {
            return false;
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        SuitDefinition suit = suit(stack);
        return suit == null
            ? Component.translatable("item.starkarmory.nano_housing.empty")
            : Component.translatable("item.starkarmory.nano_housing", Component.translatable(suit.translationKey()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starkarmory.nano_housing", Component.keybind("key.starkarmory.recall")).withStyle(ChatFormatting.AQUA));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(NanoHousingClientExtensions.create());
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    private enum HousingMaterial implements ArmorMaterial {
        INSTANCE;

        @Override
        public int getDurabilityForType(Type type) {
            return 0;
        }

        @Override
        public int getDefenseForType(Type type) {
            return 0;
        }

        @Override
        public int getEnchantmentValue() {
            return 0;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_IRON;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return "starkarmory:nano_housing";
        }

        @Override
        public float getToughness() {
            return 0.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    }
}

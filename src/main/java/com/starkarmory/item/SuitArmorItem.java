package com.starkarmory.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import com.starkarmory.ability.Ability;
import com.starkarmory.ability.ModAbilities;
import com.starkarmory.armory.SuitRegistration;
import com.starkarmory.client.render.SuitArmorClientExtensions;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.energy.SuitEnergyStorage;
import com.starkarmory.recall.SuitAssembly;
import com.starkarmory.suit.ModelFamily;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.suit.SuitIntegrity;
import com.starkarmory.suit.SuitStats;
import com.starkarmory.suit.SuitTrait;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SuitArmorItem extends ArmorItem implements GeoItem {
    public static final String TAG_FACEPLATE_OPEN = "FaceplateOpen";
    private static final EnumMap<Type, UUID> MODIFIER_IDS = new EnumMap<>(Type.class);
    private static final RawAnimation FACEPLATE_OPEN = RawAnimation.begin().thenPlayAndHold("faceplate_open");
    private static final RawAnimation FACEPLATE_CLOSE = RawAnimation.begin().thenPlayAndHold("faceplate_close");
    private static final RawAnimation FACEPLATE_HELD_OPEN = RawAnimation.begin().thenPlayAndHold("faceplate_held_open");
    private static final RawAnimation NANO_HELMET_OPEN = RawAnimation.begin().thenPlayAndHold("nano_helmet_open");
    private static final RawAnimation NANO_HELMET_CLOSE = RawAnimation.begin().thenPlayAndHold("nano_helmet_close");
    private static final RawAnimation NANO_HELMET_HELD_OPEN = RawAnimation.begin().thenPlayAndHold("nano_helmet_held_open");
    private final SuitDefinition definition;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SuitArmorItem(SuitDefinition definition, Type type, Properties properties) {
        super(new SuitArmorMaterial(definition), type, properties.stacksTo(1).fireResistant());
        this.definition = definition;
    }

    public SuitDefinition definition() {
        return this.definition;
    }

    @Nullable
    public static SuitDefinition suitIn(LivingEntity entity, EquipmentSlot slot) {
        return entity.getItemBySlot(slot).getItem() instanceof SuitArmorItem item ? item.definition : null;
    }

    @Nullable
    public static SuitDefinition fullSet(LivingEntity entity) {
        SuitDefinition head = suitIn(entity, EquipmentSlot.HEAD);
        if (head != null && SuitAssembly.isComplete(entity.getItemBySlot(EquipmentSlot.HEAD))) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                if (suitIn(entity, slot) != head || !SuitAssembly.isComplete(entity.getItemBySlot(slot))) {
                    return null;
                }
            }

            return head;
        } else {
            return null;
        }
    }

    public static boolean isFaceplateOpen(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("FaceplateOpen");
    }

    public static void setFaceplateOpen(ItemStack stack, boolean open) {
        stack.getOrCreateTag().putBoolean("FaceplateOpen", open);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != this.getEquipmentSlot()) {
            return ImmutableMultimap.of();
        }

        SuitStats stats = this.definition.stats();
        UUID id = MODIFIER_IDS.get(this.type);
        float built = SuitAssembly.fraction(stack, slot);
        Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ARMOR, new AttributeModifier(id, "Suit armor", stats.armorFor(this.type) * built, Operation.ADDITION));
        builder.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, "Suit toughness", stats.toughness() * built, Operation.ADDITION));
        if (stats.knockbackResistance() > 0.0F) {
            builder.put(
                Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, "Suit knockback resistance", stats.knockbackResistance(), Operation.ADDITION)
            );
        }

        return builder.build();
    }

    @Override
    public int getDefense() {
        return this.definition.stats().armorFor(this.type);
    }

    @Override
    public float getToughness() {
        return this.definition.stats().toughness();
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.starkarmory.suit_piece." + this.type.getName(), Component.translatable(this.definition.translationKey()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(
            Component.translatable(
                    "tooltip.starkarmory.tier", Component.translatable("tier.starkarmory." + this.definition.tier().name().toLowerCase(Locale.ROOT))
                )
                .withStyle(ChatFormatting.GOLD)
        );
        tooltip.add(
            Component.translatable(
                    "tooltip.starkarmory.deploy", Component.translatable("deploy.starkarmory." + this.definition.deployType().name().toLowerCase(Locale.ROOT))
                )
                .withStyle(ChatFormatting.GRAY)
        );
        Ability signature = this.definition.signature() == null ? null : ModAbilities.get(this.definition.signature());
        if (signature != null) {
            tooltip.add(Component.translatable("tooltip.starkarmory.signature", signature.displayName()).withStyle(ChatFormatting.YELLOW));
        }

        if (this.definition.modular()) {
            tooltip.add(Component.translatable("tooltip.starkarmory.modular").withStyle(ChatFormatting.AQUA));
        }

        if (this.definition.nanotech()) {
            tooltip.add(Component.translatable("tooltip.starkarmory.nanotech").withStyle(ChatFormatting.AQUA));
        }

        if (this.type == Type.CHESTPLATE) {
            tooltip.add(
                Component.translatable("tooltip.starkarmory.energy", SuitEnergy.get(stack), SuitEnergy.capacity(stack)).withStyle(ChatFormatting.YELLOW)
            );
            if (this.definition.palladiumReactor()) {
                tooltip.add(Component.translatable("tooltip.starkarmory.palladium").withStyle(ChatFormatting.DARK_GREEN));
            }
        }

        if (SuitIntegrity.isDamaged(stack)) {
            tooltip.add(Component.translatable("tooltip.starkarmory.damaged").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.translatable("tooltip.starkarmory.integrity", Math.round(SuitIntegrity.ratio(stack) * 100.0F)).withStyle(ChatFormatting.GRAY));
        }

        tooltip.add(Component.translatable("tooltip.starkarmory.full_set").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            SuitRegistration.fromInventory(serverPlayer, held);
        }

        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) {
        return this.definition.has(SuitTrait.PIGLIN_NEUTRAL);
    }

    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return this.getType() == Type.BOOTS && this.definition.has(SuitTrait.FREEZE_IMMUNE);
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        return !SuitIntegrity.isDamaged(stack) && super.canEquip(stack, armorType, entity);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return SuitIntegrity.ratio(stack) < 1.0F;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * SuitIntegrity.ratio(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(SuitIntegrity.ratio(stack) / 3.0F, 1.0F, 1.0F);
    }

    @Nullable
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return this.type == Type.CHESTPLATE ? new SuitEnergyStorage(stack) : null;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SuitArmorClientExtensions.create());
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        if (this.type == Type.HELMET) {
            boolean nano = this.definition.family() == ModelFamily.NANO;
            RawAnimation open = nano ? NANO_HELMET_OPEN : FACEPLATE_OPEN;
            RawAnimation close = nano ? NANO_HELMET_CLOSE : FACEPLATE_CLOSE;
            RawAnimation heldOpen = nano ? NANO_HELMET_HELD_OPEN : FACEPLATE_HELD_OPEN;
            controllers.add(new AnimationController<>(this, "faceplate", 0, state -> {
                ItemStack stack = state.getData(DataTickets.ITEMSTACK);
                if (stack == null) {
                    return PlayState.STOP;
                } else {
                    RawAnimation current = state.getController().getCurrentRawAnimation();
                    if (!isFaceplateOpen(stack)) {
                        return current == null ? PlayState.STOP : state.setAndContinue(close);
                    } else {
                        return state.setAndContinue(current != null && !heldOpen.equals(current) ? open : heldOpen);
                    }
                }
            }));
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    static {
        MODIFIER_IDS.put(Type.BOOTS, UUID.fromString("a3d1f3c2-6c2e-4b8e-9a51-0d1b5e7c1a01"));
        MODIFIER_IDS.put(Type.LEGGINGS, UUID.fromString("a3d1f3c2-6c2e-4b8e-9a51-0d1b5e7c1a02"));
        MODIFIER_IDS.put(Type.CHESTPLATE, UUID.fromString("a3d1f3c2-6c2e-4b8e-9a51-0d1b5e7c1a03"));
        MODIFIER_IDS.put(Type.HELMET, UUID.fromString("a3d1f3c2-6c2e-4b8e-9a51-0d1b5e7c1a04"));
    }
}

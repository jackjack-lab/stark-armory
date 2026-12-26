package com.starksolution.item;

import net.minecraft.world.entity.item.ItemEntity;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.DeployType;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.BlockSource;
import com.starksolution.suit.PlatformSuits;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import com.starksolution.ability.Ability;
import com.starksolution.ability.ModAbilities;
import com.starksolution.armory.SuitRegistration;
import com.starksolution.client.render.SuitArmorClientExtensions;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.energy.SuitEnergyStorage;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.suit.ModelFamily;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import com.starksolution.suit.SuitStats;
import com.starksolution.suit.SuitTrait;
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
    private static final DispenseItemBehavior DISPENSED = new DefaultDispenseItemBehavior() {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            boolean allowed = !PlatformSuits.needs(((SuitArmorItem)stack.getItem()).definition) && !NanoReactors.isPiece(stack);
            return allowed && ArmorItem.dispenseArmor(source, stack) ? stack : super.execute(source, stack);
        }
    };
    private final SuitDefinition definition;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SuitArmorItem(SuitDefinition definition, Type type, Properties properties) {
        super(new SuitArmorMaterial(definition), type, properties.stacksTo(1).fireResistant());
        this.definition = definition;
        DispenserBlock.registerBehavior(this, DISPENSED);
    }

    public SuitDefinition definition() {
        return this.definition;
    }

    @Nullable
    public static SuitDefinition suitIn(LivingEntity entity, EquipmentSlot slot) {
        return entity.getItemBySlot(slot).getItem() instanceof SuitArmorItem item ? item.definition : null;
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

    /** The vanilla armour layer asks for a texture too: without this it looks for a file that does not exist. */
    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "starkarmory:textures/armor/" + this.definition.id() + ".png";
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

        if (PlatformSuits.needs(this.definition)) {
            tooltip.add(Component.translatable("tooltip.starkarmory.platform").withStyle(ChatFormatting.AQUA));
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

        if (SuitIntegrity.max(stack) > 0 && SuitIntegrity.stored(stack) < SuitIntegrity.max(stack)) {
            net.minecraft.network.chat.MutableComponent list = Component.empty();
            for (ItemStack material : com.starksolution.block.entity.RepairStationBlockEntity.materials()) {
                list.append(list.getSiblings().isEmpty() ? "" : " / ").append(com.starksolution.block.entity.RepairStationBlockEntity.needed(stack, material) + " ").append(material.getHoverName());
            }

            tooltip.add(Component.translatable("tooltip.starkarmory.repair_with", list).withStyle(ChatFormatting.GRAY));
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
        if (NanoReactors.applies(this.definition)) {
            return InteractionResultHolder.pass(held);
        }
        if (!player.isShiftKeyDown()) {
            if (PlatformSuits.needs(this.definition)) {
                if (!level.isClientSide) {
                    PlatformSuits.refuse(player, false);
                }

                return InteractionResultHolder.fail(held);
            }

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
        return !SuitIntegrity.isDamaged(stack)
            && !NanoReactors.applies(this.definition)
            && !(entity instanceof Player && PlatformSuits.needs(this.definition))
            && super.canEquip(stack, armorType, entity);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!entity.level().isClientSide && NanoReactors.isPiece(stack) && NanoReactors.isMade(stack)) {
            entity.discard();
            return true;
        }
        return super.onEntityItemUpdate(stack, entity);
    }

    /** Screwed on, or grown on: to the game it is like armor nobody can take off with their hands. */
    @Override
    public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
        return enchantment == Enchantments.BINDING_CURSE && (PlatformSuits.needs(this.definition) || NanoReactors.applies(this.definition)) ? 1 : super.getEnchantmentLevel(stack, enchantment);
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
        // Helmets made of nanites have nothing that moves: NanoFormation draws them back cell by cell.
        boolean lifts = this.definition.deployType() != DeployType.NANO
            && this.definition.deployType() != DeployType.EXTREMIS
            && !this.definition.has(SuitTrait.RETRACTABLE_HELMET);
        if (this.type == Type.HELMET && lifts) {
            controllers.add(new AnimationController<>(this, "faceplate", 0, state -> {
                ItemStack stack = state.getData(DataTickets.ITEMSTACK);
                if (stack == null) {
                    return PlayState.STOP;
                } else {
                    RawAnimation current = state.getController().getCurrentRawAnimation();
                    if (!isFaceplateOpen(stack)) {
                        return current == null ? PlayState.STOP : state.setAndContinue(FACEPLATE_CLOSE);
                    } else {
                        return state.setAndContinue(current != null && !FACEPLATE_HELD_OPEN.equals(current) ? FACEPLATE_OPEN : FACEPLATE_HELD_OPEN);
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

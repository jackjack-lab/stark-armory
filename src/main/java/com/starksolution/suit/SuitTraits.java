package com.starksolution.suit;

import net.minecraft.nbt.CompoundTag;
import com.starksolution.ability.AbilityManager;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.Allegiance;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.impl.CamouflageAbility;
import com.starksolution.config.CommonConfig;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent.Applicable;
import net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory")
public final class SuitTraits {
    private static final UUID LUCK_ID = UUID.fromString("5b0f1b8e-61a4-4d55-9b0e-0e3f1c2a7a01");
    private static final UUID SWIM_ID = UUID.fromString("5b0f1b8e-61a4-4d55-9b0e-0e3f1c2a7a02");
    private static final UUID HEAVY_ID = UUID.fromString("5b0f1b8e-61a4-4d55-9b0e-0e3f1c2a7a03");
    private static final UUID MODULE_ID = UUID.fromString("5b0f1b8e-61a4-4d55-9b0e-0e3f1c2a7a04");
    private static final Set<GameEvent> MOVEMENT = Set.of(
        GameEvent.STEP, GameEvent.HIT_GROUND, GameEvent.SWIM, GameEvent.SPLASH, GameEvent.FLAP, GameEvent.ELYTRA_GLIDE, GameEvent.RESONATE_1
    );
    private static final double MAGNET_RANGE = 7.0;
    private static final String NEXT_RESCUE = "starkarmory.next_void_rescue";
    private static final double FIELD_RANGE = 8.0;
    private static final Map<UUID, BlockPos> SAFE_GROUND = new HashMap<>();

    private SuitTraits() {
    }

    public static boolean has(LivingEntity entity, SuitTrait trait) {
        SuitDefinition suit = SuitCapabilities.fullSuit(entity);
        return suit == null ? false : suit.has(trait) || suit.modular() && SuitModule.of(entity.getItemBySlot(EquipmentSlot.CHEST)).grants(trait);
    }

    /** Watertight: every piece on and the faceplate shut. */
    public static boolean sealed(LivingEntity entity) {
        return has(entity, SuitTrait.WATER_BREATHING) && !SuitArmorItem.isFaceplateOpen(entity.getItemBySlot(EquipmentSlot.HEAD));
    }

    /** A sealed suit brings the air back little by little; an open one leaves the wearer to the water. */
    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent event) {
        if (sealed(event.getEntity())) {
            event.setCanBreathe(true);
            event.setCanRefillAir(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player && player.isAlive()) {
            SuitDefinition suit = SuitCapabilities.fullSuit(player);
            if (suit != null) {
                ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                int age = player.tickCount;
                if (age % 10 == 0 && AbilityToggles.anyActive(chest, CamouflageAbility.class)) {
                    CamouflageAbility.refresh(player);
                }

                if (has(player, SuitTrait.FREEZE_IMMUNE)) {
                    player.setTicksFrozen(0);
                }

                if (has(player, SuitTrait.FIRE_IMMUNE) && player.isOnFire()) {
                    player.clearFire();
                }

                if (age % 10 == 0 && has(player, SuitTrait.EFFECT_IMMUNE)) {
                    for (MobEffect effect : new MobEffect[]{MobEffects.POISON, MobEffects.WITHER, MobEffects.CONFUSION, ModEffects.PALLADIUM_POISONING.get()}) {
                        player.removeEffect(effect);
                    }
                }

                if (age % 80 == 0 && has(player, SuitTrait.REGENERATION) && player.getHealth() < player.getMaxHealth()) {
                    player.heal(1.0F);
                }

                if (age % 60 == 0 && has(player, SuitTrait.SELF_REPAIR)) {
                    selfRepair(player);
                }

                if (age % 20 == 0) {
                    passives(player, suit, chest);
                }

                if (age % 4 == 0 && has(player, SuitTrait.ITEM_MAGNET)) {
                    magnet(player, AbilityTuning.passive(suit, "magnet", (float)MAGNET_RANGE));
                }

                if (age % 40 == 0 && AbilityToggles.isOn(chest, ModAbilities.REGEN_FIELD.get())) {
                    regenField(player, AbilityTuning.value(suit, ModAbilities.REGEN_FIELD.get(), "heal", 0.0F));
                }

                if (CommonConfig.VOID_RESCUE_ENABLED.get() && has(player, SuitTrait.VOID_RESCUE)) {
                    voidRescue(player, Math.round(AbilityTuning.passive(suit, "void_rescue", 0.0F) * 20.0F));
                }
            }
        }
    }

    private static void passives(ServerPlayer player, SuitDefinition suit, ItemStack chest) {
        float solar = AbilityTuning.passive(suit, "solar", 0.0F);
        if (solar > 0.0F && player.level().isDay() && !player.level().isRaining() && player.level().canSeeSky(BlockPos.containing(player.getEyePosition()))) {
            SuitEnergy.receive(player, Math.round(solar), false);
        }

        float repair = AbilityTuning.passive(suit, "repair", 0.0F);
        if (repair > 0.0F && player.tickCount % 100 == 0 && outOfCombat(player, 200)) {
            for (ItemStack piece : player.getInventory().armor) {
                if (piece.getItem() instanceof SuitArmorItem && !SuitIntegrity.isDamaged(piece)) {
                    int max = SuitIntegrity.max(piece);
                    SuitIntegrity.set(piece, Math.min(max, SuitIntegrity.get(piece) + Math.max(1, Math.round(max * repair / 100.0F))));
                }
            }
        }
    }

    /** Neither hit nor hitting for this long. */
    public static boolean outOfCombat(ServerPlayer player, int ticks) {
        return player.getLastHurtByMob() == null && player.getLastHurtMob() == null
            || player.tickCount - Math.max(player.getLastHurtByMobTimestamp(), player.getLastHurtMobTimestamp()) > ticks;
    }

    private static void selfRepair(ServerPlayer player) {
        for (ItemStack piece : player.getInventory().armor) {
            if (piece.getItem() instanceof SuitArmorItem && !SuitIntegrity.isDamaged(piece)) {
                int max = SuitIntegrity.max(piece);
                if (SuitIntegrity.get(piece) < max) {
                    SuitIntegrity.set(piece, Math.min(max, SuitIntegrity.get(piece) + Math.max(1, max / 30)));
                    player.causeFoodExhaustion(1.5F);
                    player.serverLevel().sendParticles(ParticleTypes.SMALL_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.3, 0.5, 0.3, 0.0);
                    return;
                }
            }
        }
    }

    private static void magnet(ServerPlayer player, double range) {
        Vec3 center = player.position().add(0.0, 0.6, 0.0);

        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(range), itemx -> !itemx.hasPickUpDelay())) {
            Vec3 pull = center.subtract(item.position());
            if (!(pull.lengthSqr() < 1.0)) {
                item.setDeltaMovement(pull.normalize().scale(0.35));
            }
        }
    }

    private static void regenField(ServerPlayer player, float heal) {
        for (LivingEntity ally : player.level()
            .getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0), e -> e instanceof Player || Allegiance.allies(player, e))) {
            if (heal > 0.0F) {
                ally.heal(heal);
            } else {
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, true));
            }
        }

        player.serverLevel()
            .sendParticles(
                ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 12, 2.6666666666666665, 0.5, 2.6666666666666665, 0.0
            );
    }

    private static void voidRescue(ServerPlayer player, int recharge) {
        ServerLevel level = player.serverLevel();
        if (player.onGround() && !player.isPassenger()) {
            SAFE_GROUND.put(player.getUUID(), player.blockPosition());
        } else if (!(player.getY() > level.getMinBuildHeight() - 8)) {
            CompoundTag data = player.getPersistentData();
            long now = level.getServer().overworld().getGameTime();
            if (data.getLong(NEXT_RESCUE) > now) {
                return;
            }

            if (recharge > 0) {
                data.putLong(NEXT_RESCUE, now + recharge);
            }

            BlockPos safe = SAFE_GROUND.get(player.getUUID());
            if (safe == null || !level.isLoaded(safe)) {
                safe = level.dimension() == Level.END ? ServerLevel.END_SPAWN_POINT : level.getSharedSpawnPos();
                safe = level.getHeightmapPos(Types.MOTION_BLOCKING, safe);
            }

            player.teleportTo(safe.getX() + 0.5, safe.getY() + 1.0, safe.getZ() + 0.5);
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false));
            ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.void_rescue"), true));
        }
    }

    public static void forget(UUID player) {
        SAFE_GROUND.remove(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (event.getSource().getDirectEntity() instanceof LivingEntity attacker && attacker.hasEffect(ModEffects.STUNNED.get())) {
            event.setCanceled(true);
            return;
        }

        if (event.getSource().is(DamageTypeTags.IS_FIRE) && has(entity, SuitTrait.FIRE_IMMUNE)
            || event.getSource().is(DamageTypes.LIGHTNING_BOLT) && has(entity, SuitTrait.LIGHTNING_PROOF)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.getPersistentData().getLong("starkarmory.safe_landing") > entity.level().getGameTime()) {
            event.setDamageMultiplier(0.0F);
            entity.getPersistentData().remove("starkarmory.safe_landing");
        }
    }

    @SubscribeEvent
    public static void onEffect(Applicable event) {
        MobEffect effect = event.getEffectInstance().getEffect();
        if ((effect == MobEffects.POISON || effect == MobEffects.WITHER || effect == MobEffects.CONFUSION || effect == ModEffects.PALLADIUM_POISONING.get())
            && has(event.getEntity(), SuitTrait.EFFECT_IMMUNE)) {
            event.setResult(Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(BreakSpeed event) {
        Player player = event.getEntity();
        float speed = event.getNewSpeed();
        if (has(player, SuitTrait.FAST_DIGGING)) {
            SuitDefinition suit = SuitCapabilities.fullSuit(player);
            speed *= suit == null ? 1.8F : 1.0F + AbilityTuning.passive(suit, "dig_speed", 80.0F) / 100.0F;
        }

        if (has(player, SuitTrait.SWIM_SPEED) && player.isEyeInFluid(FluidTags.WATER)) {
            speed *= 5.0F;
        }

        event.setNewSpeed(speed);
    }

    @SubscribeEvent
    public static void onVisibility(LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);

            for (Ability ability : AbilityToggles.active(chest)) {
                if (ability instanceof CamouflageAbility camo) {
                    event.modifyVisibility(camo.visibility(player));
                }
            }

            if (has(player, SuitTrait.SILENT_STEPS) && player.isShiftKeyDown()) {
                event.modifyVisibility(0.5);
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);

            for (Ability ability : AbilityToggles.active(chest)) {
                if (ability instanceof CamouflageAbility camo && camo.breaksOnAttack()) {
                    SuitDefinition suit = SuitCapabilities.fullSuit(player);
                    if (suit == null) {
                        continue;
                    }

                    event.setAmount(event.getAmount() * (1.0F + AbilityTuning.value(suit, camo, "first_hit", 0.0F)));
                    AbilityManager.switchOff(player, suit, chest, camo);
                    ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.camouflage_broken"), true));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent event) {
        if (event.getCause() instanceof LivingEntity living && MOVEMENT.contains(event.getVanillaEvent()) && has(living, SuitTrait.SILENT_STEPS)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof SuitArmorItem item) {
            EquipmentSlot var5 = item.getEquipmentSlot();
            if (event.getSlotType() == var5) {
                SuitDefinition suit = item.definition();
                if (var5 == EquipmentSlot.CHEST && suit.has(SuitTrait.LUCK)) {
                    event.addModifier(Attributes.LUCK, new AttributeModifier(LUCK_ID, "Suit luck", 2.0, Operation.ADDITION));
                }

                if (var5 == EquipmentSlot.LEGS && suit.has(SuitTrait.SWIM_SPEED)) {
                    event.addModifier(ForgeMod.SWIM_SPEED.get(), new AttributeModifier(SWIM_ID, "Suit swim speed", 1.5, Operation.MULTIPLY_BASE));
                }

                float walk = AbilityTuning.passive(suit, "walk_speed", suit.has(SuitTrait.HEAVY) ? -15.0F : 0.0F);
                if (var5 == EquipmentSlot.LEGS && walk != 0.0F) {
                    event.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(HEAVY_ID, "Suit weight", walk / 100.0F, Operation.MULTIPLY_TOTAL));
                }

                if (var5 == EquipmentSlot.CHEST && suit.modular() && SuitModule.of(stack) == SuitModule.HEAVY) {
                    event.addModifier(Attributes.ARMOR, new AttributeModifier(MODULE_ID, "Heavy module", 6.0, Operation.ADDITION));
                    event.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(MODULE_ID, "Heavy module", 3.0, Operation.ADDITION));
                    event.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(MODULE_ID, "Heavy module", -0.1, Operation.MULTIPLY_TOTAL));
                }
            }
        }
    }
}

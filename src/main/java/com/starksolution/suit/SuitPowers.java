package com.starksolution.suit;

import com.starksolution.ability.Ability;
import com.starksolution.ability.impl.NanoCombat;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ExplosionMemory;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.Shockwave;
import com.starksolution.ability.impl.FlaresAbility;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.MotionTracker;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.StarkProjectile;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModEffects;
import com.starksolution.registry.ModSounds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent.Applicable;
import net.minecraftforge.event.entity.living.MobEffectEvent.Expired;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory")
public final class SuitPowers {
    public static final String DIVE_UNTIL = "starkarmory.dive_until";
    public static final String DIVE_SPEED = "starkarmory.dive_speed";
    public static final String EVADE_UNTIL = "starkarmory.evade_until";
    public static final String ICED_UNTIL = "starkarmory.iced_until";
    /** How far the threat scan marks enemies. */
    public static final double MARK_RANGE = 40.0;
    public static final String SPLIT_UNTIL = "starkarmory.split_until";
    private static final String CUSHION = "starkarmory.cushion";
    private static final String CUSHION_UNTIL = "starkarmory.cushion_until";
    public static final String FROST = "starkarmory.frost";
    public static final String HEAT = "starkarmory.heat";
    public static final int MAX_HEAT = 200;
    private static final UUID CLAMP_SPEED_ID = UUID.fromString("5b0f1b8e-61a4-4d55-9b0e-0e3f1c2a7a05");
    private static final UUID CLAMP_KNOCKBACK_ID = UUID.fromString("5b0f1b8e-61a4-4d55-9b0e-0e3f1c2a7a06");
    private static final UUID LIGHTWEIGHT_ID = UUID.fromString("5b0f1b8e-61a4-4d55-9b0e-0e3f1c2a7a07");
    private static final int FROST_MAX = 140;
    private static final int ICED_TICKS = 100;
    private static final int ICING_MARGIN = 48;
    private static final int REACTOR_ARRAY_FE = 40;
    private static final int LAVA_FE = 300;
    private static final int FIRE_FE = 60;
    private static final int WATER_FE = 100;
    private static final double WAKE_SPEED = 2.2;
    private static final int WAKE_INTERVAL = 30;
    private static final double MAGNET_RANGE = 10.0;
    private static final double CLAMP_RANGE = 2.5;
    private static final double CHAMELEON_VISIBILITY = 0.4;
    private static final int CHAMELEON_DELAY = 20;
    private static final int ANALYSIS_WINDOW = 400;
    private static final int HAZARD_RANGE = 14;
    private static final int HAZARD_REPEAT = 60;
    private static final double FRONT = 0.34;
    private static final Map<UUID, Map<UUID, SuitPowers.Analysis>> ANALYSES = new HashMap<>();
    private static final Map<UUID, Long> LAST_HAZARD = new HashMap<>();
    private static final Map<UUID, Long> LAST_WAKE = new HashMap<>();
    private static final Map<UUID, Integer> STILL = new HashMap<>();
    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Set<UUID> CHAMELEON_HIDDEN = new HashSet<>();

    private SuitPowers() {
    }

    public static boolean flightLocked(Player player) {
        CompoundTag data = player.getPersistentData();
        return data.contains("starkarmory.iced_until") && data.getLong("starkarmory.iced_until") > player.level().getGameTime()
            ? true
            : AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.FOOT_CLAMPS.get());
    }

    public static float damageScale(SuitDefinition suit) {
        return suit.stats().damageMultiplier() * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue();
    }

    public static boolean dark(Player player) {
        Level level = player.level();
        return level.isNight() || level.getMaxLocalRawBrightness(player.blockPosition()) < 7;
    }

    public static int heat(Player player) {
        return player.getPersistentData().getInt("starkarmory.heat");
    }

    public static void setHeat(Player player, int heat) {
        if (heat <= 0) {
            player.getPersistentData().remove("starkarmory.heat");
        } else {
            player.getPersistentData().putInt("starkarmory.heat", Math.min(200, heat));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player && player.isAlive()) {
            long now = player.level().getGameTime();
            tickDive(player, now);
            SuitDefinition worn = SuitCapabilities.fullSuit(player);
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            boolean clamped = worn != null && AbilityToggles.isOn(chest, ModAbilities.FOOT_CLAMPS.get());
            updateClamps(player, clamped);
            SuitDefinition active = SuitAccess.active(player);
            if (active != null && active.has(SuitTrait.REACTOR_ARRAY)) {
                SuitEnergy.receive(player, 40, false);
            }

            if (worn == null) {
                forgetChameleon(player);
            } else {
                if (worn.has(SuitTrait.ICES_UP)) {
                    icing(player, worn, now);
                }

                if (worn.has(SuitTrait.HEAT_SINK)) {
                    heatSink(player, chest);
                }

                if (worn.has(SuitTrait.HYDRO_CONVERTER)) {
                    hydrogen(player, chest);
                }

                if (worn.has(SuitTrait.TOXIN_FILTER) && player.tickCount % 10 == 0) {
                    for (MobEffect effect : new MobEffect[]{MobEffects.POISON, MobEffects.HUNGER, MobEffects.CONFUSION}) {
                        player.removeEffect(effect);
                    }
                }

                if (worn.has(SuitTrait.HAZARD_SENSOR) && player.tickCount % 10 == 0) {
                    hazards(player, now);
                }

                if (worn.has(SuitTrait.SONIC_WAKE)) {
                    sonicWake(player, worn, now);
                }

                if (clamped) {
                    clampHold(player);
                }

                if (AbilityToggles.isOn(chest, ModAbilities.MAGNETIC_FIELD.get())) {
                    magneticField(player);
                }

                if (AbilityToggles.isOn(chest, ModAbilities.CHAMELEON.get())) {
                    chameleon(player);
                } else {
                    forgetChameleon(player);
                }
            }
        }
    }

    private static void tickDive(ServerPlayer player, long now) {
        CompoundTag data = player.getPersistentData();
        if (data.contains("starkarmory.dive_until")) {
            if (now > data.getLong("starkarmory.dive_until")) {
                data.remove("starkarmory.dive_until");
                data.remove("starkarmory.dive_speed");
            } else if (!player.onGround() && !player.isInWater()) {
                StarkPlayerData.get(player).ifPresent(stark -> {
                    MotionTracker motion = stark.motion();
                    double speedx = Math.sqrt(motion.speed() * motion.speed() + motion.verticalSpeed() * motion.verticalSpeed());
                    data.putDouble("starkarmory.dive_speed", Math.max(data.getDouble("starkarmory.dive_speed"), speedx));
                });
            } else {
                double speed = Math.min(3.0, Math.max(1.0, data.getDouble("starkarmory.dive_speed")));
                data.remove("starkarmory.dive_until");
                data.remove("starkarmory.dive_speed");
                ServerLevel level = player.serverLevel();
                Vec3 at = player.position();
                if (player.isInWater()) {
                    level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.5, at.z, 60, 1.5, 0.4, 1.5, 0.3);
                } else {
                    SuitDefinition suit = SuitCapabilities.fullSuit(player);
                    float scale = suit == null ? 1.0F : damageScale(suit);
                    double radius = 2.5 + speed * 1.5;
                    Shockwave.blast(level, player, player, at, radius, (float)(5.0 + 5.0 * speed) * scale, (float)(0.8 + speed * 0.5));
                    Shockwave.effects(level, player, at, radius, 1.6F, 0.9F);
                }
            }
        }
    }

    private static void icing(ServerPlayer player, SuitDefinition suit, long now) {
        CompoundTag data = player.getPersistentData();
        int frost = data.getInt("starkarmory.frost");
        boolean flying = player.getAbilities().flying;
        float limit = AbilityTuning.passive(suit, "ice_altitude", 220.0F);
        boolean cold = player.getY() > limit;
        if (data.contains("starkarmory.iced_until")) {
            if (cold) {
                data.putLong("starkarmory.iced_until", now + 5L);
                player.setTicksFrozen(139);
            } else {
                data.remove("starkarmory.iced_until");
                hud(player, Component.translatable("hud.starkarmory.thawed"), false);
            }

            return;
        }

        if (flying && cold) {
            frost += 4;
        } else {
            frost = Math.max(0, frost - 3);
        }

        if (frost >= 140) {
            frost = 0;
            data.putLong("starkarmory.iced_until", now + 5L);
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.0F, 0.7F);
            hud(player, Component.translatable("hud.starkarmory.iced_up"), true);
        } else if (flying && cold && frost % 40 == 0) {
            hud(player, Component.translatable("hud.starkarmory.icing", Math.round(frost * 100.0F / 140.0F)), false);
        }

        if (frost == 0) {
            data.remove("starkarmory.frost");
        } else {
            data.putInt("starkarmory.frost", frost);
            player.setTicksFrozen(Math.min(frost, 139));
        }
    }

    private static void heatSink(ServerPlayer player, ItemStack chest) {
        int before = heat(player);
        int heat = before;
        boolean burning = player.level().getBlockStatesIfLoaded(player.getBoundingBox()).anyMatch(state -> state.is(BlockTags.FIRE))
            || player.level().getBlockState(player.blockPosition().below()).is(Blocks.MAGMA_BLOCK);
        if (player.isInLava()) {
            SuitEnergy.receive(player, 300, false);
            heat += 2;
        } else if (burning) {
            SuitEnergy.receive(player, 60, false);
            heat++;
        } else if (player.tickCount % 20 == 0) {
            heat--;
        }

        heat = Math.max(0, Math.min(200, heat));
        if (heat == 200 && before < 200) {
            hud(player, Component.translatable("hud.starkarmory.heat_full"), false);
        }

        if (heat != before) {
            setHeat(player, heat);
        }
    }

    private static void hydrogen(ServerPlayer player, ItemStack chest) {
        if (player.isInWater()) {
            SuitEnergy.receive(player, 100, false);
        }

        if (player.tickCount % 40 == 0 && player.isEyeInFluid(FluidTags.WATER)) {
            player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 220, 0, true, false, true));
        }
    }

    private static void hazards(ServerPlayer player, long now) {
        if (now - LAST_HAZARD.getOrDefault(player.getUUID(), 0L) >= 60L) {
            Entity threat = null;
            double best = Double.MAX_VALUE;

            for (Entity entity : player.level()
                .getEntities(
                    player,
                    player.getBoundingBox().inflate(14.0),
                    e -> e instanceof PrimedTnt || e instanceof WitherSkull || e instanceof Creeper creeper && creeper.getSwellDir() > 0
                )) {
                double distance = entity.distanceToSqr(player);
                if (distance < best) {
                    best = distance;
                    threat = entity;
                }
            }

            if (threat != null) {
                LAST_HAZARD.put(player.getUUID(), now);
                hud(player, Component.translatable("hud.starkarmory.hazard", threat.getDisplayName(), Math.round(Math.sqrt(best))), true);
                player.playNotifySound(ModSounds.HUD_ALERT.get(), SoundSource.PLAYERS, 0.9F, 1.5F);
            }
        }
    }

    private static void sonicWake(ServerPlayer player, SuitDefinition suit, long now) {
        if (player.getAbilities().flying) {
            StarkPlayerData.get(player).ifPresent(data -> {
                if (!(data.motion().speed() < Math.min(WAKE_SPEED, 0.9 * 0.75 * suit.stats().flightSpeed()))) {
                    if (now - LAST_WAKE.getOrDefault(player.getUUID(), 0L) >= 30L) {
                        LAST_WAKE.put(player.getUUID(), now);
                        ServerLevel level = player.serverLevel();
                        Vec3 at = player.position().add(0.0, 1.0, 0.0);
                        level.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
                        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 30, 1.4, 0.7, 1.4, 0.06);
                        level.playSound(null, at.x, at.y, at.z, ModSounds.SONIC_WAVE.get(), SoundSource.PLAYERS, 1.6F, 1.3F);
                        Shockwave.blast(
                            level, player, player, at, 4.0,
                            AbilityTuning.passive(suit, "wake_damage", 6.0F * suit.stats().damageMultiplier()) * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue(),
                            1.2F, true
                        );
                    }
                }
            });
        }
    }

    private static void updateClamps(ServerPlayer player, boolean on) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance knockback = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (speed != null && knockback != null) {
            if (on) {
                if (speed.getModifier(CLAMP_SPEED_ID) == null) {
                    speed.addTransientModifier(new AttributeModifier(CLAMP_SPEED_ID, "Foot clamps", -1.0, Operation.MULTIPLY_TOTAL));
                }

                if (knockback.getModifier(CLAMP_KNOCKBACK_ID) == null) {
                    knockback.addTransientModifier(new AttributeModifier(CLAMP_KNOCKBACK_ID, "Foot clamps", 1.0, Operation.ADDITION));
                }
            } else {
                if (speed.getModifier(CLAMP_SPEED_ID) != null) {
                    speed.removeModifier(CLAMP_SPEED_ID);
                }

                if (knockback.getModifier(CLAMP_KNOCKBACK_ID) != null) {
                    knockback.removeModifier(CLAMP_KNOCKBACK_ID);
                }
            }
        }
    }

    private static void clampHold(ServerPlayer player) {
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }

        if (player.tickCount % 10 == 0) {
            for (LivingEntity target : player.level()
                .getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2.5), e -> e instanceof Enemy && AbilityTargets.canHarm(player, e))) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 4, false, false));
            }
        }
    }

    private static void magneticField(ServerPlayer player) {
        FlaresAbility.deflect(player, 6.0);
        if (player.tickCount % 2 == 0) {
            ServerLevel level = player.serverLevel();
            Vec3 center = player.position().add(0.0, 0.8, 0.0);
            AABB area = player.getBoundingBox().inflate(10.0);

            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area, itemx -> !itemx.hasPickUpDelay())) {
                Vec3 pull = center.subtract(item.position());
                if (!(pull.lengthSqr() < 1.0)) {
                    item.setDeltaMovement(pull.normalize().scale(0.45));
                }
            }

            for (Mob mob : level.getEntitiesOfClass(Mob.class, area, m -> metallic(m) && AbilityTargets.canHarm(player, m))) {
                Vec3 pull = center.subtract(mob.position());
                if (!(pull.lengthSqr() < 4.0)) {
                    Vec3 dir = pull.normalize();
                    mob.push(dir.x * 0.12, 0.02, dir.z * 0.12);
                    mob.hurtMarked = true;
                }
            }

            if (player.tickCount % 10 == 0) {
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6.0 + player.tickCount * 0.1;
                    level.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK, center.x + Math.cos(angle) * 1.3, center.y, center.z + Math.sin(angle) * 1.3, 1, 0.0, 0.2, 0.0, 0.0
                    );
                }
            }
        }
    }

    private static boolean metallic(Mob mob) {
        if (mob instanceof IronGolem) {
            return true;
        }

        for (ItemStack armor : mob.getArmorSlots()) {
            if (armor.getItem() instanceof ArmorItem piece
                && (piece.getMaterial() == ArmorMaterials.IRON || piece.getMaterial() == ArmorMaterials.CHAIN || piece.getMaterial() == ArmorMaterials.GOLD)) {
                return true;
            }
        }

        return mob.getMainHandItem().getItem() instanceof TieredItem tool && (tool.getTier() == Tiers.IRON || tool.getTier() == Tiers.GOLD);
    }

    private static void chameleon(ServerPlayer player) {
        UUID id = player.getUUID();
        Vec3 last = LAST_POS.put(id, player.position());
        boolean still = last != null && last.distanceToSqr(player.position()) < 0.0025 && !player.isSwimming();
        int ticks = still ? STILL.merge(id, 1, Integer::sum) : 0;
        if (!still) {
            STILL.put(id, 0);
        }

        if (ticks >= 20) {
            if (ticks == 20) {
                for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0), m -> m.getTarget() == player)) {
                    mob.setTarget(null);
                }

                player.level()
                    .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.5F, 1.6F);
            }

            MobEffectInstance current = player.getEffect(MobEffects.INVISIBILITY);
            if (current == null || CHAMELEON_HIDDEN.contains(id) && current.getDuration() < 20) {
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, true, false, false));
                CHAMELEON_HIDDEN.add(id);
            }
        } else if (CHAMELEON_HIDDEN.remove(id)) {
            player.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    private static void forgetChameleon(ServerPlayer player) {
        UUID id = player.getUUID();
        STILL.remove(id);
        LAST_POS.remove(id);
        if (CHAMELEON_HIDDEN.remove(id)) {
            player.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    public static void onAttack(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity() instanceof ServerPlayer split
            && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && split.getPersistentData().getLong(SPLIT_UNTIL) > split.level().getGameTime()) {
            event.setCanceled(true);
            return;
        }

        if (event.getEntity() instanceof ServerPlayer player
            && source.is(DamageTypeTags.IS_PROJECTILE)
            && player.getPersistentData().getLong("starkarmory.evade_until") > player.level().getGameTime()) {
            event.setCanceled(true);
        } else {
            if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getTags().contains("starkarmory.dart")) {
                if (!AbilityTargets.canHarm(source.getEntity(), event.getEntity())) {
                    event.setCanceled(true);
                    arrow.discard();
                } else {
                    event.getEntity().invulnerableTime = 0;
                }
            }
        }
    }

    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        LivingEntity victim = event.getEntity();
        long now = victim.level().getGameTime();
        float amount = event.getAmount();
        if (source.getEntity() instanceof ServerPlayer attacker && attacker != victim) {
            if (source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == attacker && attacker.getMainHandItem().isEmpty() && !AbilityTargets.striking() && !NanoCombat.bladesOut(attacker)) {
                amount += SuitCapabilities.of(attacker).punchBonus();
            }

            SuitDefinition suit = SuitAccess.active(attacker);
            if (suit != null) {
                amount = dealt(attacker, suit, victim, source, amount, now);
            }
        }

        if (victim instanceof ServerPlayer player) {
            SuitDefinition suit = SuitCapabilities.fullSuit(player);
            if (suit != null) {
                amount = taken(player, suit, source, amount, now);
            }
        } else if (victim instanceof MechEntity mech && AbilityToggles.isOn(mech.reactor(), ModAbilities.HYDRAULIC_LOCK.get())) {
            amount *= 0.4F;
        }

        event.setAmount(amount);
    }

    private static float dealt(ServerPlayer attacker, SuitDefinition suit, LivingEntity victim, DamageSource source, float amount, long now) {
        ItemStack reactor = SuitAccess.reactor(attacker);
        float scale = 1.0F;
        if (suitWeapon(source) && AbilityToggles.isOn(reactor, ModAbilities.FOOT_CLAMPS.get())) {
            scale *= 1.5F;
        }

        if (suit.has(SuitTrait.OVERCHARGED_REPULSORS) && (source.is(ModDamageTypes.REPULSOR) || source.is(ModDamageTypes.UNIBEAM))) {
            scale *= 1.35F;
        }

        if (suit.has(SuitTrait.SHADOW_PLATING) && source.is(ModDamageTypes.LASER)) {
            scale *= 1.2F;
        }

        boolean melee = source.getDirectEntity() == attacker && source.is(DamageTypes.PLAYER_ATTACK);
        if (melee && suit.has(SuitTrait.AMBUSH) && victim instanceof Mob mob && mob.getTarget() != attacker) {
            scale *= 1.9F;
            attacker.serverLevel().sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.3, 0.3, 0.3, 0.2);
        }

        Ability scan = ModAbilities.THREAT_SCAN.get();
        if (victim instanceof Enemy && AbilityToggles.isOn(reactor, scan) && victim.distanceToSqr(attacker) < MARK_RANGE * MARK_RANGE) {
            scale *= 1.0F + AbilityTuning.value(suit, scan, "damage_bonus", 0.0F) / 100.0F;
        }

        return amount * scale;
    }

    private static float taken(ServerPlayer player, SuitDefinition suit, DamageSource source, float amount, long now) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        amount = cushioned(player, amount, now);
        Vec3 from = source.getSourcePosition();
        if (suit.has(SuitTrait.FRONT_PLATED) && from != null && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            double facing = facing(player, from);
            if (facing >= 0.34) {
                amount *= 0.65F;
            } else if (facing <= -0.34) {
                amount *= 1.4F;
            }
        }

        boolean explosion = source.is(DamageTypeTags.IS_EXPLOSION);
        if (explosion && suit.has(SuitTrait.BLAST_PROOF)) {
            amount *= 0.4F;
        }

        if (AbilityToggles.isOn(chest, ModAbilities.REACTIVE_ARMOR.get())) {
            if (explosion) {
                amount *= 0.5F;
            }

            reflect(player, source, amount);
        }

        if (AbilityToggles.isOn(chest, ModAbilities.COMBAT_ANALYSIS.get()) && source.getEntity() instanceof LivingEntity attacker && attacker != player) {
            SuitPowers.Analysis analysis = learn(player, suit, attacker, now);
            float chance = AbilityTuning.value(suit, ModAbilities.COMBAT_ANALYSIS.get(), "parry", 40.0F) / 100.0F;
            if (analysis.until > now && amount > 0.0F && !source.is(DamageTypeTags.BYPASSES_ARMOR) && player.getRandom().nextFloat() < chance) {
                amount = 0.0F;
                Vec3 at = player.getEyePosition().add(attacker.getEyePosition().subtract(player.getEyePosition()).normalize().scale(0.8));
                player.serverLevel().sendParticles(ParticleTypes.CRIT, at.x, at.y - 0.3, at.z, 14, 0.2, 0.2, 0.2, 0.3);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 1.1F, 1.5F);
                hud(player, Component.translatable("hud.starkarmory.parried"), false);
            }
        }

        return amount;
    }

    /** Swallows this much damage within the next ten seconds. */
    public static void cushion(ServerPlayer player, float amount) {
        player.getPersistentData().putFloat(CUSHION, amount);
        player.getPersistentData().putLong(CUSHION_UNTIL, player.level().getGameTime() + 200L);
        hud(player, Component.translatable("hud.starkarmory.cushion", Math.round(amount)), false);
    }

    private static float cushioned(ServerPlayer player, float amount, long now) {
        CompoundTag data = player.getPersistentData();
        float left = data.getLong(CUSHION_UNTIL) > now ? data.getFloat(CUSHION) : 0.0F;
        if (left <= 0.0F || amount <= 0.0F) {
            return amount;
        }

        float taken = Math.min(left, amount);
        data.putFloat(CUSHION, left - taken);
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(0.6), player.getZ(), 16, 0.5, 0.6, 0.5, 0.1);
        hud(player, Component.translatable("hud.starkarmory.cushion", Math.round(left - taken)), false);
        return amount - taken;
    }

    private static void reflect(ServerPlayer player, DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof LivingEntity attacker
            && attacker == source.getEntity()
            && attacker != player
            && (source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO))
            && AbilityTargets.canHarm(player, attacker)) {
            AbilityTargets.hurt(attacker, ModDamageTypes.source(player.level(), ModDamageTypes.REPULSOR, player, player), amount * 0.4F);
            attacker.knockback(0.8, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
            player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, attacker.getX(), attacker.getY(0.5), attacker.getZ(), 12, 0.3, 0.4, 0.3, 0.2);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 0.9F, 0.7F);
        }
    }

    private static SuitPowers.Analysis learn(ServerPlayer player, SuitDefinition suit, LivingEntity attacker, long now) {
        Ability ability = ModAbilities.COMBAT_ANALYSIS.get();
        int time = Math.round(AbilityTuning.value(suit, ability, "seconds", 8.0F) * 20.0F);
        Map<UUID, SuitPowers.Analysis> known = ANALYSES.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        if (known.size() > 32) {
            known.values().removeIf(a -> a.until < now && now - a.first > 400L);
        }

        SuitPowers.Analysis analysis = known.computeIfAbsent(attacker.getUUID(), k -> new SuitPowers.Analysis());
        if (analysis.until > now) {
            return analysis;
        }

        if (now - analysis.first > 400L) {
            analysis.first = now;
            analysis.hits = 0;
        }

        if (++analysis.hits >= AbilityTuning.value(suit, ability, "hits", 5.0F)) {
            analysis.hits = 0;
            analysis.until = now + time;
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, time, 0, false, true));
            attacker.addEffect(new MobEffectInstance(MobEffects.GLOWING, time, 0, false, false));
            hud(player, Component.translatable("hud.starkarmory.combat_analysis", attacker.getDisplayName()), false);
            player.playNotifySound(ModSounds.HUD_BEEP.get(), SoundSource.PLAYERS, 0.9F, 1.6F);
        }

        return analysis;
    }

    private static boolean suitWeapon(DamageSource source) {
        return source.is(ModDamageTypes.REPULSOR)
            || source.is(ModDamageTypes.UNIBEAM)
            || source.is(ModDamageTypes.LASER)
            || source.is(ModDamageTypes.SUIT_PIECE)
            || source.is(ModDamageTypes.ELECTRIC)
            || source.is(ModDamageTypes.ARMOR_PIERCING)
            || source.is(DamageTypeTags.IS_EXPLOSION) && source.getDirectEntity() instanceof StarkProjectile
            || source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getTags().contains("starkarmory.dart");
    }

    private static double facing(Player player, Vec3 from) {
        Vec3 look = player.getViewVector(1.0F).multiply(1.0, 0.0, 1.0);
        Vec3 toSource = from.subtract(player.position()).multiply(1.0, 0.0, 1.0);
        return !(look.lengthSqr() < 1.0E-4) && !(toSource.lengthSqr() < 1.0E-4) ? look.normalize().dot(toSource.normalize()) : 0.0;
    }

    @SubscribeEvent
    public static void onVisibility(LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player) {
            SuitDefinition suit = SuitCapabilities.fullSuit(player);
            if (suit != null) {
                if (suit.has(SuitTrait.LOW_PROFILE) && player.isCrouching()) {
                    event.modifyVisibility(0.4);
                }

                if (suit.has(SuitTrait.SHADOW_PLATING) && dark(player)) {
                    event.modifyVisibility(0.5);
                }

                if (AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.CHAMELEON.get())) {
                    event.modifyVisibility(STILL.getOrDefault(player.getUUID(), 0) >= CHAMELEON_DELAY ? 0.1 : 0.4);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onEffect(Applicable event) {
        MobEffect effect = event.getEffectInstance().getEffect();
        if ((effect == MobEffects.POISON || effect == MobEffects.HUNGER || effect == MobEffects.CONFUSION)
            && SuitTraits.has(event.getEntity(), SuitTrait.TOXIN_FILTER)) {
            event.setResult(Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onEffectExpired(Expired event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance != null && instance.getEffect() == ModEffects.OVERDRIVE.get() && event.getEntity() instanceof ServerPlayer player) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 0.8F);
            player.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY(1.0), player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            hud(player, Component.translatable("hud.starkarmory.overdrive_overheat"), true);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player) {
            Vec3 var3 = player.getDeltaMovement();
            if (AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.FOOT_CLAMPS.get())) {
                player.setDeltaMovement(var3.x, 0.0, var3.z);
            } else if (SuitTraits.has(player, SuitTrait.LIGHTWEIGHT)) {
                player.setDeltaMovement(var3.add(0.0, 0.15, 0.0));
            }
        }
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player player && AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.FOOT_CLAMPS.get())
            || entity instanceof MechEntity mech && AbilityToggles.isOn(mech.reactor(), ModAbilities.HYDRAULIC_LOCK.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (event.getItemStack().getItem() instanceof SuitArmorItem item
            && event.getSlotType() == EquipmentSlot.LEGS
            && item.getEquipmentSlot() == EquipmentSlot.LEGS
            && item.definition().has(SuitTrait.LIGHTWEIGHT)) {
            event.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(LIGHTWEIGHT_ID, "Lightweight suit", 0.3, Operation.MULTIPLY_TOTAL));
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ExplosionMemory.clear();
        ANALYSES.clear();
        LAST_HAZARD.clear();
        LAST_WAKE.clear();
        STILL.clear();
        LAST_POS.clear();
        CHAMELEON_HIDDEN.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ANALYSES.remove(id);
        LAST_HAZARD.remove(id);
        LAST_WAKE.remove(id);
        STILL.remove(id);
        LAST_POS.remove(id);
        CHAMELEON_HIDDEN.remove(id);
    }

    private static void hud(ServerPlayer player, Component text, boolean alert) {
        ModNetwork.sendToPlayer(player, new HudMessagePacket(text, alert));
    }

    private static final class Analysis {
        int hits;
        long first;
        long until;
    }
}

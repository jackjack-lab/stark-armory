package com.starkarmory.ability.impl;

import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.damagesource.CombatRules;
import com.starkarmory.ability.AbilityTuning;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityToggles;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitDefinition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

public final class NanoCombat {
    private static final double FRONT_ARC = 0.34;

    private NanoCombat() {
    }

    @Nullable
    private static NanoShieldAbility shieldAgainst(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR) || source.is(DamageTypeTags.BYPASSES_SHIELD) || SuitCapabilities.fullSuit(player) == null) {
            return null;
        }

        Vec3 from = source.getSourcePosition();
        if (from == null || !inFront(player, from)) {
            return null;
        }

        for (Ability ability : AbilityToggles.active(player.getItemBySlot(EquipmentSlot.CHEST))) {
            if (ability instanceof NanoShieldAbility shield) {
                return shield;
            }
        }

        return null;
    }

    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        DamageSource source = event.getSource();
        NanoShieldAbility shield = shieldAgainst(player, source);
        if (shield == null) {
            return;
        }

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (shield.nanites()) {
            SuitDefinition suit = SuitCapabilities.fullSuit(player);
            if (event.getAmount() > shield.left(suit, chest, player.level().getGameTime())) {
                // The rest goes through once the blow really lands.
                return;
            }

            shield.take(player, suit, chest, event.getAmount());
        } else {
            int cost = Math.round(event.getAmount() * NanoShieldAbility.COST_PER_DAMAGE * CommonConfig.ENERGY_MULTIPLIER.get().floatValue());
            if (!player.getAbilities().instabuild) {
                if (SuitEnergy.extract(player, cost, true) < cost) {
                    return;
                }

                SuitEnergy.extract(player, cost, false);
            }

            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 0.8F, 1.5F);
        }

        event.setCanceled(true);
        if (source.getDirectEntity() instanceof LivingEntity attacker && !source.isIndirect()) {
            attacker.knockback(0.6, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
        }
    }

    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity() instanceof ServerPlayer victim) {
            NanoShieldAbility shield = shieldAgainst(victim, source);
            if (shield != null && shield.nanites()) {
                event.setAmount(shield.take(victim, SuitCapabilities.fullSuit(victim), victim.getItemBySlot(EquipmentSlot.CHEST), event.getAmount()));
            }
        }

        if (source.getEntity() instanceof ServerPlayer player && source.getDirectEntity() == player && source.is(DamageTypes.PLAYER_ATTACK) && !AbilityTargets.striking()) {
            SuitDefinition suit = SuitCapabilities.fullSuit(player);
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (suit != null) {
                NanoBladesAbility blades = null;

                for (Ability ability : AbilityToggles.active(chest)) {
                    if (ability instanceof NanoBladesAbility found) {
                        blades = found;
                    }
                }

                if (blades != null) {
                    float bonus = blades.bonus() * suit.stats().damageMultiplier() * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue();
                    if (event.getEntity() instanceof Player) {
                        bonus *= CommonConfig.PVP_MULTIPLIER.get().floatValue();
                    }

                    LivingEntity struck = event.getEntity();
                    if (AbilityTuning.has(suit, blades, "damage")) {
                        // The blade replaces the fist; a held weapon keeps its own damage on top. Weak swings stay weak.
                        float swing = player.getMainHandItem().isEmpty() ? Math.min(1.5F, event.getAmount()) : 1.0F;
                        float held = player.getMainHandItem().isEmpty() ? 0.0F : event.getAmount();
                        float blow = AbilityTuning.value(suit, blades, "damage", 0.0F) * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue() * swing;
                        if (struck instanceof Player) {
                            blow *= CommonConfig.PVP_MULTIPLIER.get().floatValue();
                        }

                        event.setAmount(pierce(struck, held + blow, AbilityTuning.value(suit, blades, "pierce", 0.0F)));
                    } else {
                        event.setAmount(event.getAmount() + bonus);
                    }

                    if (!player.getAbilities().instabuild) {
                        SuitEnergy.extract(player, 40, false);
                    }

                    LivingEntity victim = event.getEntity();
                    if (blades.heated()) {
                        victim.setSecondsOnFire(4);
                    }

                    player.level()
                        .playSound(null, victim.getX(), victim.getY(), victim.getZ(), blades.nanites() ? SoundEvents.PLAYER_ATTACK_SWEEP : ModSounds.CLAW_SLASH.get(), SoundSource.PLAYERS, 0.8F, 1.4F);
                }
            }
        }
    }

    /** The damage that, against the full armor, does as much as this one against only a part of it. */
    private static float pierce(LivingEntity target, float amount, float ignored) {
        if (ignored <= 0.0F || target.getArmorValue() <= 0) {
            return amount;
        }

        float toughness = (float)target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float wanted = CombatRules.getDamageAfterAbsorb(amount, target.getArmorValue() * (1.0F - ignored), toughness);
        float low = amount;
        float high = amount * 5.0F;
        for (int i = 0; i < 20; i++) {
            float middle = (low + high) / 2.0F;
            if (CombatRules.getDamageAfterAbsorb(middle, target.getArmorValue(), toughness) < wanted) {
                low = middle;
            } else {
                high = middle;
            }
        }

        return high;
    }

    /** Whether the arms carry blades that replace the bare punch. */
    public static boolean bladesOut(ServerPlayer player) {
        SuitDefinition suit = SuitCapabilities.fullSuit(player);
        return suit != null
            && AbilityToggles.active(player.getItemBySlot(EquipmentSlot.CHEST))
                .stream()
                .anyMatch(a -> a instanceof NanoBladesAbility && AbilityTuning.has(suit, a, "damage"));
    }

    private static boolean inFront(Player player, Vec3 from) {
        Vec3 facing = player.getViewVector(1.0F).multiply(1.0, 0.0, 1.0);
        Vec3 toAttacker = from.subtract(player.position()).multiply(1.0, 0.0, 1.0);
        return !(facing.lengthSqr() < 1.0E-4) && !(toAttacker.lengthSqr() < 1.0E-4) ? facing.normalize().dot(toAttacker.normalize()) >= 0.34 : false;
    }
}

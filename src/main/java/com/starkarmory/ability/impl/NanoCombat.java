package com.starkarmory.ability.impl;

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

    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!AbilityToggles.active(chest).stream().noneMatch(a -> a instanceof NanoShieldAbility) && SuitCapabilities.fullSuit(player) != null) {
                DamageSource source = event.getSource();
                if (!source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.BYPASSES_SHIELD)) {
                    Vec3 from = source.getSourcePosition();
                    if (from != null && inFront(player, from)) {
                        int cost = Math.round(event.getAmount() * 120.0F * CommonConfig.ENERGY_MULTIPLIER.get().floatValue());
                        if (!player.getAbilities().instabuild) {
                            if (SuitEnergy.extract(chest, cost, true) < cost) {
                                return;
                            }

                            SuitEnergy.extract(chest, cost, false);
                        }

                        event.setCanceled(true);
                        player.level()
                            .playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 0.8F, 1.5F);
                        if (source.getDirectEntity() instanceof LivingEntity attacker && !source.isIndirect()) {
                            attacker.knockback(0.6, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
                        }
                    }
                }
            }
        }
    }

    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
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

                    event.setAmount(event.getAmount() + bonus);
                    if (!player.getAbilities().instabuild) {
                        SuitEnergy.extract(chest, 40, false);
                    }

                    LivingEntity victim = event.getEntity();
                    if (blades.heated()) {
                        victim.setSecondsOnFire(4);
                    }

                    player.level()
                        .playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.4F);
                }
            }
        }
    }

    private static boolean inFront(Player player, Vec3 from) {
        Vec3 facing = player.getViewVector(1.0F).multiply(1.0, 0.0, 1.0);
        Vec3 toAttacker = from.subtract(player.position()).multiply(1.0, 0.0, 1.0);
        return !(facing.lengthSqr() < 1.0E-4) && !(toAttacker.lengthSqr() < 1.0E-4) ? facing.normalize().dot(toAttacker.normalize()) >= 0.34 : false;
    }
}

package com.starksolution.entity.ai;

import com.starksolution.ability.AbilityTuning;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.energy.ShellPower;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.MicroMissileEntity;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitStatsManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class ShellAttacks {
    private static final int REPULSOR_COST = 250;
    private static final int MISSILE_COST = 900;
    private static final int LASER_COST = 600;
    private static final int BEAM_COST = 1500;
    private static final int MELEE_COST = 150;

    private ShellAttacks() {
    }

    public static boolean spend(SuitShellEntity shell, int amount) {
        ItemStack chest = shell.items().get(SuitRack.index(EquipmentSlot.CHEST));
        if (chest.isEmpty()) {
            return false;
        }

        int cost = Math.round(amount * CommonConfig.ENERGY_MULTIPLIER.get().floatValue());
        return ShellPower.spend(shell, cost);
    }

    public static Vec3 muzzle(SuitShellEntity shell) {
        return muzzle(shell, false);
    }

    private static Vec3 muzzle(SuitShellEntity shell, boolean left) {
        double yaw = shell.yBodyRot * (float) (Math.PI / 180.0);
        double side = (left ? -0.3 : 0.3) * shell.getBbWidth() / 0.6;
        return shell.position().add(-Math.cos(yaw) * side, shell.getBbHeight() * 0.72, -Math.sin(yaw) * side);
    }

    public static Vec3 aimPoint(LivingEntity target) {
        return target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
    }

    private static float damage(SuitShellEntity shell, float base) {
        SuitDefinition suit = shell.suit();
        float suitScale = suit == null ? 1.0F : SuitStatsManager.get(suit).damageMultiplier();
        if (suit != null) {
            suitScale *= 1.0F + AbilityTuning.passive(suit, "sentry_damage", 0.0F) / 100.0F;
        }

        return base * suitScale * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue();
    }

    private static int glow(SuitShellEntity shell) {
        SuitDefinition suit = shell.suit();
        return suit == null ? 12580095 : suit.palette().glow();
    }

    public static boolean repulsor(ServerLevel level, SuitShellEntity shell, LivingEntity target) {
        if (!spend(shell, 250)) {
            return false;
        }

        Vec3 from = muzzle(shell, shell.nextHand());
        Vec3 direction = aimPoint(target).subtract(from).normalize();
        level.addFreshEntity(RepulsorBlastEntity.create(level, shell, from, direction.scale(2.2), 0.3F, damage(shell, 5.0F), 0.0F, glow(shell)));
        sound(level, shell, ModSounds.REPULSOR_FIRE.get(), 1.1F);
        return true;
    }

    /** The owner's shot, repeated: same charge, at an enemy or just at a point. */
    public static boolean repulsorAt(ServerLevel level, SuitShellEntity shell, Vec3 point, float charge) {
        if (!spend(shell, Math.round(250.0F + 500.0F * charge))) {
            return false;
        }

        Vec3 from = muzzle(shell, shell.nextHand());
        Vec3 direction = point.subtract(from).normalize();
        float burst = charge >= 0.6F ? 1.0F + charge * 0.5F : 0.0F;
        level.addFreshEntity(
            RepulsorBlastEntity.create(
                level, shell, from, direction.scale(2.2 + 0.4 * charge), 0.18F + 0.32F * charge, damage(shell, 3.0F + 6.0F * charge), burst, glow(shell)
            )
        );
        sound(level, shell, ModSounds.REPULSOR_FIRE.get(), 1.2F - 0.4F * charge);
        return true;
    }

    public static boolean beamAt(ServerLevel level, SuitShellEntity shell, Vec3 point, float charge) {
        if (!spend(shell, BEAM_COST)) {
            return false;
        }

        Vec3 from = shell.position().add(0.0, shell.getBbHeight() * 0.68, 0.0);
        Vec3 direction = point.subtract(from).normalize();
        level.addFreshEntity(
            RepulsorBlastEntity.create(level, shell, from, direction.scale(2.6), 0.5F + 0.3F * charge, damage(shell, 6.0F + 6.0F * charge), 2.2F, glow(shell))
        );
        sound(level, shell, ModSounds.UNIBEAM.get(), 1.0F);
        return true;
    }

    public static boolean signature(ServerLevel level, SuitShellEntity shell, LivingEntity target, ShellWeapon weapon) {
        return switch (weapon) {
            case REPULSOR -> chargedRepulsor(level, shell, target);
            case MISSILES -> missiles(level, shell, target);
            case LASER -> laser(level, shell, target);
            case BEAM -> beam(level, shell, target);
            case MELEE -> melee(level, shell, target);
        };
    }

    private static boolean chargedRepulsor(ServerLevel level, SuitShellEntity shell, LivingEntity target) {
        if (!spend(shell, 750)) {
            return false;
        }

        Vec3 from = muzzle(shell);
        Vec3 direction = aimPoint(target).subtract(from).normalize();
        level.addFreshEntity(RepulsorBlastEntity.create(level, shell, from, direction.scale(1.8), 0.55F, damage(shell, 9.0F), 1.5F, glow(shell)));
        sound(level, shell, ModSounds.REPULSOR_FIRE.get(), 0.8F);
        return true;
    }

    private static boolean missiles(ServerLevel level, SuitShellEntity shell, LivingEntity target) {
        if (!spend(shell, 900)) {
            return false;
        }

        Vec3 from = shell.position().add(0.0, shell.getBbHeight() * 0.9, 0.0);

        for (int i = 0; i < 3; i++) {
            double spread = (i - 1) * 0.35;
            double yaw = shell.yBodyRot * (float) (Math.PI / 180.0);
            Vec3 launch = new Vec3(-Math.cos(yaw) * spread, 0.55, -Math.sin(yaw) * spread);
            level.addFreshEntity(
                MicroMissileEntity.create(level, shell, from, launch, target, aimPoint(target), damage(shell, 5.0F), 1.6F).flight(6, 0.2F, 1.6F, 0.12F)
            );
        }

        sound(level, shell, ModSounds.MISSILE_LAUNCH.get(), 1.0F);
        return true;
    }

    private static boolean laser(ServerLevel level, SuitShellEntity shell, LivingEntity target) {
        if (shell.hasLineOfSight(target) && spend(shell, 600)) {
            Vec3 from = muzzle(shell);
            Vec3 to = aimPoint(target);
            DustParticleOptions dust = new DustParticleOptions(new Vector3f(1.0F, 0.25F, 0.2F), 0.8F);
            int steps = (int)Math.ceil(from.distanceTo(to) * 3.0);

            for (int i = 0; i <= steps; i++) {
                Vec3 p = from.lerp(to, (double)i / steps);
                level.sendParticles(dust, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }

            AbilityTargets.hurt(target, ModDamageTypes.source(level, ModDamageTypes.LASER, shell, shell), damage(shell, 9.0F));
            sound(level, shell, ModSounds.LASER.get(), 1.2F);
            return true;
        } else {
            return false;
        }
    }

    private static boolean beam(ServerLevel level, SuitShellEntity shell, LivingEntity target) {
        if (!spend(shell, 1500)) {
            return false;
        }

        Vec3 from = shell.position().add(0.0, shell.getBbHeight() * 0.68, 0.0);
        Vec3 direction = aimPoint(target).subtract(from).normalize();
        level.addFreshEntity(RepulsorBlastEntity.create(level, shell, from, direction.scale(2.6), 0.8F, damage(shell, 12.0F), 2.2F, glow(shell)));
        sound(level, shell, ModSounds.UNIBEAM.get(), 1.0F);
        return true;
    }

    private static boolean melee(ServerLevel level, SuitShellEntity shell, LivingEntity target) {
        double reach = shell.getBbWidth() + target.getBbWidth() + 1.2;
        if (!(shell.distanceToSqr(target) > reach * reach) && spend(shell, 150)) {
            float base = shell instanceof MechEntity ? 14.0F : 7.0F;
            AbilityTargets.hurt(target, level.damageSources().mobAttack(shell), damage(shell, base));
            double yaw = shell.getYRot() * (float) (Math.PI / 180.0);
            target.knockback(shell instanceof MechEntity ? 1.4 : 0.8, Math.sin(yaw), -Math.cos(yaw));
            if (shell instanceof MechEntity mech) {
                mech.triggerAnim("arms", mech.nextFist() ? "punch_right" : "punch_left");
            }

            sound(level, shell, ModSounds.PIECE_WHOOSH.get(), 0.7F);
            return true;
        } else {
            return false;
        }
    }

    private static void sound(ServerLevel level, SuitShellEntity shell, SoundEvent sound, float pitch) {
        level.playSound(null, shell.getX(), shell.getEyeY(), shell.getZ(), sound, SoundSource.NEUTRAL, 0.8F, pitch);
    }
}

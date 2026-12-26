package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import com.starksolution.ability.Shockwave;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

public final class ManeuverAbility extends Ability {
    private static final String ROLL_LEFT = "starkarmory.roll_left";
    private static final int DIVE_TICKS = 100;
    private static final int EVADE_TICKS = 12;
    private final ManeuverAbility.Kind kind;

    public ManeuverAbility(ManeuverAbility.Kind kind, int energy, int cooldown) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(energy).cooldown(cooldown));
        this.kind = kind;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        return switch (this.kind) {
            case POWER_DIVE -> this.dive(ctx);
            case BARREL_ROLL -> this.roll(ctx);
            case HYDRAULIC_LEAP -> this.leap(ctx);
            case SONIC_BOOM -> this.boom(ctx);
        };
    }

    private boolean dive(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (!player.onGround() && !player.isInWater()) {
            Vec3 look = player.getLookAngle();
            Vec3 dir = new Vec3(look.x, Math.min(look.y, -0.7), look.z).normalize();
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }

            player.setDeltaMovement(dir.scale(2.4));
            player.hurtMarked = true;
            long now = player.level().getGameTime();
            CompoundTag data = player.getPersistentData();
            data.putLong("starkarmory.dive_until", now + 100L);
            data.putDouble("starkarmory.dive_speed", 0.0);
            safeLanding(player, 120);
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(1.0), player.getZ(), 16, 0.4, 0.4, 0.4, 0.05);
            playSound(player, ModSounds.PIECE_WHOOSH.get(), 1.2F, 0.6F);
            return true;
        } else {
            hudMessage(player, Component.translatable("hud.starkarmory.need_air"), true);
            return false;
        }
    }

    private boolean roll(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        CompoundTag data = player.getPersistentData();
        boolean left = !data.getBoolean("starkarmory.roll_left");
        data.putBoolean("starkarmory.roll_left", left);
        Vec3 side = AbilityTargets.right(player.getYRot()).scale(left ? -1.0 : 1.0);
        Vec3 push = side.scale(1.5).add(0.0, player.onGround() ? 0.35 : 0.1, 0.0);
        player.setDeltaMovement(player.getDeltaMovement().scale(0.3).add(push));
        player.hurtMarked = true;
        data.putLong("starkarmory.evade_until", player.level().getGameTime() + 12L);
        safeLanding(player, 60);
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.5), player.getZ(), 12, 0.3, 0.4, 0.3, 0.04);
        playSound(player, ModSounds.PIECE_WHOOSH.get(), 1.0F, 1.4F);
        return true;
    }

    private boolean leap(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (!player.onGround()) {
            hudMessage(player, Component.translatable("hud.starkarmory.need_ground"), true);
            return false;
        } else {
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0.0, look.z);
            flat = flat.lengthSqr() < 1.0E-4 ? AbilityTargets.forward(player.getYRot()) : flat.normalize();
            player.setDeltaMovement(flat.scale(1.0).add(0.0, 0.95, 0.0));
            player.hurtMarked = true;
            safeLanding(player, 100);
            player.serverLevel().sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.1, player.getZ(), 6, 0.3, 0.05, 0.3, 0.01);
            playSound(player, SoundEvents.PISTON_EXTEND, 0.35F, 0.6F);
            return true;
        }
    }

    private boolean boom(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position().add(0.0, 1.0, 0.0);
        Shockwave.blast(level, player, player, start, 6.0, 8.0F * ctx.damageScale(), 1.6F);
        Shockwave.effects(level, player, start, 6.0, 1.4F, 0.6F);
        level.sendParticles(ParticleTypes.SONIC_BOOM, start.x, start.y, start.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, start.x, start.y, start.z, 40, 1.5, 0.6, 1.5, 0.08);
        playSound(player, SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 1.3F);
        player.setDeltaMovement(player.getLookAngle().scale(3.6));
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        safeLanding(player, 100);
        return true;
    }

    private static void safeLanding(ServerPlayer player, int ticks) {
        player.getPersistentData().putLong("starkarmory.safe_landing", player.level().getGameTime() + ticks);
    }

    public enum Kind {
        POWER_DIVE,
        BARREL_ROLL,
        HYDRAULIC_LEAP,
        SONIC_BOOM;
    }
}

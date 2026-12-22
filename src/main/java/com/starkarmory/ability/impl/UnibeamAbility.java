package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilityFx;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.registry.ModDamageTypes;
import com.starkarmory.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class UnibeamAbility extends Ability {
    private static final int DURATION = 14;
    private static final int HIT_INTERVAL = 2;
    private final float scale;
    private final boolean sneakCone;

    public UnibeamAbility() {
        this(1.0F);
    }

    public UnibeamAbility(float scale) {
        this(scale, false);
    }

    public UnibeamAbility(float scale, boolean sneakCone) {
        super(Ability.Properties.of(AbilitySlot.UNIBEAM, InputType.CHARGE).charge(Math.round(40.0F * scale), 0.25F).pose(ActionPose.UNIBEAM));
        this.scale = scale;
        this.sneakCone = sneakCone;
    }

    @Override
    public int energyCost(float charge) {
        return Math.round((2500.0F + 6500.0F * charge) * this.scale);
    }

    @Override
    public int cooldown(float charge) {
        return Math.round((80.0F + 80.0F * charge) * this.scale);
    }

    @Override
    public void startCharging(ServerPlayer player) {
        playSound(player, ModSounds.REPULSOR_CHARGE.get(), 1.0F, 0.6F);
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (this.sneakCone && player.isShiftKeyDown()) {
            return this.cone(ctx);
        }

        ctx.state().startChannel(this, 14, ctx.charge());
        showFx(player, AbilityFx.UNIBEAM_BEAM, 14, ctx.charge() * this.scale);
        showPose(player, ActionPose.UNIBEAM, 14, false);
        playSound(player, ModSounds.UNIBEAM.get(), 1.5F, 1.1F - 0.2F * ctx.charge());
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick % 2 == 0) {
            ServerPlayer player = ctx.player();
            float charge = ctx.charge();
            Vec3 start = AbilityTargets.chestPos(player);
            Vec3 dir = player.getLookAngle();
            Vec3 end = AbilityTargets.beamEnd(ctx.level(), player, start, dir, AbilityFx.UNIBEAM_BEAM.beamRange());
            DamageSource source = ModDamageTypes.source(ctx.level(), ModDamageTypes.UNIBEAM, player, player);
            float damage = (1.5F + 3.5F * charge) * this.scale * ctx.value(this, "power", 1.0F) * ctx.damageScale() * ctx.unibeamPower();
            double radius = (0.5 + 0.5 * charge) * this.scale * this.scale;

            for (LivingEntity target : AbilityTargets.alongBeam(ctx.level(), player, start, end, radius)) {
                AbilityTargets.hurtRapid(target, source, damage);
                target.push(dir.x * 0.15, 0.05, dir.z * 0.15);
            }
        }
    }

    private boolean cone(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = ctx.charge();
        Vec3 start = AbilityTargets.chestPos(player);
        Vec3 look = player.getLookAngle();
        double range = 7.0F + 3.0F * charge;
        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.UNIBEAM, player, player);
        float damage = (4.0F + 8.0F * charge) * this.scale * ctx.damageScale() * ctx.unibeamPower();

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), e -> AbilityTargets.canHarm(player, e))) {
            Vec3 to = target.getBoundingBox().getCenter().subtract(start);
            double distance = to.length();
            if (!(distance > range) && !(distance < 0.001) && !(to.normalize().dot(look) < 0.6)) {
                AbilityTargets.hurt(target, source, damage);
                Vec3 push = to.normalize().scale(2.0 + 2.0 * charge);
                target.push(push.x, 0.4 + 0.3 * charge, push.z);
                target.hurtMarked = true;
            }
        }

        for (int i = 1; i <= 8; i++) {
            Vec3 p = start.add(look.scale(i * range / 8.0));
            double spread = i * range / 8.0 * 0.6;
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 4 + i * 2, spread * 0.5, spread * 0.4, spread * 0.5, 0.02);
        }

        level.sendParticles(ParticleTypes.FLASH, start.x + look.x, start.y + look.y, start.z + look.z, 1, 0.0, 0.0, 0.0, 0.0);
        showPose(player, ActionPose.UNIBEAM, 10, false);
        playSound(player, ModSounds.UNIBEAM.get(), 1.6F, 0.6F);
        return true;
    }
}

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class WristLaserAbility extends Ability {
    private static final int DURATION = 30;
    private static final int HIT_INTERVAL = 3;

    public WristLaserAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(4000).cooldown(160).pose(ActionPose.LASER));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ctx.state().startChannel(this, 30, 1.0F);
        showFx(player, AbilityFx.LASER_BEAM, 30, 1.0F);
        showPose(player, ActionPose.LASER, 30, false);
        playSound(player, ModSounds.LASER.get(), 1.0F, 1.0F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick % 3 == 0) {
            ServerPlayer player = ctx.player();
            Vec3 start = AbilityTargets.handPos(player, true);
            Vec3 end = AbilityTargets.beamEnd(ctx.level(), player, start, player.getLookAngle(), AbilityFx.LASER_BEAM.beamRange());
            DamageSource source = ModDamageTypes.source(ctx.level(), ModDamageTypes.LASER, player, player);
            float damage = 2.5F * ctx.damageScale();

            for (LivingEntity target : AbilityTargets.alongBeam(ctx.level(), player, start, end, 0.2)) {
                AbilityTargets.hurtRapid(target, source, damage);
                target.setSecondsOnFire(2);
            }
        }
    }
}

package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityFx;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.Hands;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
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
    @Nullable
    public Component obstacle(Player player) {
        return Hands.busy(player, true);
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        int length = ctx.ticks(this, "duration", 30);
        ctx.state().startChannel(this, length, 1.0F);
        // The strength of a laser tells the clients its reach.
        showFx(player, AbilityFx.LASER_BEAM, length, (float)(range(ctx) / AbilityFx.LASER_BEAM.beamRange()));
        showPose(player, ActionPose.LASER, length, false);
        playSound(player, ModSounds.LASER.get(), 1.0F, 1.0F);
        return true;
    }

    private double range(AbilityContext ctx) {
        return ctx.value(this, "range", (float)AbilityFx.LASER_BEAM.beamRange());
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick % 5 == 0) {
            ServerPlayer player = ctx.player();
            Vec3 start = AbilityTargets.handPos(player, true);
            Vec3 end = AbilityTargets.beamEnd(ctx.level(), player, start, player.getLookAngle(), range(ctx));
            DamageSource source = ModDamageTypes.source(ctx.level(), ModDamageTypes.LASER, player, player);
            float damage = ctx.damage(this, 10.0F) / 4.0F;

            for (LivingEntity target : AbilityTargets.alongBeam(ctx.level(), player, start, end, 0.2)) {
                AbilityTargets.hurtRapid(target, source, damage);
                target.setSecondsOnFire(2);
            }
        }
    }
}

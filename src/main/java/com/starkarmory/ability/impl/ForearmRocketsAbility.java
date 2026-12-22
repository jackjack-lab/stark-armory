package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.ability.ActionPose;
import com.starkarmory.ability.InputType;
import com.starkarmory.entity.MicroMissileEntity;
import com.starkarmory.registry.ModSounds;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class ForearmRocketsAbility extends Ability {
    private static final int COUNT = 2;
    private static final double RANGE = 64.0;

    public ForearmRocketsAbility() {
        super(Ability.Properties.of(AbilitySlot.MISSILES, InputType.TAP).energy(3000).cooldown(70).pose(ActionPose.REPULSOR_LEFT));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        List<LivingEntity> targets = AbilityTargets.lockedTargets(player, ctx.targets(), 2, 64.0);
        Vec3 look = player.getLookAngle();
        Vec3 aim = player.getEyePosition().add(look.scale(48.0));
        Vec3 right = AbilityTargets.right(player.getYRot());
        Vec3 wrist = AbilityTargets.handPos(player, true);

        int count = Math.round(ctx.value(this, "count", 2.0F));
        float damage = ctx.damage(this, 8.0F);

        for (int i = 0; i < count; i++) {
            Vec3 from = wrist.add(right.scale(i * 0.12)).add(0.0, i * 0.1, 0.0);
            LivingEntity target = targets.isEmpty() ? null : targets.get(i % targets.size());
            ctx.level()
                .addFreshEntity(
                    MicroMissileEntity.create(ctx.level(), player, from, look.scale(0.9), target, aim, damage, 2.0F)
                        .flight(2, 0.12F, 2.0F, 0.15F)
                );
        }

        playSound(player, ModSounds.MISSILE_LAUNCH.get(), 1.0F, 1.3F);
        showPose(player, ActionPose.REPULSOR_LEFT, 10, false);
        return true;
    }
}

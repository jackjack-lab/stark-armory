package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.entity.MechEntity;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Veronica sends a new arm for one that was shot off. */
public final class SpareArmAbility extends Ability {
    private static final int FALL = 30;

    public SpareArmAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(15000).cooldown(600));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        MechEntity mech = SuitAccess.drivenMech(ctx.player());
        if (mech == null || mech.brokenArm() < 0) {
            hudMessage(ctx.player(), Component.translatable(mech == null ? "hud.starkarmory.mech_only" : "hud.starkarmory.arms_whole"), false);
            return false;
        }

        ctx.state().startChannel(this, FALL + 1, 1.0F);
        playSound(ctx.player(), ModSounds.MISSILE_LAUNCH.get(), 1.2F, 0.6F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        MechEntity mech = SuitAccess.drivenMech(ctx.player());
        int arm = mech == null ? -1 : mech.brokenArm();
        if (arm < 0) {
            return;
        }

        Vec3 shoulder = mech.shoulder(arm == 0);
        Vec3 at = shoulder.add(0.0, (FALL - tick) * 0.8, 0.0);
        ctx.level().sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 6, 0.15, 0.3, 0.15, 0.01);
        ctx.level().sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.6, at.z, 4, 0.15, 0.3, 0.15, 0.01);
        if (tick == FALL) {
            mech.replaceArm(arm);
            ctx.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, shoulder.x, shoulder.y, shoulder.z, 24, 0.3, 0.3, 0.3, 0.2);
            playSound(ctx.player(), ModSounds.METAL_CLANK.get(), 1.4F, 0.6F);
            hudMessage(ctx.player(), Component.translatable("hud.starkarmory.arm_replaced"), false);
        }
    }
}

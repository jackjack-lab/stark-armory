package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.ability.MechRubble;
import com.starksolution.entity.MechEntity;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Pistons in the arms: a burst of punches on whatever stands in front, for a suit or a mech. */
public final class RapidPunchAbility extends Ability {
    private static final int INTERVAL = 4;

    public RapidPunchAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(2000).cooldown(100));
    }

    private int hits(AbilityContext ctx) {
        return Math.max(1, Math.round(ctx.value(this, "hits", 5.0F)));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ctx.state().startChannel(this, (this.hits(ctx) - 1) * INTERVAL + 1, 1.0F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick % INTERVAL != 0) {
            return;
        }

        ServerPlayer player = ctx.player();
        LivingEntity body = MechAttacks.body(player);
        boolean right = tick / INTERVAL % 2 == 0;
        if (body instanceof MechEntity mech) {
            int arm = mech.freeArm(right);
            if (arm < 0) {
                return;
            }

            right = arm == 0;
            mech.triggerAnim("arms", right ? "punch_right" : "punch_left");
        } else {
            showPose(player, right ? ActionPose.REPULSOR_RIGHT : ActionPose.REPULSOR_LEFT, 4, false);
        }

        LivingEntity target = MechAttacks.inFront(player, body, body instanceof MechEntity ? 4.5 : 3.5);
        if (target == null) {
            MechRubble.ahead(player, 6.0, 1.3);
            playSound(player, ModSounds.PIECE_WHOOSH.get(), 0.6F, 1.3F);
            return;
        }

        AbilityTargets.hurtRapid(target, ctx.level().damageSources().playerAttack(player), ctx.damage(this, 6.0F));
        Vec3 at = target.getBoundingBox().getCenter();
        ctx.level().sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0.3);
        playSound(player, ModSounds.HEAVY_PUNCH.get(), 0.9F, 1.15F + 0.05F * (tick / INTERVAL));
        if (tick / INTERVAL == this.hits(ctx) - 1) {
            Vec3 look = player.getLookAngle();
            target.push(look.x * 0.9, 0.3, look.z * 0.9);
            target.hurtMarked = true;
        }
    }
}

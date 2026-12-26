package com.starksolution.ability.impl;

import net.minecraft.network.chat.Component;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GrappleClawsAbility extends Ability {
    private static final double RANGE = 20.0;

    public GrappleClawsAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(1500).cooldown(30).pose(ActionPose.REPULSOR_LEFT));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        Vec3 eye = player.getEyePosition();
        Vec3 end = AbilityTargets.beamEnd(ctx.level(), player, eye, player.getLookAngle(), ctx.value(this, "range", (float)RANGE));
        Entity caught = AbilityTargets.alongBeam(ctx.level(), player, eye, end, 0.6)
            .stream()
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
            .map(Entity.class::cast)
            .orElse(null);
        if (caught == null) {
            caught = ctx.level()
                .getEntitiesOfClass(
                    ItemEntity.class, new AABB(eye, end).inflate(1.0), item -> new AABB(item.blockPosition()).inflate(0.8).clip(eye, end).isPresent()
                )
                .stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .orElse(null);
        }

        Vec3 hand = AbilityTargets.handPos(player, true);
        Vec3 tip = caught == null ? end : caught.position();

        for (double d = 0.0; d < 1.0; d += 0.05) {
            Vec3 p = hand.lerp(tip, d);
            ctx.level().sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }

        showPose(player, ActionPose.REPULSOR_LEFT, 10, false);
        playSound(player, ModSounds.GRAPPLE.get(), 1.0F, 1.0F);
        if (caught == null) {
            // Nothing alive on the line: with the claws in a wall the suit pulls itself there.
            Vec3 way = end.subtract(player.getEyePosition());
            boolean wall = way.length() < ctx.value(this, "range", (float)RANGE) - 0.05;
            if (wall && way.length() > 1.5) {
                player.setDeltaMovement(way.normalize().scale(Math.min(2.6, 0.5 + way.length() * 0.17)).add(0.0, 0.25, 0.0));
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
                player.getPersistentData().putLong(MobilityAbility.SAFE_LANDING, player.level().getGameTime() + 80L);
            } else if (!wall) {
                hudMessage(player, Component.translatable("hud.starkarmory.nothing_to_grab"), false);
            }

            return true;
        }

        Vec3 pull = player.position().subtract(caught.position());
        double distance = pull.length();
        caught.setDeltaMovement(pull.normalize().scale(Math.min(2.4, 0.4 + distance * 0.16)).add(0.0, 0.35, 0.0));
        caught.hurtMarked = true;
        return true;
    }
}

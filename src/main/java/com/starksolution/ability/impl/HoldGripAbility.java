package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModEffects;
import com.starksolution.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The big left hand closes on a creature and keeps it at arm's length. */
public final class HoldGripAbility extends Ability {
    private static final Map<UUID, Integer> HELD = new HashMap<>();

    private final ActionPose hand;
    private final int length;

    public HoldGripAbility() {
        this(ActionPose.REPULSOR_LEFT, 40);
    }

    public HoldGripAbility(ActionPose hand, int length) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(2000).cooldown(160));
        this.hand = hand;
        this.length = length;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        LivingEntity target = MechAttacks.inFront(player, player, 3.5);
        if (target == null || target instanceof Player || !MechAttacks.liftable(target)) {
            hudMessage(player, Component.translatable("hud.starkarmory.nothing_to_grab"), false);
            return false;
        }

        int ticks = ctx.ticks(this, "duration", this.length);
        HELD.put(player.getUUID(), target.getId());
        target.stopRiding();
        target.addEffect(new MobEffectInstance(ModEffects.STUNNED.get(), ticks + 2, 0, false, false), player);
        ctx.state().startChannel(this, ticks, 1.0F);
        showPose(player, this.hand, ticks, false);
        playSound(player, ModSounds.CAPTURE.get(), 1.0F, 1.1F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        Integer id = HELD.get(player.getUUID());
        if (id == null || !(ctx.level().getEntity(id) instanceof LivingEntity target) || !target.isAlive() || target.distanceTo(player) > 8.0F) {
            HELD.remove(player.getUUID());
            return;
        }

        Vec3 ahead = AbilityTargets.forward(player.getYRot()).scale(1.1 + target.getBbWidth() / 2.0F);
        Vec3 spot = player.position().add(ahead);
        Vec3 step = spot.subtract(target.position());
        // Moved, not placed: the grip never pushes anything into a wall.
        target.move(net.minecraft.world.entity.MoverType.SELF, step.lengthSqr() > 1.0 ? step.normalize() : step);
        target.fallDistance = 0.0F;
        target.hurtMarked = true;
        if (tick % 5 == 0) {
            ctx.level().sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 4, 0.3, 0.3, 0.3, 0.05);
        }
    }
}

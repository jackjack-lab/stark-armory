package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.network.ModNetwork;
import com.starksolution.network.PanelBeamsPacket;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Six emitters open on the back. With several targets locked each one takes its own; otherwise all six feed a single beam. */
public final class NanoPanelsAbility extends Ability {
    public static final int EMITTERS = 6;
    private static final int FIRE = 14;
    private static final int BEAM_TICKS = 8;
    private static final Map<ServerPlayer, int[]> LOCKED = new WeakHashMap<>();

    public NanoPanelsAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(9000).cooldown(200));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        LOCKED.put(ctx.player(), ctx.targets());
        ctx.state().startChannel(this, FIRE + 1, 1.0F);
        showPose(ctx.player(), ActionPose.PANELS, FIRE + BEAM_TICKS + 8, false);
        playSound(ctx.player(), ModSounds.NANO_WEAPON.get(), 1.0F, 1.1F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick != FIRE) {
            return;
        }

        ServerPlayer player = ctx.player();
        double range = ctx.value(this, "range", 40.0F);
        int[] ids = LOCKED.remove(player);
        List<LivingEntity> targets = ids == null ? List.of() : AbilityTargets.lockedTargets(player, ids, EMITTERS, range);
        DamageSource source = ModDamageTypes.source(ctx.level(), ModDamageTypes.UNIBEAM, player, player);
        List<Integer> struck = new ArrayList<>();
        if (targets.size() > 1) {
            for (int i = 0; i < EMITTERS; i++) {
                LivingEntity target = targets.get(i % targets.size());
                struck.add(target.getId());
                AbilityTargets.hurtRapid(target, source, ctx.damage(this, 6.0F));
            }
        } else {
            Vec3 eye = player.getEyePosition();
            Vec3 way = targets.isEmpty() ? player.getLookAngle() : targets.get(0).getBoundingBox().getCenter().subtract(eye).normalize();
            Vec3 end = AbilityTargets.beamEnd(ctx.level(), player, eye, way, range);
            for (LivingEntity target : AbilityTargets.alongBeam(ctx.level(), player, eye, end, 0.4)) {
                AbilityTargets.hurtRapid(target, source, ctx.damage(this, "focused", 30.0F));
            }

            targets.stream().map(Entity::getId).forEach(struck::add);
        }

        ModNetwork.sendToTrackingAndSelf(player, new PanelBeamsPacket(player.getId(), struck.stream().mapToInt(i -> i).toArray(), BEAM_TICKS, (float)range));
        playSound(player, ModSounds.UNIBEAM.get(), 1.2F, targets.size() > 1 ? 1.5F : 1.0F);
    }
}

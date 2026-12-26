package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import com.starksolution.entity.MicroMissileEntity;
import com.starksolution.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

public final class MicroMissilesAbility extends Ability {
    private static final double RANGE = 64.0;
    private static final int FAN = 14;
    private static final double AUTO_RANGE = 32.0;
    private final int count;
    private final boolean seekers;
    private final boolean piercing;

    public MicroMissilesAbility() {
        this(6, false, 6000, 140);
    }

    public MicroMissilesAbility(int count, boolean seekers, int energy, int cooldown) {
        this(AbilitySlot.MISSILES, count, seekers, energy, cooldown, false);
    }

    public MicroMissilesAbility(AbilitySlot slot, int count, boolean seekers, int energy, int cooldown, boolean piercing) {
        super(Ability.Properties.of(slot, InputType.TAP).energy(energy).cooldown(cooldown));
        this.count = count;
        this.seekers = seekers;
        this.piercing = piercing;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        int count = Math.round(ctx.value(this, "count", this.count));
        float damage = ctx.damage(this, this.piercing ? 7.0F : 6.0F);
        List<LivingEntity> targets = new ArrayList<>(AbilityTargets.lockedTargets(player, ctx.targets(), count, 64.0));
        if (targets.isEmpty() && (this.seekers || ctx.value(this, "seekers", 0.0F) > 0.0F)) {
            targets.addAll(this.nearestHostiles(player));
        }

        Vec3 look = player.getLookAngle();
        Vec3 aim = player.getEyePosition().add(look.scale(48.0));
        Vec3 right = AbilityTargets.right(player.getYRot());
        Vec3 shoulders = player.position().add(0.0, player.getBbHeight() * 0.92, 0.0).subtract(AbilityTargets.forward(player.yBodyRot).scale(0.1));

        for (int i = 0; i < count; i++) {
            double side = i % 2 == 0 ? -1 : 1;
            double spread = 0.15 + 0.1 * (i / 2 % 4);
            Vec3 from = shoulders.add(right.scale(side * 0.35));
            Vec3 launch = new Vec3(0.0, 0.55, 0.0).add(right.scale(side * spread)).add(look.scale(0.25));
            if (count >= FAN) {
                double open = 2.0 * i / (count - 1) - 1.0;
                from = shoulders.add(right.scale(open * 0.45));
                launch = new Vec3(0.0, 0.5 - 0.2 * Math.abs(open), 0.0).add(right.scale(open * 0.8)).add(look.scale(0.35));
            }

            LivingEntity target = targets.isEmpty() ? null : targets.get(i % targets.size());
            MicroMissileEntity missile = MicroMissileEntity.create(
                ctx.level(), player, from, launch, target, aim, damage, this.piercing ? 1.0F : 1.6F
            );
            if (this.piercing) {
                missile.piercing();
            }

            ctx.level().addFreshEntity(missile);
        }

        playSound(player, this.count <= 2 ? ModSounds.TORPEDO.get() : ModSounds.MISSILE_LAUNCH.get(), 1.0F, 1.0F);
        return true;
    }

    private List<LivingEntity> nearestHostiles(ServerPlayer player) {
        return player.serverLevel()
            .getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(32.0),
                e -> e instanceof Enemy && AbilityTargets.canHarm(player, e) && player.hasLineOfSight(e)
            )
            .stream()
            .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
            .limit(this.count)
            .toList();
    }
}

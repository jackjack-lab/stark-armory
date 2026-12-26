package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A short run of a measured length; the armed kinds hit whatever they pass, once each. */
public final class DashStrikeAbility extends Ability {
    private static final Map<UUID, Run> RUNS = new HashMap<>();
    private final Kind kind;

    public DashStrikeAbility(Kind kind, int energy, int cooldown) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(energy).cooldown(cooldown));
        this.kind = kind;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        Vec3 dir = player.getAbilities().flying && this.kind != Kind.CHARGE ? look : flat.lengthSqr() < 1.0E-4 ? AbilityTargets.forward(player.getYRot()) : flat.normalize();
        RUNS.put(player.getUUID(), new Run(dir, new HashSet<>()));
        ctx.state().startChannel(this, this.kind.ticks + 1, 1.0F);
        player.getPersistentData().putLong(MobilityAbility.SAFE_LANDING, player.level().getGameTime() + 60L);
        playSound(player, this.kind == Kind.CHARGE ? ModSounds.BOOST_RUN.get() : ModSounds.DASH_BURST.get(), 1.0F, this.kind == Kind.CHARGE ? 0.7F : 1.1F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        ServerPlayer player = ctx.player();
        Run run = RUNS.get(player.getUUID());
        if (run == null) {
            return;
        }

        double speed = ctx.value(this, "distance", this.kind.distance) / this.kind.ticks;
        boolean last = tick >= this.kind.ticks;
        player.setDeltaMovement(run.dir.scale(last ? 0.15 : speed));
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        ServerLevel level = ctx.level();
        level.sendParticles(this.kind == Kind.CHARGE ? ParticleTypes.CLOUD : ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(0.4), player.getZ(), 6, 0.3, 0.4, 0.3, 0.03);
        if (this.kind.damage > 0.0F) {
            for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().expandTowards(run.dir.scale(1.5)).inflate(this.kind == Kind.CHARGE ? 0.9 : 0.6),
                e -> AbilityTargets.canHarm(player, e) && !run.hit.contains(e.getId())
            )) {
                run.hit.add(target.getId());
                this.strike(ctx, run, target);
            }
        }

        if (last) {
            RUNS.remove(player.getUUID());
        }
    }

    private void strike(AbilityContext ctx, Run run, LivingEntity target) {
        ServerPlayer player = ctx.player();
        AbilityTargets.hurtRapid(target, ctx.level().damageSources().playerAttack(player), ctx.damage(this, this.kind.damage));
        Vec3 center = target.getBoundingBox().getCenter();
        if (this.kind == Kind.CHARGE) {
            Vec3 side = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            Vec3 push = run.dir.add(side.lengthSqr() < 1.0E-4 ? Vec3.ZERO : side.normalize().scale(0.6)).normalize().scale(1.4);
            target.push(push.x, 0.5, push.z);
            target.hurtMarked = true;
            ctx.level().sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
            playSound(player, ModSounds.HEAVY_PUNCH.get(), 1.1F, 0.8F);
        } else {
            ctx.level().sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 2, 0.3, 0.3, 0.3, 0.0);
            playSound(player, ModSounds.CLAW_SLASH.get(), 1.0F, 1.0F);
        }
    }

    /** With a "charges" value the dashes are stored and come back one at a time, every "recharge" seconds. */
    @Override
    public int cooldownAfter(AbilityContext ctx) {
        int charges = Math.round(ctx.value(this, "charges", 0.0F));
        if (charges <= 1) {
            return super.cooldownAfter(ctx);
        }

        int recharge = ctx.ticks(this, "recharge", 80);
        long now = ctx.level().getGameTime();
        long full = Math.max(now, ctx.state().fullAt(this)) + recharge;
        ctx.state().setFullAt(this, full);
        int left = charges - (int)((full - now + recharge - 1) / recharge);
        hudMessage(ctx.player(), Component.translatable("hud.starkarmory.charges_left", this.displayName(), left, charges), false);
        return left > 0 ? this.kind.ticks + 2 : (int)(full - now - (long)(charges - 1) * recharge);
    }

    public enum Kind {
        DASH(5, 8.0F, 0.0F),
        CLAWS(6, 8.0F, 12.0F),
        CHARGE(12, 12.0F, 14.0F);

        private final int ticks;
        private final float distance;
        private final float damage;

        Kind(int ticks, float distance, float damage) {
            this.ticks = ticks;
            this.distance = distance;
            this.damage = damage;
        }
    }

    private record Run(Vec3 dir, Set<Integer> hit) {
    }
}

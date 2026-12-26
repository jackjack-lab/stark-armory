package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class VolleyAbility extends Ability {
    private final VolleyAbility.Muzzle muzzle;
    private final int shots;
    private final int interval;
    private final float size;
    private final float damage;
    private final double speed;
    private final float blast;
    private final double spread;

    private VolleyAbility(VolleyAbility.Builder b) {
        super(
            Ability.Properties.of(b.slot, InputType.TAP)
                .energy(b.energy)
                .cooldown(b.cooldown)
                .pose(b.muzzle == VolleyAbility.Muzzle.CHEST ? ActionPose.UNIBEAM : ActionPose.CANNON)
        );
        this.muzzle = b.muzzle;
        this.shots = b.shots;
        this.interval = b.interval;
        this.size = b.size;
        this.damage = b.damage;
        this.speed = b.speed;
        this.blast = b.blast;
        this.spread = b.spread;
    }

    public static VolleyAbility.Builder builder(AbilitySlot slot, VolleyAbility.Muzzle muzzle) {
        return new VolleyAbility.Builder(slot, muzzle);
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        int length = (this.shots - 1) * this.interval + 1;
        ctx.state().startChannel(this, length, 1.0F);
        showPose(ctx.player(), this.muzzle == VolleyAbility.Muzzle.CHEST ? ActionPose.UNIBEAM : ActionPose.CANNON, length + 4, false);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick % this.interval == 0 && tick / this.interval < this.shots) {
            ServerPlayer player = ctx.player();
            Vec3 look = player.getLookAngle();

            Vec3 from = switch (this.muzzle) {
                case HAND -> AbilityTargets.handPos(player, false);
                case CHEST -> AbilityTargets.chestPos(player);
                case SHOULDER -> player.position()
                    .add(0.0, player.getBbHeight() * 0.95, 0.0)
                    .add(AbilityTargets.right(player.getYRot()).scale(-0.45))
                    .add(look.scale(0.4));
            };
            RandomSource random = ctx.level().random;
            Vec3 dir = look.add(random.nextGaussian() * this.spread, random.nextGaussian() * this.spread, random.nextGaussian() * this.spread).normalize();
            ctx.level()
                .addFreshEntity(
                    RepulsorBlastEntity.create(
                        ctx.level(), player, from, dir.scale(this.speed), this.size, this.damage * ctx.damageScale(), this.blast, ctx.suit().palette().glow()
                    )
                );
            playSound(
                player,
                this.blast > 0.0F ? ModSounds.MISSILE_LAUNCH.get() : ModSounds.REPULSOR_FIRE.get(),
                this.shots > 10 ? 0.5F : 0.9F,
                this.shots > 10 ? 1.8F : 1.2F
            );
        }
    }

    public static final class Builder {
        private final AbilitySlot slot;
        private final VolleyAbility.Muzzle muzzle;
        private int shots = 1;
        private int interval = 1;
        private int energy = 2000;
        private int cooldown = 40;
        private float size = 0.25F;
        private float damage = 5.0F;
        private float blast;
        private double speed = 2.8;
        private double spread;

        private Builder(AbilitySlot slot, VolleyAbility.Muzzle muzzle) {
            this.slot = slot;
            this.muzzle = muzzle;
        }

        public VolleyAbility.Builder shots(int count, int everyTicks) {
            this.shots = count;
            this.interval = Math.max(1, everyTicks);
            return this;
        }

        public VolleyAbility.Builder bolt(float size, float damage, double speed) {
            this.size = size;
            this.damage = damage;
            this.speed = speed;
            return this;
        }

        public VolleyAbility.Builder blast(float radius) {
            this.blast = radius;
            return this;
        }

        public VolleyAbility.Builder spread(double spread) {
            this.spread = spread;
            return this;
        }

        public VolleyAbility.Builder cost(int energy, int cooldown) {
            this.energy = energy;
            this.cooldown = cooldown;
            return this;
        }

        public VolleyAbility build() {
            return new VolleyAbility(this);
        }
    }

    public enum Muzzle {
        HAND,
        CHEST,
        SHOULDER;
    }
}

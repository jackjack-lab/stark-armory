package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModEffects;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitPowers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags.EntityTypes;

public final class AreaPulseAbility extends Ability {
    private static final int NOVA_COLOR = 16722458;
    private final AreaPulseAbility.Kind kind;

    public AreaPulseAbility(AreaPulseAbility.Kind kind, int energy, int cooldown) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(energy).cooldown(cooldown));
        this.kind = kind;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        return switch (this.kind) {
            case GOLDEN_GLARE -> this.glare(ctx);
            case HEAT_VENT -> this.heatVent(ctx);
            case DECONTAMINATE -> this.decontaminate(ctx);
            case ELECTRIC_FIELD -> this.shockField(ctx);
            case ZERO_G -> this.zeroG(ctx);
            case REPULSOR_NOVA -> this.nova(ctx);
        };
    }

    private static List<LivingEntity> hostiles(ServerPlayer player, double radius) {
        return player.serverLevel()
            .getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                e -> e instanceof Enemy && e.isAlive() && AbilityTargets.canHarm(player, e) && e.distanceTo(player) <= radius
            );
    }

    private boolean glare(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        boolean sun = level.isDay() && !level.isRaining() && level.canSeeSky(player.blockPosition().above());
        double range = sun ? 16.0 : 11.0;
        int ticks = sun ? 160 : 100;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        for (LivingEntity target : hostiles(player, range)) {
            Vec3 to = target.getEyePosition().subtract(eye);
            if (!(to.lengthSqr() < 1.0E-4) && !(to.normalize().dot(look) < 0.5) && player.hasLineOfSight(target)) {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, sun ? 2 : 1));
                if (target instanceof Mob mob) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }

                level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getEyeY(), target.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
            }
        }

        for (int i = 1; i <= 6; i++) {
            Vec3 p = eye.add(look.scale(i * range / 6.0));
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 3 + i, i * 0.25, i * 0.2, i * 0.25, 0.01);
        }

        level.sendParticles(ParticleTypes.FLASH, eye.x + look.x, eye.y + look.y, eye.z + look.z, 1, 0.0, 0.0, 0.0, 0.0);
        playSound(player, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.8F);
        return true;
    }

    private boolean heatVent(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float stored = SuitPowers.heat(player) / 200.0F;
        double radius = 5.0;
        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.HEAT, player, player);
        float damage = (4.0F + 10.0F * stored) * ctx.damageScale();

        for (LivingEntity target : level.getEntitiesOfClass(
            LivingEntity.class,
            player.getBoundingBox().inflate(radius),
            e -> e != player && e.isAlive() && AbilityTargets.canHarm(player, e) && e.distanceTo(player) <= radius
        )) {
            AbilityTargets.hurt(target, source, damage);
            target.setSecondsOnFire(4 + Math.round(4.0F * stored));
            target.knockback(0.6, player.getX() - target.getX(), player.getZ() - target.getZ());
        }

        BlockPos center = player.blockPosition();

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 3, 5))) {
            if (!(pos.distSqr(center) > radius * radius) && level.mayInteract(player, pos)) {
                BlockState state = level.getBlockState(pos);
                boolean melts = state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE);
                // Protection mods answer to the break event: a place they guard keeps its snow and ice.
                if (!melts || net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos.immutable()) == -1) {
                    continue;
                }

                if (state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SNOW_BLOCK)) {
                    level.removeBlock(pos, false);
                } else if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
                    level.setBlockAndUpdate(pos, level.dimensionType().ultraWarm() ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState());
                }
            }
        }

        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI * 2.0 / 36.0;

            for (double r = 1.5; r <= radius; r += 1.5) {
                level.sendParticles(
                    ParticleTypes.FLAME,
                    player.getX() + Math.cos(angle) * r,
                    player.getY() + 0.4,
                    player.getZ() + Math.sin(angle) * r,
                    1,
                    0.05,
                    0.1,
                    0.05,
                    0.02
                );
            }
        }

        level.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY(1.0), player.getZ(), 12, 0.4, 0.4, 0.4, 0.1);
        playSound(player, SoundEvents.BLAZE_SHOOT, 1.2F, 0.6F);
        playSound(player, SoundEvents.FIRECHARGE_USE, 1.0F, 0.8F);
        SuitPowers.setHeat(player, 0);
        return true;
    }

    private boolean decontaminate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        double radius = 8.0;
        int cleaned = 0;

        for (LivingEntity ally : level.getEntitiesOfClass(
            LivingEntity.class, player.getBoundingBox().inflate(radius), e -> e.isAlive() && e.distanceTo(player) <= radius && friendly(player, e)
        )) {
            List<MobEffect> harmful = ally.getActiveEffects()
                .stream()
                .map(MobEffectInstance::getEffect)
                .filter(e -> e.getCategory() == MobEffectCategory.HARMFUL && e != ModEffects.PALLADIUM_POISONING.get())
                .toList();
            harmful.forEach(ally::removeEffect);
            boolean burning = ally.isOnFire();
            ally.clearFire();
            ally.setTicksFrozen(0);
            if (!harmful.isEmpty() || burning) {
                cleaned++;
                level.sendParticles(ParticleTypes.CLOUD, ally.getX(), ally.getY(0.6), ally.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
            }
        }

        for (AreaEffectCloud cloud : level.getEntitiesOfClass(AreaEffectCloud.class, player.getBoundingBox().inflate(radius))) {
            level.sendParticles(
                ParticleTypes.CLOUD, cloud.getX(), cloud.getY() + 0.3, cloud.getZ(), 20, cloud.getRadius() * 0.5, 0.2, cloud.getRadius() * 0.5, 0.02
            );
            cloud.discard();
            cleaned++;
        }

        level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY(1.0), player.getZ(), 60, 2.5, 0.8, 2.5, 0.1);
        playSound(player, SoundEvents.FIRE_EXTINGUISH, 1.0F, 1.3F);
        hudMessage(player, Component.translatable("hud.starkarmory.decontaminated", cleaned), false);
        return true;
    }

    private static boolean friendly(ServerPlayer player, Entity entity) {
        return entity == player
            || entity instanceof Player
            || entity instanceof AbstractVillager
            || entity instanceof IronGolem
            || entity instanceof TamableAnimal pet && pet.isOwnedBy(player);
    }

    private boolean shockField(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.ELECTRIC, player, player);
        Vec3 from = AbilityTargets.chestPos(player);

        for (LivingEntity target : hostiles(player, 6.0)) {
            boolean wet = target.isInWaterRainOrBubble();
            AbilityTargets.hurt(target, source, 6.0F * ctx.damageScale() * (wet ? 2.0F : 1.0F));
            if (wet) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            }

            Vec3 to = target.getBoundingBox().getCenter();

            for (int i = 0; i <= 10; i++) {
                Vec3 p = from.lerp(to, i / 10.0);
                double jitter = i != 0 && i != 10 ? 0.25 : 0.0;
                level.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    p.x + (level.random.nextDouble() - 0.5) * jitter,
                    p.y + (level.random.nextDouble() - 0.5) * jitter,
                    p.z + (level.random.nextDouble() - 0.5) * jitter,
                    1,
                    0.0,
                    0.0,
                    0.0,
                    0.0
                );
            }
        }

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, from.x, from.y, from.z, 30, 1.2, 0.8, 1.2, 0.2);
        playSound(player, ModSounds.SPARKS.get(), 1.4F, 0.8F);
        playSound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4F, 1.6F);
        return true;
    }

    private boolean zeroG(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();

        for (LivingEntity target : hostiles(player, 10.0)) {
            if (!target.getType().is(EntityTypes.BOSSES)) {
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 1));
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY(0.5), target.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
            }
        }

        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY(0.5), player.getZ(), 80, 4.0, 1.0, 4.0, 0.05);
        playSound(player, SoundEvents.BEACON_POWER_SELECT, 1.2F, 0.6F);
        return true;
    }

    private boolean nova(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        MechEntity mech = SuitAccess.drivenMech(player);
        Entity body = mech != null ? mech : player;
        Vec3 center = body.position().add(0.0, body.getBbHeight() * 0.6, 0.0);
        double offset = body.getBbWidth() * 0.6 + 0.3;
        float damage = 7.0F * ctx.damageScale();

        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI * 2.0 / 16.0;
            double rise = i < 16 ? 0.05 : (i % 2 == 0 ? 0.45 : -0.3);
            if (i >= 16) {
                angle = (i - 16 + 0.5) * Math.PI * 2.0 / 8.0;
            }

            Vec3 dir = new Vec3(Math.cos(angle), rise, Math.sin(angle)).normalize();
            level.addFreshEntity(RepulsorBlastEntity.create(level, player, center.add(dir.scale(offset)), dir.scale(1.8), 0.3F, damage, 0.8F, 16722458));
        }

        playSound(player, ModSounds.REPULSOR_FIRE.get(), 1.6F, 0.6F);
        playSound(player, ModSounds.REPULSOR_CHARGE.get(), 1.0F, 1.4F);
        return true;
    }

    public enum Kind {
        GOLDEN_GLARE,
        HEAT_VENT,
        DECONTAMINATE,
        ELECTRIC_FIELD,
        ZERO_G,
        REPULSOR_NOVA;
    }
}

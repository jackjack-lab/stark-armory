package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityFx;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.flight.FlightState;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitDefinition;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class UnibeamAbility extends Ability {
    private static final int DURATION = 14;
    private static final int HIT_INTERVAL = 2;
    private static final double CONE = 0.88;
    private final float scale;
    private final boolean cone;

    public UnibeamAbility() {
        this(1.0F);
    }

    public UnibeamAbility(float scale) {
        this(scale, false);
    }

    public UnibeamAbility(float scale, boolean cone) {
        super(Ability.Properties.of(AbilitySlot.UNIBEAM, InputType.CHARGE).charge(cone ? 60 : Math.round(40.0F * scale), 0.25F).pose(ActionPose.UNIBEAM));
        this.scale = scale;
        this.cone = cone;
    }

    @Override
    public int energyCost(float charge) {
        return Math.round((2500.0F + 6500.0F * charge) * this.scale);
    }

    @Override
    public int cooldown(float charge) {
        return Math.round((80.0F + 80.0F * charge) * this.scale);
    }

    @Override
    public void startCharging(ServerPlayer player) {
        playSound(player, ModSounds.REPULSOR_CHARGE.get(), 1.0F, 0.6F);
    }

    /** The hum of the charge ends with the charge, fired or not. */
    @Override
    public void stopCharging(ServerPlayer player) {
        ClientboundStopSoundPacket hush = new ClientboundStopSoundPacket(ModSounds.REPULSOR_CHARGE.getId(), SoundSource.PLAYERS);
        player.connection.send(hush);
        player.serverLevel().getChunkSource().broadcast(player, hush);
    }

    /** Both feet down, or as good as: nothing of the power goes into staying up. */
    private static boolean onFoot(FlightState state) {
        return state == FlightState.NONE || state == FlightState.TOUCHDOWN;
    }

    private static FlightState flight(Player player) {
        return StarkPlayerData.get(player).map(StarkPlayerData::lastFlightState).orElse(FlightState.NONE);
    }

    /** How much thicker the beam is now: on foot all the power goes into it. */
    private static float thickness(Player player) {
        return onFoot(flight(player)) ? CommonConfig.GROUND_BEAM_WIDTH.get().floatValue() : 1.0F;
    }

    /** The body has to be steady: on foot, or still in the air. A model that cannot fly, or a mech, always is. */
    @Override
    @Nullable
    public Component obstacle(Player player) {
        SuitDefinition suit = SuitAccess.active(player);
        boolean flies = suit != null && suit.stats().canFly() && SuitAccess.drivenMech(player) == null;
        FlightState state = flight(player);
        return !flies || onFoot(state) || state == FlightState.HOVER || state == FlightState.LANDING ? null : Component.translatable("hud.starkarmory.ability.needs_hover");
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (this.cone) {
            return this.cone(ctx);
        }

        ctx.state().startChannel(this, 14, ctx.charge());
        showFx(player, AbilityFx.UNIBEAM_BEAM, 14, AbilityFx.beamPower(AbilityFx.beamWidth(ctx.charge() * this.scale) * thickness(player)));
        showPose(player, ActionPose.UNIBEAM, 14, false);
        playSound(player, ModSounds.UNIBEAM.get(), 1.5F, 1.05F - 0.05F * ctx.charge());
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick % 2 == 0) {
            ServerPlayer player = ctx.player();
            float charge = ctx.charge();
            Vec3 start = AbilityTargets.chestPos(player);
            Vec3 dir = player.getLookAngle();
            Vec3 end = AbilityTargets.beamEnd(ctx.level(), player, start, dir, AbilityFx.UNIBEAM_BEAM.beamRange());
            com.starksolution.block.AcheronDoorBlock.blast(ctx.level(), end, 0.4);
            if (com.starksolution.config.CommonConfig.LIGHTS_SHOTS.get()) {
                // A few places along the beam, and where it hits.
                for (int i = 1; i <= 4; i++) {
                    com.starksolution.suit.SuitLights.near(ctx.level(), start.lerp(end, i / 4.0), com.starksolution.suit.SuitLights.SHOT + 2, 4);
                }
            }
            DamageSource source = ModDamageTypes.source(ctx.level(), ModDamageTypes.UNIBEAM, player, player);
            float damage = (1.5F + 3.5F * charge) * this.scale * ctx.value(this, "power", 1.0F) * ctx.damageScale() * ctx.unibeamPower();
            double radius = (0.5 + 0.5 * charge) * this.scale * this.scale * thickness(player);

            for (LivingEntity target : AbilityTargets.alongBeam(ctx.level(), player, start, end, radius)) {
                AbilityTargets.hurtRapid(target, source, damage);
                target.push(dir.x * 0.15, 0.05, dir.z * 0.15);
            }
        }
    }

    private boolean cone(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = ctx.charge();
        Vec3 start = AbilityTargets.chestPos(player);
        Vec3 look = player.getLookAngle();
        double range = ctx.value(this, "range", 20.0F) * (0.5F + 0.5F * charge);
        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.UNIBEAM, player, player);
        float damage = ctx.damage(this, 30.0F) * charge * ctx.unibeamPower();

        for (LivingEntity target : AbilityTargets.inCone(player, start, look, range, CONE)) {
            AbilityTargets.hurt(target, source, damage);
            Vec3 push = target.getBoundingBox().getCenter().subtract(start).normalize().scale(1.0 + charge);
            target.push(push.x, 0.3 + 0.2 * charge, push.z);
            target.hurtMarked = true;
        }

        for (int i = 1; i <= 16; i++) {
            Vec3 p = start.add(look.scale(i * range / 16.0));
            double spread = i * range / 16.0 * 0.45;
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 4 + i * 2, spread * 0.5, spread * 0.4, spread * 0.5, 0.02);
        }

        level.sendParticles(ParticleTypes.FLASH, start.x + look.x, start.y + look.y, start.z + look.z, 1, 0.0, 0.0, 0.0, 0.0);
        showPose(player, ActionPose.UNIBEAM, 10, false);
        playSound(player, ModSounds.UNIBEAM.get(), 1.6F, 0.9F);
        return true;
    }
}

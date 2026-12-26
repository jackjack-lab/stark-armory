package com.starksolution.ability.impl;

import com.starksolution.registry.ModSounds;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class CamouflageAbility extends Ability {
    private final boolean breaksOnAttack;
    private final float dayVisibility;
    private final float nightVisibility;
    private final int upkeep;

    public CamouflageAbility(boolean breaksOnAttack, float dayVisibility, float nightVisibility, int upkeep) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TOGGLE).energy(1500).cooldown(40));
        this.breaksOnAttack = breaksOnAttack;
        this.dayVisibility = dayVisibility;
        this.nightVisibility = nightVisibility;
        this.upkeep = upkeep;
    }

    @Override
    public int upkeep() {
        return this.upkeep;
    }

    public boolean breaksOnAttack() {
        return this.breaksOnAttack;
    }

    /** The night suit only spends its time in the light. */
    @Override
    public boolean timeRuns(ServerPlayer player) {
        return this.breaksOnAttack || !dark(player);
    }

    private static boolean dark(Player player) {
        Level level = player.level();
        return level.isNight() || level.getMaxLocalRawBrightness(player.blockPosition()) < 7;
    }

    public float visibility(Player player) {
        Level level = player.level();
        boolean dark = level.isNight() || level.getMaxLocalRawBrightness(player.blockPosition()) < 7;
        return dark ? this.nightVisibility : this.dayVisibility;
    }

    @Override
    public void onToggle(AbilityContext ctx, boolean on) {
        ServerPlayer player = ctx.player();
        if (on) {
            refresh(player);

            for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0), m -> m.getTarget() == player)) {
                mob.setTarget(null);
            }
        } else {
            player.removeEffect(MobEffects.INVISIBILITY);
        }

        playSound(player, on ? ModSounds.CLOAK.get() : ModSounds.UNCLOAK.get(), 0.8F, 1.0F);
        hudMessage(player, Component.translatable(on ? "hud.starkarmory.ability.on" : "hud.starkarmory.ability.off", this.displayName()), false);
    }

    public static void refresh(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false));
    }
}

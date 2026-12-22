package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.InputType;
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

        playSound(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.7F, on ? 1.4F : 0.8F);
        hudMessage(player, Component.translatable(on ? "hud.starkarmory.ability.on" : "hud.starkarmory.ability.off", this.displayName()), false);
    }

    public static void refresh(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false));
    }
}

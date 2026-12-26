package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Four flying blades circle the suit for a while and cut whatever hostile comes near. */
public final class NanoDronesAbility extends Ability {
    public static final int BLADES = 4;
    public static final double RADIUS = 1.7;
    private static final int INTERVAL = 10;

    public NanoDronesAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TOGGLE).energy(3000).cooldown(20));
    }

    @Override
    public int upkeep() {
        return 8;
    }

    @Override
    public void onToggle(AbilityContext ctx, boolean on) {
        NanoBladesAbility.NanoToggleEffects.play(ctx, this, on, true);
    }

    @Override
    public void toggleTick(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (player.tickCount % INTERVAL != 0) {
            return;
        }

        double reach = RADIUS + ctx.value(this, "reach", 1.3F);
        ctx.level()
            .getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach), e -> threat(player, e) && player.distanceTo(e) - e.getBbWidth() / 2.0F <= reach)
            .stream()
            .sorted(Comparator.comparingDouble(player::distanceToSqr))
            .limit(BLADES)
            .forEach(target -> {
                AbilityTargets.hurtRapid(target, ctx.level().damageSources().playerAttack(player), ctx.damage(this, 4.0F));
                ctx.level().sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY(0.6), target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                playSound(player, ModSounds.CLAW_SLASH.get(), 0.5F, 1.6F);
            });
    }

    /** Cattle and villagers are left alone. */
    private static boolean threat(ServerPlayer player, LivingEntity entity) {
        return AbilityTargets.canHarm(player, entity)
            && (entity instanceof Enemy || entity instanceof Player || entity instanceof Mob mob && mob.getTarget() == player);
    }
}

package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.InputType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.phys.Vec3;

public final class DartGunAbility extends Ability {
    public static final String DART_TAG = "starkarmory.dart";
    private static final int DURATION = 16;
    private static final int INTERVAL = 2;

    public DartGunAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(2500).cooldown(120));
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ctx.state().startChannel(this, 16, 1.0F);
        return true;
    }

    @Override
    public void channelTick(AbilityContext ctx, int tick) {
        if (tick % 2 == 0) {
            ServerPlayer player = ctx.player();
            Vec3 from = player.position()
                .add(0.0, player.getBbHeight() * 0.75, 0.0)
                .add(AbilityTargets.right(player.yBodyRot).scale(0.45))
                .add(AbilityTargets.forward(player.yBodyRot).scale(0.35));
            Arrow dart = new Arrow(ctx.level(), player);
            dart.setPos(from.x, from.y, from.z);
            dart.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 3.2F, 2.5F);
            dart.setBaseDamage(0.9 * ctx.damageScale());
            dart.pickup = Pickup.DISALLOWED;
            dart.addTag("starkarmory.dart");
            ctx.level().addFreshEntity(dart);
            playSound(player, SoundEvents.CROSSBOW_SHOOT, 0.5F, 1.5F + player.getRandom().nextFloat() * 0.3F);
        }
    }
}

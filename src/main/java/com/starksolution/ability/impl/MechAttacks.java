package com.starksolution.ability.impl;

import com.starksolution.ability.AbilityTargets;
import com.starksolution.entity.MechEntity;
import com.starksolution.suit.SuitAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.Tags.EntityTypes;
import org.jetbrains.annotations.Nullable;

final class MechAttacks {
    private static final double CONE = 0.82;

    private MechAttacks() {
    }

    static LivingEntity body(ServerPlayer player) {
        MechEntity mech = SuitAccess.drivenMech(player);
        return mech != null ? mech : player;
    }

    @Nullable
    static LivingEntity inFront(ServerPlayer player, LivingEntity body, double reach) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double far = reach + body.getBbWidth() / 2.0F;
        Vec3 end = eye.add(look.scale(far));
        AABB box = body.getBoundingBox().expandTowards(look.scale(far)).inflate(1.5);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box, e -> e != body && AbilityTargets.canHarm(player, e), far * far);
        if (hit != null && hit.getEntity() instanceof LivingEntity living && visible(player, eye, living)) {
            return living;
        }

        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        Vec3 center = body.position().add(0.0, body.getBbHeight() * 0.6, 0.0);

        for (Entity entity : player.level().getEntities(body, box, e -> AbilityTargets.canHarm(player, e))) {
            Vec3 to = entity.position().add(0.0, entity.getBbHeight() / 2.0F, 0.0).subtract(center);
            double distance = to.length() - entity.getBbWidth() / 2.0F - body.getBbWidth() / 2.0F;
            if (!(distance > reach) && !(distance >= bestDistance) && !(to.normalize().dot(look) < 0.82) && visible(player, eye, entity)) {
                best = (LivingEntity)entity;
                bestDistance = distance;
            }
        }

        return best;
    }

    static boolean liftable(LivingEntity target) {
        return target.getBbWidth() <= 2.0 && target.getBbHeight() <= 3.2 && !target.getType().is(EntityTypes.BOSSES);
    }

    private static boolean visible(ServerPlayer player, Vec3 eye, Entity target) {
        Vec3 aim = target.position().add(0.0, target.getBbHeight() / 2.0F, 0.0);
        return player.level().clip(new ClipContext(eye, aim, Block.COLLIDER, Fluid.NONE, player)).getType() == Type.MISS;
    }
}

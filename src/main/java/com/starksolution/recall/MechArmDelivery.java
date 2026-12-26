package com.starksolution.recall;

import com.starksolution.ability.MechRubble;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The arm a mech fired: out to the target, then back onto the shoulder. */
public final class MechArmDelivery extends Delivery {
    private static final double RANGE = 40.0;
    private static final int OUT_TICKS = 30;
    private static final int GIVE_UP_TICKS = 160;
    private final MechEntity mech;
    private final boolean right;
    private final SuitPieceEntity entity;
    private final Vec3 aim;
    private final Vec3 heading;
    private boolean returning;

    private MechArmDelivery(ServerLevel level, MechEntity mech, boolean right, SuitPieceEntity entity, Vec3 aim) {
        super(level, null);
        this.mech = mech;
        this.right = right;
        this.entity = entity;
        this.aim = aim;
        this.heading = aim.subtract(entity.center()).normalize();
    }

    public static void fire(ServerPlayer owner, MechEntity mech, boolean right, float damage) {
        ServerLevel level = owner.serverLevel();
        Vec3 look = owner.getLookAngle();
        Vec3 from = mech.shoulder(right).add(look.scale(0.8));
        SuitPieceEntity entity = SuitPieceEntity.create(
                level, mech.suit(), right ? SuitPiece.RIGHT_ARM : SuitPiece.LEFT_ARM, from, look.scale(1.4), owner.getYRot()
            )
            .tune(2.0, 0.5, damage)
            .people(owner.getUUID(), owner.getUUID())
            .exact();
        Vec3 aim = owner.getEyePosition().add(look.scale(RANGE));
        entity.plan(aim, owner.getYRot(), false);
        level.addFreshEntity(entity);
        mech.setArmLaunched(right, true);
        level.playSound(null, from.x, from.y, from.z, ModSounds.MISSILE_LAUNCH.get(), SoundSource.PLAYERS, 1.4F, 0.7F);
        DeliveryManager.start(new MechArmDelivery(level, mech, right, entity, aim));
    }

    @Override
    protected void update() {
        if (this.mech.isRemoved() || this.entity.isRemoved() || this.age > GIVE_UP_TICKS) {
            this.finishNow();
            return;
        }

        if (!this.returning) {
            boolean stopped = this.entity.blocked() || this.entity.verticalCollision;
            this.returning = this.entity.hits() > 0 || stopped || this.age > OUT_TICKS;
            if (stopped) {
                MechRubble.shot(this.mech.pilot(), this.entity.center().add(this.heading), 2.4);
            }

            if (this.returning) {
                this.entity.harmless();
            }
        } else {
            Vec3 shoulder = this.mech.shoulder(this.right);
            this.entity.plan(shoulder, this.mech.yBodyRot, false);
            if (this.entity.center().distanceTo(shoulder) < 1.6) {
                this.level.playSound(null, shoulder.x, shoulder.y, shoulder.z, ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 1.2F, 0.7F);
                this.finishNow();
            }
        }
    }

    @Override
    public void finishNow() {
        if (!this.isDone()) {
            this.entity.discard();
            this.mech.setArmLaunched(this.right, false);
            this.finish();
        }
    }

    @Override
    public boolean involves(Entity other) {
        return other == this.mech;
    }
}

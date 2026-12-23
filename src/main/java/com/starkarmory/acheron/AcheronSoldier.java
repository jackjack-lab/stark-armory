package com.starkarmory.acheron;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Armoured infantry: a cannon at a distance, the plate on the left arm up close. */
public class AcheronSoldier extends AcheronMob implements RangedAttackMob {
    private static final double REACH = 2.6;
    private int swing;

    public AcheronSoldier(EntityType<? extends AcheronSoldier> type, Level level) {
        super(type, level);
    }

    @Override
    public AcheronKind kind() {
        return AcheronKind.SOLDIER;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 35, 55, 15.0F));
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.9));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.seekPlayers();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = this.getTarget();
        this.stance(target == null ? REST : AIM);
        if (this.swing > 0) {
            this.swing--;
        } else if (target != null && this.distanceToSqr(target) < REACH * REACH && this.hasLineOfSight(target)) {
            this.swing = 25;
            this.swing(InteractionHand.OFF_HAND);
            this.strike(target, this.damageSources().mobAttack(this), 5.0F);
            target.knockback(0.7, this.getX() - target.getX(), this.getZ() - target.getZ());
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        this.bolt(this.muzzle(), middle(target), 4.0F, 0.28F, 0.05);
    }
}

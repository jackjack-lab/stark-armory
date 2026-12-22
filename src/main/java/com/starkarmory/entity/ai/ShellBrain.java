package com.starkarmory.entity.ai;

import com.starkarmory.ability.Allegiance;
import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.energy.SuitEnergy;
import com.starkarmory.entity.ShellMode;
import com.starkarmory.entity.SuitShellEntity;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.suit.SuitStatsManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ShellBrain {
    private static final int SEARCH_INTERVAL = 10;
    private static final double LEGION_RANGE = 24.0;
    private static final double ORBIT_RADIUS = 7.0;
    private static final double ORBIT_HEIGHT = 3.0;
    private static final int HOVER_BILLING = 20;
    private static final int RESERVE = 1000;
    private final SuitShellEntity shell;
    @Nullable
    private LivingEntity target;
    private int search;
    private int basicCooldown;
    private int signatureCooldown;
    private float orbit;

    public ShellBrain(SuitShellEntity shell) {
        this.shell = shell;
        this.orbit = shell.getRandom().nextFloat() * 360.0F;
        this.signatureCooldown = 20 + shell.getRandom().nextInt(40);
    }

    public void tick(ServerLevel level) {
        SuitDefinition suit = this.shell.suit();
        if (suit != null) {
            Player owner = this.shell.ownerNearby(level);
            if (this.shell.mode() == ShellMode.LEGION && owner == null) {
                this.shell.guard(this.shell.position());
            }

            boolean legion = this.shell.mode() == ShellMode.LEGION;
            Vec3 anchor = legion && owner != null ? owner.position() : this.shell.guardPoint();
            double range = legion ? 24.0 : CommonConfig.SENTRY_RANGE.get().intValue();
            if (--this.search <= 0 || !this.stillValid(anchor, range)) {
                this.target = this.findTarget(level, anchor, range, owner);
                this.search = 10;
            }

            this.basicCooldown--;
            this.signatureCooldown--;
            boolean flies = !suit.mech() && this.powered();
            if (this.shell.isNoGravity() && this.shell.tickCount % 20 == 0) {
                ShellAttacks.spend(this.shell, SuitStatsManager.get(suit).hoverCost() * 20);
            }

            if (!flies && this.shell.isNoGravity()) {
                this.shell.setNoGravity(false);
            }

            if (suit.mech() || this.powered()) {
                if (this.target != null) {
                    this.engage(level, suit, flies);
                } else {
                    this.idle(anchor, legion ? owner : null, flies);
                }
            }
        }
    }

    private boolean powered() {
        return SuitEnergy.get(this.shell.items().get(SuitRack.index(EquipmentSlot.CHEST))) > 1000;
    }

    private boolean stillValid(Vec3 anchor, double range) {
        return this.target != null
            && this.target.isAlive()
            && this.target.level() == this.shell.level()
            && this.target.distanceToSqr(anchor) < (range + 8.0) * (range + 8.0)
            && !Allegiance.allies(this.shell, this.target);
    }

    @Nullable
    private LivingEntity findTarget(ServerLevel level, Vec3 anchor, double range, @Nullable Player owner) {
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        AABB box = new AABB(anchor, anchor).inflate(range);

        for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && !(m instanceof SuitShellEntity))) {
            boolean threat = mob.getTarget() != null && Allegiance.allies(this.shell, mob.getTarget());
            if ((threat || hostile(mob)) && !Allegiance.allies(this.shell, mob) && this.shell.hasLineOfSight(mob)) {
                double score = mob.distanceToSqr(anchor) + (threat ? 0 : 400);
                if (score < bestScore) {
                    best = mob;
                    bestScore = score;
                }
            }
        }

        return owner != null
                && owner.getLastHurtByMob() instanceof Mob mob
                && mob.isAlive()
                && owner.tickCount - owner.getLastHurtByMobTimestamp() < 100
                && mob.distanceToSqr(anchor) < range * range
                && !Allegiance.allies(this.shell, mob)
            ? mob
            : best;
    }

    private static boolean hostile(Mob mob) {
        return !(mob instanceof Enemy) ? false : !(mob instanceof NeutralMob neutral && !neutral.isAngry());
    }

    private void engage(ServerLevel level, SuitDefinition suit, boolean flies) {
        LivingEntity foe = this.target;
        if (foe != null) {
            ShellWeapon weapon = ShellWeapon.of(suit);
            Vec3 aim = ShellAttacks.aimPoint(foe);
            if (!flies) {
                this.shell.getNavigation().moveTo(foe, 1.0);
                this.shell.getLookControl().setLookAt(foe, 30.0F, 30.0F);
                if (this.basicCooldown <= 0 && ShellAttacks.signature(level, this.shell, foe, ShellWeapon.MELEE)) {
                    this.basicCooldown = 22;
                }
            } else {
                this.shell.setNoGravity(true);
                boolean sees = this.shell.hasLineOfSight(foe);
                if (weapon == ShellWeapon.MELEE) {
                    this.shell.steerTo(aim, 1.3);
                    if (this.basicCooldown <= 0 && ShellAttacks.signature(level, this.shell, foe, weapon)) {
                        this.basicCooldown = weapon.cooldown;
                    } else if (this.signatureCooldown <= 0 && sees && this.shell.distanceToSqr(foe) > 36.0 && ShellAttacks.repulsor(level, this.shell, foe)) {
                        this.signatureCooldown = 30;
                    }
                } else {
                    this.orbit = (this.orbit + 2.5F) % 360.0F;
                    double angle = this.orbit * (float) (Math.PI / 180.0);
                    Vec3 goal = foe.position().add(Math.cos(angle) * 7.0, 3.0 + this.shell.getBbHeight() / 2.0F, Math.sin(angle) * 7.0);
                    this.shell.steerTo(goal, 0.8);
                    if (sees && this.basicCooldown <= 0 && ShellAttacks.repulsor(level, this.shell, foe)) {
                        this.basicCooldown = 18 + this.shell.getRandom().nextInt(8);
                    }

                    if (sees && this.signatureCooldown <= 0 && ShellAttacks.signature(level, this.shell, foe, weapon)) {
                        this.signatureCooldown = weapon.cooldown + this.shell.getRandom().nextInt(20);
                    }
                }

                this.shell.face(aim);
            }
        }
    }

    private void idle(Vec3 anchor, @Nullable Player owner, boolean flies) {
        if (!flies) {
            if (owner != null) {
                if (this.shell.distanceToSqr(owner) > 25.0) {
                    this.shell.getNavigation().moveTo(owner, 1.0);
                } else {
                    this.shell.getNavigation().stop();
                }
            } else if (this.shell.position().distanceToSqr(anchor) > 4.0) {
                this.shell.getNavigation().moveTo(anchor.x, anchor.y, anchor.z, 1.0);
            }
        } else if (owner != null) {
            this.followInFormation(owner);
        } else {
            double distance = this.shell.position().distanceTo(anchor);
            if (!this.shell.isNoGravity()) {
                if (distance > 2.0) {
                    this.shell.setNoGravity(true);
                }
            } else if (distance < 0.6) {
                this.shell.setNoGravity(false);
                this.shell.setDeltaMovement(Vec3.ZERO);
            } else {
                this.shell.steerTo(anchor.add(0.0, this.shell.getBbHeight() / 2.0F, 0.0), Mth.clamp(distance * 0.2, 0.2, 1.2));
            }
        }
    }

    private void followInFormation(Player owner) {
        this.shell.setNoGravity(true);
        int slot = Math.floorMod(this.shell.getUUID().hashCode(), 12);
        double side = (slot % 2 == 0 ? 1 : -1) * (1.6 + slot / 2 * 1.4);
        double back = 2.0 + slot / 2 * 1.2;
        double height = 1.8 + slot % 3 * 0.6;
        double yaw = owner.getYRot() * (float) (Math.PI / 180.0);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
        Vec3 goal = owner.position().add(right.scale(side)).subtract(forward.scale(back)).add(0.0, height + this.shell.getBbHeight() / 2.0F, 0.0);
        double distance = this.shell.position().add(0.0, this.shell.getBbHeight() / 2.0F, 0.0).distanceTo(goal);
        double speed = distance > 24.0 ? 2.4 : (distance > 8.0 ? 1.4 : Math.max(0.2, distance * 0.25));
        this.shell.steerTo(goal, speed);
        if (distance < 2.5) {
            this.shell.face(owner.getEyePosition().add(forward.scale(12.0)));
        }
    }
}

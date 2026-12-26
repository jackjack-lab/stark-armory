package com.starksolution.acheron;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** What a guard does with its legs while it has nobody to shoot at. */
final class Rounds {
    private Rounds() {
    }

    /** Goes where an enemy was last seen, looks around, and gives up. */
    static final class Search extends Goal {
        private static final int WALK = 260;
        private static final int LOOK = 80;
        private final AcheronMob mob;
        private int walking;
        private int looking;

        Search(AcheronMob mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.mob.getTarget() == null && this.mob.lastSeen() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.walking = WALK;
            this.looking = LOOK;
        }

        @Override
        public void tick() {
            Vec3 at = this.mob.lastSeen();
            if (at == null) {
                return;
            }

            if (this.mob.position().distanceToSqr(at) > 6.0 && --this.walking > 0) {
                if (this.walking % 15 == 0) {
                    this.mob.getNavigation().moveTo(at.x, at.y, at.z, 1.0);
                }
            } else {
                this.mob.getNavigation().stop();
                double turn = this.mob.getId() + this.looking * 0.08;
                this.mob.getLookControl().setLookAt(this.mob.getX() + Math.cos(turn) * 6.0, this.mob.getEyeY(), this.mob.getZ() + Math.sin(turn) * 6.0);
                if (--this.looking <= 0) {
                    this.mob.forget();
                }
            }
        }

        @Override
        public void stop() {
            this.mob.getNavigation().stop();
        }
    }

    /** From one point of its round to the next with a pause at each; without a round, back to its post. */
    static final class Walk extends Goal {
        private static final double NEAR = 3.0;
        private static final double STRAYED = 36.0;
        private static final int PATIENCE = 300;
        private final AcheronMob mob;
        private int leg;
        private int pause;
        private int left;

        Walk(AcheronMob mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean free() {
            return this.mob.getTarget() == null && this.mob.lastSeen() == null;
        }

        private BlockPos next() {
            List<BlockPos> round = this.mob.round();
            return round.isEmpty() ? this.mob.post() : round.get(this.leg % round.size());
        }

        @Override
        public boolean canUse() {
            if (!this.free() || --this.pause > 0) {
                return false;
            }

            return !this.mob.round().isEmpty() || this.mob.blockPosition().distSqr(this.mob.post()) > STRAYED;
        }

        @Override
        public boolean canContinueToUse() {
            return this.free() && this.left > 0 && this.mob.position().distanceToSqr(Vec3.atBottomCenterOf(this.next())) > NEAR;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.left = PATIENCE;
        }

        @Override
        public void tick() {
            if (this.left-- % 20 == 0) {
                Vec3 at = Vec3.atBottomCenterOf(this.next());
                this.mob.getNavigation().moveTo(at.x, at.y, at.z, 0.7);
            }
        }

        @Override
        public void stop() {
            this.mob.getNavigation().stop();
            if (this.free()) {
                this.leg++;
                this.pause = 15 + this.mob.getRandom().nextInt(25);
            }
        }
    }
}

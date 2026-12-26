package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityManager;
import com.starksolution.ability.ModAbilities;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.flight.FlightServer;
import com.starksolution.flight.SuitMotionState;
import com.starksolution.recall.SuitPiece;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class LegionTests {
    /** An owner moved by hand and suits that really live in the level. */
    private static final class Squad {
        final GameTestHelper helper;
        final ServerPlayer owner;
        final StarkPlayerData data;
        final List<SuitShellEntity> suits = new ArrayList<>();
        final Vec3 origin;
        int tick;

        Squad(GameTestHelper helper, double height, int count, double above) {
            this.helper = helper;
            this.origin = helper.absoluteVec(new Vec3(2.5, height, 2.5));
            TestSuits.keepLoaded(helper, this.origin);
            this.owner = TestSuits.player(helper);
            TestSuits.wear(this.owner, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
            this.data = StarkPlayerData.get(this.owner).orElseThrow(() -> new IllegalStateException("no data"));
            this.owner.setPos(this.origin);

            for (int i = 0; i < count; i++) {
                Vec3 at = this.origin.add(i % 4 * 3 - 4.5, above, -4.0 - i / 4 * 3);
                SuitShellEntity suit = SuitShellEntity.create(
                    helper.getLevel(), TestSuits.suit("mark_3"), TestSuits.items(TestSuits.suit("mark_3")), at, 0.0F, null, this.owner.getUUID()
                );
                helper.getLevel().addFreshEntity(suit);
                suit.follow(i);
                this.suits.add(suit);
            }
        }

        /** Runs once the area ticks; the body gets the tick number, from 1. */
        void run(IntConsumer body) {
            this.helper.onEachTick(() -> {
                if (TestSuits.areaTicking(this.helper, this.origin)) {
                    body.accept(++this.tick);
                }
            });
        }

        void step(Vec3 position, boolean flying, boolean onGround) {
            this.owner.setPos(position);
            this.owner.setOnGround(onGround);
            this.owner.getAbilities().flying = flying;
            FlightServer.tick(this.owner, this.data);
            AbilityManager.tick(this.owner, this.data);
        }

        void platform(double height, int radius) {
            BlockPos center = BlockPos.containing(this.origin.x, height, this.origin.z);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, -1, radius))) {
                this.helper.getLevel().setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            }
        }

        double closestPair() {
            double least = Double.MAX_VALUE;
            for (SuitShellEntity a : this.suits) {
                for (SuitShellEntity b : this.suits) {
                    if (a != b) {
                        least = Math.min(least, a.distanceTo(b));
                    }
                }
            }

            return least;
        }

        String describe() {
            StringBuilder text = new StringBuilder();
            for (SuitShellEntity suit : this.suits) {
                text.append(String.format(" [%s %.1f y%+.1f%s]", suit.motion(), suit.distanceTo(this.owner), suit.getY() - this.owner.getY(),
                    suit.onGround() ? " g" : ""));
            }

            return text.toString();
        }

        void finish() {
            this.suits.forEach(SuitShellEntity::discard);
            this.owner.discard();
            this.helper.succeed();
        }
    }

    /** Sixteen suits keep up with a pilot at 1 block per tick, in formation and without touching. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void legionFliesWithOwner(GameTestHelper helper) {
        Squad squad = new Squad(helper, 210.0, 16, 2.0);
        squad.run(t -> {
            // A wide circle: always turning, and never out of the loaded area.
            double angle = Math.min(t, 100) / 25.0;
            Vec3 at = squad.origin.add(Math.sin(angle) * 25.0, 0.0, (1.0 - Math.cos(angle)) * 25.0 - 25.0);
            squad.owner.setYRot((float)-Math.toDegrees(angle) - 90.0F);
            squad.step(at, true, false);
            if (t == 100) {
                for (SuitShellEntity suit : squad.suits) {
                    check(suit.motion().airborne() && suit.distanceTo(squad.owner) < 22.0, "left behind:" + squad.describe());
                }

                check(squad.closestPair() > 0.7, "suits overlap: " + squad.closestPair());
            } else if (t == 170) {
                System.out.printf("LEGION average tick %.1f ms%n", helper.getLevel().getServer().getAverageTickTime());
                for (SuitShellEntity suit : squad.suits) {
                    check(suit.motion() == SuitMotionState.HOVER, "not hovering with the owner:" + squad.describe());
                }

                check(squad.closestPair() > 1.5, "formation too tight: " + squad.closestPair());
                squad.finish();
            }
        });
    }

    /** Owner on the ground: the suits land around, then run along. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void legionLandsAndRuns(GameTestHelper helper) {
        Squad squad = new Squad(helper, 245.0, 6, 9.0);
        squad.platform(squad.origin.y, 24);
        int[] running = new int[1];
        squad.run(t -> {
            double z = t <= 120 ? 0.0 : Math.min(15.0, (t - 120) * 0.28);
            squad.step(squad.origin.add(0.0, 0.0, z), false, true);
            if (t == 120) {
                for (SuitShellEntity suit : squad.suits) {
                    check(suit.onGround() && suit.motion() == SuitMotionState.IDLE, "not standing around the owner:" + squad.describe());
                }
            } else if (t > 120 && t < 175) {
                running[0] += (int)squad.suits.stream().filter(s -> s.motion() == SuitMotionState.RUN && s.onGround()).count();
            } else if (t == 240) {
                check(running[0] > 60, "the suits did not run: " + running[0] + squad.describe());
                for (SuitShellEntity suit : squad.suits) {
                    check(suit.distanceTo(squad.owner) < 9.0 && suit.motion() == SuitMotionState.IDLE, "did not stop:" + squad.describe());
                }

                squad.finish();
            }
        });
    }

    /** One click of the owner is one shot from every suit, spread over a few ticks, at the owner's target. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void legionFiresWithOwner(GameTestHelper helper) {
        Squad squad = new Squad(helper, 285.0, 5, 1.0);
        squad.platform(squad.origin.y, 14);
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        zombie.setNoAi(true);
        zombie.setPos(squad.origin.add(0.0, 0.0, 9.0));
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500.0);
        zombie.setHealth(500.0F);
        int[] energy = new int[5];
        int[] firedAt = new int[5];
        squad.run(t -> {
            squad.owner.setYRot(0.0F);
            squad.owner.setXRot(4.0F);
            squad.step(squad.origin, false, true);
            if (t == 60) {
                helper.getLevel().addFreshEntity(zombie);
                AbilityManager.onInput(squad.owner, ModAbilities.REPULSOR.get().id(), true, AbilityContext.NO_TARGETS);
            } else if (t == 90) {
                for (int i = 0; i < 5; i++) {
                    energy[i] = chestEnergy(squad.suits.get(i));
                }

                check(AbilityManager.fireAimed(squad.owner), "the owner did not fire");
            } else if (t > 90 && t <= 105) {
                for (int i = 0; i < 5; i++) {
                    if (firedAt[i] == 0 && energy[i] - chestEnergy(squad.suits.get(i)) >= 700) {
                        firedAt[i] = t - 90;
                    }
                }
            } else if (t == 120) {
                for (int at : firedAt) {
                    check(at >= 2 && at <= 10, "shots after " + java.util.Arrays.toString(firedAt) + " ticks");
                }

                check(zombie.getHealth() < 500.0F, "nobody hit the target");
                for (SuitShellEntity suit : squad.suits) {
                    check(suit.getHealth() == suit.getMaxHealth(), "a suit was hit by its own side: " + suit.getHealth() + " of " + suit.getMaxHealth() + " " + suit.getLastDamageSource());
                }

                zombie.discard();
                squad.finish();
            }
        });
    }

    private static int chestEnergy(SuitShellEntity suit) {
        return com.starksolution.energy.SuitEnergy.get(
            suit.items().get(com.starksolution.block.entity.SuitRack.index(net.minecraft.world.entity.EquipmentSlot.CHEST))
        );
    }

    /** The owner dives into the ground: the suits nearby follow, each with a weaker slam. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void legionImitatesTheSlam(GameTestHelper helper) {
        Squad squad = new Squad(helper, 340.0, 4, 1.0);
        double ground = squad.origin.y - 18.0;
        squad.platform(ground, 14);
        boolean[] slammed = new boolean[4];
        squad.run(t -> {
            double y = t < 50 ? squad.origin.y : Math.max(ground, squad.origin.y - (t - 49) * 0.9);
            squad.owner.setXRot(t < 50 ? 0.0F : 75.0F);
            boolean landed = y <= ground;
            squad.step(new Vec3(squad.origin.x, y, squad.origin.z), !landed, landed);
            for (int i = 0; i < 4; i++) {
                SuitShellEntity suit = squad.suits.get(i);
                slammed[i] |= suit.motion() == SuitMotionState.SLAM && suit.onGround();
            }

            if (t == 110) {
                for (boolean each : slammed) {
                    check(each, "a suit did not slam:" + squad.describe());
                }

                squad.finish();
            }
        });
    }
}

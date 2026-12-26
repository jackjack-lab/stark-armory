package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.ability.ModAbilities;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.acheron.AcheronScout;
import com.starksolution.acheron.AcheronSoldier;
import com.starksolution.acheron.AcheronTechnician;
import com.starksolution.acheron.AcheronTurret;
import com.starksolution.acheron.base.AcheronBases;
import com.starksolution.acheron.base.BaseBuilder;
import com.starksolution.acheron.base.BaseKind;
import com.starksolution.acheron.base.BaseLook;
import com.starksolution.acheron.base.BasePlan;
import com.starksolution.block.entity.AcheronConsoleBlockEntity;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.registry.ModEntities;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** How the troops of the Consortium see, warn each other, move and shoot. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class AcheronAlertTests {
    private static final float SOUTH = 0.0F;
    private static final float NORTH = 180.0F;

    private static ServerPlayer hero(GameTestHelper helper, Vec3 at) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(at);
        player.setNoGravity(true);
        player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000.0);
        player.setHealth(1000.0F);
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        return player;
    }

    @SuppressWarnings("unchecked")
    private static <T extends AcheronMob> T spawn(ServerLevel level, AcheronKind kind, Vec3 at, float yaw) {
        T mob = (T)ModEntities.acheron(kind).create(level);
        mob.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(mob);
        return mob;
    }

    private static void slab(ServerLevel level, Vec3 center, int x0, int y0, int z0, int x1, int y1, int z1) {
        BlockPos pos = BlockPos.containing(center);
        BlockPos.betweenClosed(pos.offset(x0, y0, z0), pos.offset(x1, y1, z1)).forEach(at -> level.setBlock(at, Blocks.STONE.defaultBlockState(), 2));
    }

    private static void clean(ServerLevel level, Vec3 center, ServerPlayer... players) {
        level.getEntitiesOfClass(AcheronMob.class, new AABB(center, center).inflate(70.0)).forEach(AcheronMob::discard);
        for (ServerPlayer player : players) {
            if (player != null) {
                player.discard();
            }
        }
    }

    /** A stone field of its own; the site starts after its chunks tick. */
    private static GameTestSequence site(GameTestHelper helper, int index, int radius, Consumer<Vec3> start) {
        Vec3 center = TestSuits.remote(helper, index);
        return helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            slab(helper.getLevel(), center, -radius, -1, -radius, radius, -1, radius);
            start.accept(center);
        });
    }

    /** One is hurt: the turret behind a wall and the soldier who looks the other way know it too. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theWholeBaseHearsTheAlarm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 60);
        AcheronMob[] mobs = new AcheronMob[3];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 60, 20, at -> {
            slab(level, at, -4, 0, -10, 4, 3, -10);
            mobs[0] = spawn(level, AcheronKind.SOLDIER, at.add(0.0, 0.0, 4.0), NORTH);
            mobs[1] = spawn(level, AcheronKind.TURRET, at.add(0.0, 0.0, -14.0), NORTH);
            mobs[2] = spawn(level, AcheronKind.SOLDIER, at.add(12.0, 0.0, -14.0), NORTH);
            player[0] = hero(helper, at.add(0.0, 0.0, 16.0));
            for (AcheronMob mob : mobs) {
                check(!mob.alerted() && !mob.notices(player[0]), mob.kind() + " saw somebody behind its back");
            }

            mobs[0].hurt(level.damageSources().playerAttack(player[0]), 1.0F);
        }).thenIdle(10).thenExecute(() -> {
            for (AcheronMob mob : mobs) {
                check(mob.alerted() && mob.getTarget() == player[0], mob.kind() + " knows nothing");
            }

            clean(level, center, player);
        }).thenSucceed();
    }

    /** The console sees every guard of its own base, wherever the plan puts them. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theConsoleCountsEveryGuard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3[] centers = {TestSuits.remote(helper, 61), TestSuits.remote(helper, 62)};
        BaseKind[] kinds = {BaseKind.FACTORY, BaseKind.PLATFORM};
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, centers[0]) && TestSuits.areaTicking(helper, centers[1]), "chunks")).thenExecute(() -> {
            for (int i = 0; i < 2; i++) {
                BlockPos at = BlockPos.containing(centers[i]);
                AcheronBases.build(new BaseBuilder(level, at, null, level.random, kinds[i]), kinds[i], 20);
            }
        }).thenIdle(3).thenExecute(() -> {
            for (int i = 0; i < 2; i++) {
                BlockPos at = BlockPos.containing(centers[i]);
                AcheronConsoleBlockEntity console = (AcheronConsoleBlockEntity)level.getBlockEntity(i == 0 ? at.offset(0, 2, -15) : at.offset(0, 1, -13));
                check(console != null && console.guards() == 10 + i, kinds[i] + ": " + (console == null ? "no console" : console.guards() + " guards"));
                clean(level, centers[i]);
            }
        }).thenSucceed();
    }

    /** Every base has guards on a round, and every point of it is a place to stand. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theRoundsOfTheBasesCanBeWalked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // The first drawings of three of them, then all four as they are built now.
        BaseKind[] kinds = {BaseKind.OUTPOST, BaseKind.FACTORY, BaseKind.PLATFORM, BaseKind.OUTPOST, BaseKind.FACTORY, BaseKind.PLATFORM, BaseKind.STATION};
        Vec3[] centers = new Vec3[kinds.length];
        for (int i = 0; i < kinds.length; i++) {
            centers[i] = TestSuits.remote(helper, i < 3 ? 74 + i : 144 + i);
        }

        helper.startSequence().thenWaitUntil(() -> {
            for (Vec3 center : centers) {
                check(TestSuits.areaTicking(helper, center), "chunks");
            }
        }).thenExecute(() -> {
            for (int i = 0; i < kinds.length; i++) {
                BaseBuilder b = new BaseBuilder(level, BlockPos.containing(centers[i]), null, level.random, kinds[i]);
                if (i < 3) {
                    AcheronBases.build(b, kinds[i], 20);
                } else {
                    BasePlan.fresh(i * 77L, kinds[i] == BaseKind.STATION ? BaseLook.SEA : BaseLook.PLAIN).build(b, kinds[i], 36);
                }
            }
        }).thenIdle(3).thenExecute(() -> {
            for (int i = 0; i < kinds.length; i++) {
                BaseKind kind = kinds[i];
                Vec3 center = centers[i];
                for (AcheronMob mob : level.getEntitiesOfClass(AcheronMob.class, new AABB(center, center).inflate(66.0, 40.0, 66.0))) {
                    check(level.noCollision(mob, mob.getBoundingBox().deflate(0.05)), kind + ": " + mob.kind() + " in a wall at " + mob.position().subtract(center));
                }

                List<AcheronMob> walkers = level.getEntitiesOfClass(AcheronMob.class, new AABB(center, center).inflate(40.0), mob -> !mob.round().isEmpty());
                check(walkers.size() >= 2, kind + ": " + walkers.size() + " guards on a round");
                for (AcheronMob mob : walkers) {
                    for (BlockPos at : mob.round()) {
                        check(level.getBlockState(at.below()).blocksMotion() && !level.getBlockState(at).blocksMotion() && !level.getBlockState(at.above()).blocksMotion(), kind + ": nobody can stand at " + at.subtract(BlockPos.containing(center)));
                        check(mob.getNavigation().createPath(at, 1) != null && mob.getNavigation().createPath(at, 1).canReach(), kind + ": no way to " + at.subtract(BlockPos.containing(center)));
                    }
                }

                clean(level, center);
            }
        }).thenSucceed();
    }

    /** A round is walked from one point to the next, over and over. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void guardsWalkTheirRound(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 63);
        BlockPos west = BlockPos.containing(center).offset(-7, 0, 0);
        BlockPos east = BlockPos.containing(center).offset(7, 0, 0);
        AcheronMob[] guard = new AcheronMob[1];
        site(helper, 63, 12, at -> {
            guard[0] = spawn(level, AcheronKind.SOLDIER, at, SOUTH);
            guard[0].patrol(List.of(west, east));
        }).thenWaitUntil(() -> check(guard[0].distanceToSqr(west.getCenter()) < 5.0, "never in the west"))
            .thenWaitUntil(() -> check(guard[0].distanceToSqr(east.getCenter()) < 5.0, "never in the east"))
            .thenWaitUntil(() -> check(guard[0].distanceToSqr(west.getCenter()) < 5.0, "no second round"))
            .thenExecute(() -> clean(level, center)).thenSucceed();
    }

    /** Whoever disappears is looked for where he was seen, then everybody goes back to his place. */
    @GameTest(template = "empty", timeoutTicks = 1400)
    public static void theySearchThenGoHome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 64);
        Vec3 seen = center.add(0.0, 0.0, 17.0);
        AcheronMob[] guard = new AcheronMob[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 64, 24, at -> {
            guard[0] = spawn(level, AcheronKind.SOLDIER, at.add(0.0, 0.0, -4.0), SOUTH);
            player[0] = hero(helper, seen);
        }).thenWaitUntil(() -> check(guard[0].getTarget() == player[0], "not seen"))
            .thenExecute(() -> player[0].discard())
            .thenWaitUntil(() -> check(guard[0].getTarget() == null && guard[0].distanceToSqr(seen) < 12.0, "it never went to look"))
            .thenWaitUntil(() -> check(!guard[0].alerted() && guard[0].blockPosition().distSqr(guard[0].post()) < 40.0, "it never went home"))
            .thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** Between two shots a soldier stands where it can not be hit. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void soldiersReloadBehindCover(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 65);
        AcheronSoldier[] soldier = new AcheronSoldier[1];
        ServerPlayer[] player = new ServerPlayer[1];
        int[] hidden = {0};
        site(helper, 65, 16, at -> {
            slab(level, at, 2, 0, -5, 4, 2, -5);
            slab(level, at, -4, 0, -5, -2, 2, -5);
            soldier[0] = spawn(level, AcheronKind.SOLDIER, at.add(0.0, 0.0, -4.0), SOUTH);
            player[0] = hero(helper, at.add(0.0, 0.0, 8.0));
        }).thenWaitUntil(() -> {
            hidden[0] = soldier[0].reloading() && soldier[0].getTarget() == player[0] && !soldier[0].hasLineOfSight(player[0]) ? hidden[0] + 1 : hidden[0];
            check(hidden[0] >= 10, "hidden for " + hidden[0] + " ticks");
        }).thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** Two soldiers do not stand side by side: the second goes around, and they shoot in turn. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void oneHoldsOneGoesAround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 66);
        AcheronSoldier[] pair = new AcheronSoldier[2];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 66, 20, at -> {
            pair[0] = spawn(level, AcheronKind.SOLDIER, at.add(-1.0, 0.0, -10.0), SOUTH);
            pair[1] = spawn(level, AcheronKind.SOLDIER, at.add(1.0, 0.0, -10.0), SOUTH);
            player[0] = hero(helper, at.add(0.5, 0.0, 2.0));
        }).thenWaitUntil(() -> {
            Vec3 a = pair[0].position().subtract(player[0].position()).multiply(1.0, 0.0, 1.0).normalize();
            Vec3 b = pair[1].position().subtract(player[0].position()).multiply(1.0, 0.0, 1.0).normalize();
            check(a.dot(b) < 0.6, "both from the same side: " + a.dot(b));
        }).thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** A soldier in the sights of a charged repulsor jumps aside. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void soldiersJumpAside(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 67);
        AcheronSoldier[] soldier = new AcheronSoldier[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 67, 16, at -> {
            soldier[0] = spawn(level, AcheronKind.SOLDIER, at.add(0.0, 0.0, -4.0), SOUTH);
            player[0] = hero(helper, at.add(0.0, 0.0, 6.0));
        }).thenWaitUntil(() -> {
            player[0].lookAt(Anchor.EYES, soldier[0].position().add(0.0, 1.1, 0.0));
            var abilities = StarkPlayerData.get(player[0]).orElseThrow().abilities();
            if (abilities.charging() == null) {
                abilities.startCharging(ModAbilities.REPULSOR.get(), level.getGameTime());
            }

            check(soldier[0].dodges() > 0, "it stands and waits for the shot");
        }).thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** They aim where a moving enemy is going to be. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theyAimAhead(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 68);
        AcheronMob[] turret = new AcheronMob[1];
        ServerPlayer[] player = new ServerPlayer[1];
        int[] ticks = {0};
        site(helper, 68, 14, at -> {
            turret[0] = spawn(level, AcheronKind.TURRET, at.add(0.0, 0.0, -4.0), SOUTH);
            player[0] = hero(helper, at.add(-10.0, 0.0, 8.0));
            turret[0].setTarget(player[0]);
        }).thenWaitUntil(() -> {
            player[0].setPos(center.add(-10.0 + 0.4 * ++ticks[0], 0.0, 8.0));
            check(ticks[0] >= 15, "walking");
        }).thenExecute(() -> {
            Vec3 aim = turret[0].lead(player[0], turret[0].getEyePosition(), 1.25);
            double ahead = aim.x - player[0].getX();
            check(ahead > 1.5 && ahead < 6.0, "aims " + ahead + " blocks ahead");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** Whoever flies shows up against the sky; whoever walks that far away does not. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void flyersAreSeenFromAfar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 69);
        AcheronMob[] turret = new AcheronMob[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 69, 40, at -> {
            turret[0] = spawn(level, AcheronKind.TURRET, at, SOUTH);
            player[0] = hero(helper, at.add(0.0, 0.0, 36.0));
        }).thenIdle(60).thenExecute(() -> {
            check(turret[0].getTarget() == null, "seen on foot at 36 blocks");
            player[0].setPos(center.add(0.0, 22.0, 32.0));
        }).thenWaitUntil(() -> check(turret[0].getTarget() == player[0], "nobody looks at the sky"))
            .thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** Whoever is badly hurt goes to be mended. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void theWoundedLookForTheTechnician(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 70);
        AcheronMob[] mobs = new AcheronMob[2];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 70, 20, at -> {
            mobs[0] = spawn(level, AcheronKind.SOLDIER, at, SOUTH);
            mobs[1] = spawn(level, AcheronKind.TECHNICIAN, at.add(0.0, 0.0, -14.0), SOUTH);
            mobs[1].setNoAi(true);
            player[0] = hero(helper, at.add(0.0, 0.0, 12.0));
            mobs[0].setHealth(6.0F);
        }).thenWaitUntil(() -> check(mobs[0].getTarget() == player[0], "it sees nobody"))
            .thenWaitUntil(() -> check(mobs[0].distanceTo(mobs[1]) < 5.0F, "still " + mobs[0].distanceTo(mobs[1]) + " blocks from help"))
            .thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** The technician has no weapon but a voice, and puts a fallen turret up again. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void theTechnicianWarnsAndRebuilds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 71);
        AcheronTechnician[] technician = new AcheronTechnician[1];
        AcheronMob[] others = new AcheronMob[2];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 71, 20, at -> {
            slab(level, at, -6, 0, -8, 6, 3, -8);
            technician[0] = spawn(level, AcheronKind.TECHNICIAN, at, SOUTH);
            others[0] = spawn(level, AcheronKind.SOLDIER, at.add(0.0, 0.0, -14.0), NORTH);
            others[1] = spawn(level, AcheronKind.TURRET, at.add(-10.0, 0.0, 3.0), NORTH);
            others[1].setNoAi(true);
            player[0] = hero(helper, at.add(0.0, 0.0, 14.0));
        }).thenWaitUntil(() -> check(others[0].alerted(), "nobody was warned")).thenExecute(() -> {
            player[0].discard();
            others[1].hurt(level.damageSources().generic(), 1000.0F);
        }).thenWaitUntil(() -> {
            List<AcheronTurret> turrets = level.getEntitiesOfClass(AcheronTurret.class, new AABB(center, center).inflate(20.0), turret -> turret.isAlive());
            check(turrets.size() == 1 && turrets.get(0).rebuilt() && turrets.get(0).getHealth() < turrets.get(0).getMaxHealth(), "turrets: " + turrets.size());
        }).thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** A drone sees what is in its light and nothing else, until somebody gives the alarm. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theDroneSeesWhatItLights(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 72);
        site(helper, 72, 6, at -> {
            AcheronScout scout = spawn(level, AcheronKind.SCOUT, at.add(0.0, 5.0, 0.0), SOUTH);
            scout.setNoAi(true);
            scout.setXRot(35.0F);
            ServerPlayer lit = hero(helper, at.add(0.0, 0.0, 6.0));
            ServerPlayer behind = hero(helper, at.add(0.0, 0.0, -6.0));
            ServerPlayer far = hero(helper, at.add(0.0, -20.0, 30.0));
            check(scout.notices(lit), "blind");
            check(!scout.notices(behind), "eyes on its back");
            check(!scout.notices(far), "its light has no end");
            scout.alarm(lit);
            check(scout.notices(behind), "still quiet after the alarm");
            clean(level, center, lit, behind, far);
        }).thenSucceed();
    }

    /** The light of a drone on its round falls on the ground ahead of it. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theLightFallsOnTheGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 77);
        AcheronScout[] scout = new AcheronScout[1];
        site(helper, 77, 8, at -> scout[0] = spawn(level, AcheronKind.SCOUT, at.add(0.0, 7.0, 0.0), SOUTH)).thenIdle(40).thenExecute(() -> {
            check(scout[0].getXRot() > 20.0F && scout[0].getLookAngle().y < -0.3, "it looks at " + scout[0].getXRot() + " degrees");
            clean(level, center);
        }).thenSucceed();
    }

    /** Folded and hard at rest; out, and only then dangerous, after the alarm. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void turretsRiseWithTheAlarm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 73);
        AcheronTurret[] turret = new AcheronTurret[1];
        ServerPlayer[] player = new ServerPlayer[1];
        float[] folded = new float[1];
        site(helper, 73, 16, at -> turret[0] = spawn(level, AcheronKind.TURRET, at, SOUTH)).thenIdle(5).thenExecute(() -> {
            player[0] = hero(helper, center.add(0.0, 0.0, 9.0));
            check(!turret[0].raised(), "up with nobody around");
            float before = turret[0].getHealth();
            turret[0].hurt(level.damageSources().generic(), 8.0F);
            folded[0] = before - turret[0].getHealth();
        }).thenWaitUntil(() -> check(turret[0].raised(), "it never came up")).thenExecute(() -> {
            check(player[0].getHealth() == player[0].getMaxHealth(), "it shot while it was folded");
            turret[0].invulnerableTime = 0;
            float before = turret[0].getHealth();
            turret[0].hurt(level.damageSources().generic(), 8.0F);
            check(before - turret[0].getHealth() > folded[0] * 1.5F, "as hard as before");
        }).thenWaitUntil(() -> check(player[0].getHealth() < player[0].getMaxHealth(), "it never shot"))
            .thenExecute(() -> clean(level, center, player)).thenSucceed();
    }
}

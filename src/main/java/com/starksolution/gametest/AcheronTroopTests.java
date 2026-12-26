package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.acheron.AcheronAuditor;
import com.starksolution.acheron.AcheronBoss;
import com.starksolution.acheron.AcheronFlock;
import com.starksolution.acheron.AcheronHound;
import com.starksolution.acheron.AcheronJammer;
import com.starksolution.acheron.AcheronKind;
import com.starksolution.acheron.AcheronMob;
import com.starksolution.acheron.AcheronSmelter;
import com.starksolution.acheron.AcheronSniper;
import com.starksolution.acheron.Feat;
import com.starksolution.acheron.base.AcheronBases;
import com.starksolution.acheron.base.BaseBuilder;
import com.starksolution.acheron.base.BaseKind;
import com.starksolution.block.entity.AcheronConsoleBlockEntity;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModEntities;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** What each of the troops can do that the others can not, and the scenes of the bosses. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class AcheronTroopTests {
    private static ServerPlayer hero(GameTestHelper helper, Vec3 at) {
        return ready(helper, TestSuits.rider(helper), at);
    }

    private static ServerPlayer ready(GameTestHelper helper, ServerPlayer player, Vec3 at) {
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(at);
        player.setNoGravity(true);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        player.setHealth(1000.0F);
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        return player;
    }

    @SuppressWarnings("unchecked")
    private static <T extends AcheronMob> T spawn(ServerLevel level, AcheronKind kind, Vec3 at) {
        T mob = (T)ModEntities.acheron(kind).create(level);
        mob.setPos(at);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        mob.rank(0);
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

    private static GameTestSequence site(GameTestHelper helper, int index, int radius, Consumer<Vec3> start) {
        Vec3 center = TestSuits.remote(helper, index);
        return helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            slab(helper.getLevel(), center, -radius, -1, -radius, radius, -1, radius);
            start.accept(center);
        });
    }

    private static float blow(LivingEntity target, DamageSource source, float amount) {
        target.invulnerableTime = 0;
        float before = target.getHealth();
        target.hurt(source, amount);
        return before - target.getHealth();
    }

    /** The shield takes what comes from the front; its back and a beam are another matter. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theShieldStopsTheFront(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 80);
        site(helper, 80, 8, at -> {
            AcheronMob mob = spawn(level, AcheronKind.SHIELD, at);
            mob.setNoAi(true);
            mob.setYBodyRot(0.0F);
            ServerPlayer front = hero(helper, at.add(0.0, 0.0, 4.0));
            ServerPlayer back = hero(helper, at.add(0.0, 0.0, -4.0));
            // Two players make it tougher at the first blow: not in the middle of the measure.
            mob.alarm(front);
            float open = blow(mob, level.damageSources().playerAttack(back), 10.0F);
            float closed = blow(mob, level.damageSources().playerAttack(front), 10.0F);
            float beam = blow(mob, ModDamageTypes.source(level, ModDamageTypes.UNIBEAM, front, front), 10.0F);
            check(open > 0.0F && closed < open * 0.3F, "front " + closed + ", back " + open);
            // The back is a weak point: the beam only has to go through as if there were no shield.
            check(beam > closed * 3.0F, "the beam does " + beam + ", a fist on the shield " + closed);
            clean(level, center, front, back);
        }).thenSucceed();
    }

    /** First the red line, for a second at least, then one heavy shot. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void theMarksmanShowsItsLine(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 81);
        AcheronSniper[] sniper = new AcheronSniper[1];
        ServerPlayer[] player = new ServerPlayer[1];
        int[] line = {0};
        site(helper, 81, 24, at -> {
            sniper[0] = spawn(level, AcheronKind.SNIPER, at.add(0.0, 0.0, -12.0));
            player[0] = hero(helper, at.add(0.0, 0.0, 10.0));
        }).thenWaitUntil(() -> {
            line[0] += sniper[0].aiming() ? 1 : 0;
            check(player[0].getHealth() < 995.0F, "never hit: " + player[0].getHealth());
        }).thenExecute(() -> {
            check(line[0] >= 20, "the line was there for " + line[0] + " ticks");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** Whoever flies away has company. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void raidersFollowFlyers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 82);
        AcheronMob[] raider = new AcheronMob[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 82, 12, at -> {
            raider[0] = spawn(level, AcheronKind.RAIDER, at.add(0.0, 0.0, -6.0));
            player[0] = hero(helper, at.add(0.0, 26.0, 20.0));
            raider[0].alarm(player[0]);
        }).thenWaitUntil(() -> check(raider[0].distanceTo(player[0]) < 13.0F, "still " + raider[0].distanceTo(player[0]) + " blocks away"))
            .thenWaitUntil(() -> check(player[0].getHealth() < 1000.0F, "it only looks"))
            .thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** A wall is no shelter from what falls from above. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void theMortarShootsOverWalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 83);
        AcheronMob[] mortar = new AcheronMob[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 83, 20, at -> {
            slab(level, at, -8, 0, 0, 8, 3, 0);
            mortar[0] = spawn(level, AcheronKind.MORTAR, at.add(0.0, 0.0, -9.0));
            player[0] = hero(helper, at.add(0.0, 0.0, 5.0));
            mortar[0].alarm(player[0]);
        }).thenWaitUntil(() -> check(player[0].getHealth() < 1000.0F, "safe behind a wall"))
            .thenExecute(() -> {
                check(mortar[0].getZ() < center.z, "it walked around the wall");
                clean(level, center, player);
            }).thenSucceed();
    }

    /** Nobody outruns the hound; a pulse stops it. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theHoundIsFast(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 84);
        AcheronHound[] hound = new AcheronHound[1];
        ServerPlayer[] player = new ServerPlayer[1];
        int[] ticks = {0};
        Vec3[] stopped = new Vec3[1];
        site(helper, 84, 20, at -> {
            hound[0] = spawn(level, AcheronKind.HOUND, at.add(0.0, 0.0, -10.0));
            player[0] = hero(helper, at.add(0.0, 0.0, 9.0));
            hound[0].alarm(player[0]);
        }).thenWaitUntil(() -> {
            ticks[0]++;
            check(player[0].getHealth() < 1000.0F, "no bite");
        }).thenExecute(() -> {
            check(ticks[0] < 110, "it took " + ticks[0] + " ticks");
            if ((Object)hound[0] instanceof com.starksolution.gadget.Disruptable machine) {
                machine.disrupt(200);
            }

            player[0].setPos(center.add(12.0, 0.0, -12.0));
        }).thenIdle(20).thenExecute(() -> stopped[0] = hound[0].position()).thenIdle(20).thenExecute(() -> {
            check(hound[0].position().distanceTo(stopped[0]) < 0.3, "it runs without power");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** While it stands and knows of somebody, suits nearby lose power. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theJammerDrainsSuits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 85);
        AcheronJammer[] jammer = new AcheronJammer[1];
        ServerPlayer[] player = new ServerPlayer[1];
        int[] power = new int[1];
        site(helper, 85, 16, at -> {
            jammer[0] = spawn(level, AcheronKind.JAMMER, at);
            player[0] = ready(helper, TestSuits.duelist(helper, "mark_7", 0.0), at.add(0.0, 0.0, 9.0));
            SuitEnergy.setRatio(player[0], 0.5F);
            power[0] = SuitEnergy.get(player[0]);
            check(!jammer[0].jamming(), "it works with nobody around");
            jammer[0].alarm(player[0]);
        }).thenIdle(70).thenExecute(() -> {
            check(jammer[0].jamming(), "off after the alarm");
            check(SuitEnergy.get(player[0]) < power[0], "nothing lost: " + power[0]);
            if ((Object)jammer[0] instanceof com.starksolution.gadget.Disruptable machine) {
                machine.disrupt(200);
            }

            power[0] = SuitEnergy.get(player[0]);
        }).thenIdle(50).thenExecute(() -> {
            check(!jammer[0].jamming() && SuitEnergy.get(player[0]) >= power[0], "it still drains after a pulse");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** Around a captain everybody is worth more, until it falls. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theCaptainLeads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 86);
        AcheronMob[] mobs = new AcheronMob[3];
        float[] alone = new float[1];
        site(helper, 86, 24, at -> {
            mobs[0] = spawn(level, AcheronKind.CAPTAIN, at);
            mobs[1] = spawn(level, AcheronKind.SOLDIER, at.add(4.0, 0.0, 0.0));
            mobs[2] = spawn(level, AcheronKind.SOLDIER, at.add(0.0, 0.0, -22.0));
            alone[0] = blow(mobs[2], level.damageSources().generic(), 5.0F);
        }).thenIdle(45).thenExecute(() -> {
            check(mobs[1].led() && !mobs[2].led(), "near " + mobs[1].led() + ", far " + mobs[2].led());
            float led = blow(mobs[1], level.damageSources().generic(), 5.0F);
            check(led < alone[0] * 0.9F, "led " + led + ", alone " + alone[0]);
            mobs[0].kill();
        }).thenIdle(70).thenExecute(() -> {
            check(!mobs[1].led(), "it still follows a dead captain");
            clean(level, center);
        }).thenSucceed();
    }

    /** Two of the same kind are not the same: rank counts, shows and is remembered. */
    @GameTest(template = "empty")
    public static void ranksDiffer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AcheronMob plain = ModEntities.acheron(AcheronKind.SOLDIER).create(level);
        AcheronMob elite = ModEntities.acheron(AcheronKind.SOLDIER).create(level);
        plain.rank(0);
        elite.rank(2);
        check(elite.rank() == 2 && elite.getMaxHealth() > plain.getMaxHealth() * 1.3F, "elite " + elite.getMaxHealth() + ", plain " + plain.getMaxHealth());
        AcheronMob copy = ModEntities.acheron(AcheronKind.SOLDIER).create(level);
        CompoundTag tag = new CompoundTag();
        elite.addAdditionalSaveData(tag);
        copy.readAdditionalSaveData(tag);
        check(copy.rank() == 2, "forgotten");
        Set<Integer> seen = new java.util.HashSet<>();
        for (int i = 0; i < 80; i++) {
            AcheronMob mob = ModEntities.acheron(AcheronKind.SOLDIER).create(level);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.ZERO), MobSpawnType.STRUCTURE, null, null);
            seen.add(mob.rank());
        }

        check(seen.size() == 3, "ranks " + seen);
        helper.succeed();
    }

    /** Whoever has beaten their masters finds them better prepared, once. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theyPrepareForChampions(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 87);
        site(helper, 87, 8, at -> {
            AcheronMob first = spawn(level, AcheronKind.TURRET, at.add(-3.0, 0.0, -3.0));
            float plain = first.getMaxHealth();
            ServerPlayer player = hero(helper, at.add(0.0, 0.0, 5.0));
            first.alarm(player);
            check(first.getMaxHealth() == plain, "tougher for a beginner");
            first.discard();
            Feat.record(player, Feat.SMELTER);
            Feat.record(player, Feat.FLOCK);
            AcheronMob second = spawn(level, AcheronKind.TURRET, at.add(3.0, 0.0, -3.0));
            second.alarm(player);
            TestSuits.near(plain * 1.3, second.getMaxHealth(), "for two bosses");
            TestSuits.near(second.getMaxHealth(), second.getHealth(), "and in good health");
            second.alarm(player);
            TestSuits.near(plain * 1.3, second.getMaxHealth(), "a second time");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** The console of an outpost wakes its lord, and only his defeat opens the archives. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void theCastellanHoldsTheOutpost(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 88);
        BlockPos at = BlockPos.containing(center);
        ServerPlayer[] player = new ServerPlayer[1];
        AcheronBoss[] boss = new AcheronBoss[1];
        site(helper, 88, 14, c -> {
            level.setBlockAndUpdate(at, com.starksolution.registry.ModBlocks.ACHERON_CONSOLE.get().defaultBlockState());
            ((AcheronConsoleBlockEntity)level.getBlockEntity(at)).setup(BaseKind.OUTPOST, 6);
            player[0] = hero(helper, center.add(0.0, 0.0, 10.0));
            ((AcheronConsoleBlockEntity)level.getBlockEntity(at)).use(player[0]);
            List<AcheronBoss> woken = level.getEntitiesOfClass(AcheronBoss.class, new AABB(center, center).inflate(20.0));
            check(woken.size() == 1 && woken.get(0).kind() == AcheronKind.CASTELLAN, "woke " + woken);
            check(!Feat.has(player[0], Feat.OUTPOST), "paid before the fight");
            boss[0] = woken.get(0);
        }).thenWaitUntil(() -> check(player[0].getHealth() < 1000.0F, "it does not fight")).thenExecute(() -> {
            boss[0].hurt(level.damageSources().fellOutOfWorld(), 100000.0F);
            check(Feat.has(player[0], Feat.OUTPOST), "beaten for nothing");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** A quarter of the hall fills with metal: first the smoke, then the burn, then it is gone. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void theSmelterFloodsTheHall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 89);
        AcheronSmelter[] boss = new AcheronSmelter[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 89, 14, at -> {
            boss[0] = spawn(level, AcheronKind.SMELTER, at);
            player[0] = hero(helper, at.add(8.0, 0.0, 8.0));
            boss[0].setHealth(boss[0].getMaxHealth() * 0.6F);
        }).thenWaitUntil(() -> check(boss[0].flooded(center.add(6.0, 0.0, 6.0)) || boss[0].flooded(center.add(-6.0, 0.0, 6.0)) || boss[0].flooded(center.add(6.0, 0.0, -6.0)) || boss[0].flooded(center.add(-6.0, 0.0, -6.0)), "the vats never spill"))
            .thenExecute(() -> {
                int wet = 0;
                for (int i = 0; i < 4; i++) {
                    wet += boss[0].flooded(center.add(i % 2 == 0 ? 6.0 : -6.0, 0.0, i < 2 ? 6.0 : -6.0)) ? 1 : 0;
                }

                check(wet == 1, wet + " quarters at once");
                check(!boss[0].flooded(center.add(0.0, 6.0, 0.0).add(6.0, 0.0, 6.0)), "it burns in the air");
            })
            .thenWaitUntil(() -> check(!boss[0].flooded(center.add(6.0, 0.0, 6.0)) && !boss[0].flooded(center.add(-6.0, 0.0, 6.0)) && !boss[0].flooded(center.add(6.0, 0.0, -6.0)) && !boss[0].flooded(center.add(-6.0, 0.0, -6.0)), "it never dries"))
            .thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** From the second phase two pylons feed the swarm. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void pylonsFeedTheSwarm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 90);
        AcheronFlock[] flock = new AcheronFlock[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 90, 18, at -> {
            flock[0] = spawn(level, AcheronKind.FLOCK, at.add(0.0, 4.0, 0.0));
            player[0] = hero(helper, at.add(0.0, 0.0, 12.0));
            check(flock[0].pylons().isEmpty(), "pylons at the start");
            flock[0].setHealth(flock[0].getMaxHealth() * 0.6F);
        }).thenWaitUntil(() -> check(flock[0].pylons().size() == 2, "pylons: " + flock[0].pylons().size())).thenExecute(() -> {
            check(flock[0].pylons().stream().allMatch(pylon -> Math.abs(pylon.getY() - center.y) < 1.1), "pylons in the air");
            flock[0].pylons().forEach(AcheronMob::kill);
        }).thenIdle(5).thenExecute(() -> {
            check(flock[0].pylons().isEmpty(), "they can not be destroyed");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** At the end the Auditor files itself in three copies; two of them are paper. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theAuditorCastsShades(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 91);
        AcheronAuditor[] auditor = new AcheronAuditor[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 91, 14, at -> {
            auditor[0] = spawn(level, AcheronKind.AUDITOR, at);
            player[0] = hero(helper, at.add(0.0, 0.0, 10.0));
            auditor[0].setHealth(auditor[0].getMaxHealth() * 0.2F);
        }).thenWaitUntil(() -> check(auditor[0].shades().size() == 2, "shades: " + auditor[0].shades().size())).thenIdle(80).thenExecute(() -> {
            check(auditor[0].shades().size() == 2, "gone by themselves");
            for (AcheronAuditor shade : auditor[0].shades()) {
                check(shade.distanceTo(auditor[0]) > 4.0F, "a shade " + shade.distanceTo(auditor[0]) + " blocks from the original");
            }

            AcheronAuditor shade = auditor[0].shades().get(0);
            shade.hurt(level.damageSources().playerAttack(player[0]), 1.0F);
            check(auditor[0].shades().size() == 1, "paper that takes a blow");
            check(!Feat.has(player[0], Feat.AUDITOR), "a victory over paper");
            auditor[0].discard();
        }).thenIdle(5).thenExecute(() -> {
            check(level.getEntitiesOfClass(AcheronAuditor.class, new AABB(center, center).inflate(40.0)).isEmpty(), "a shade without its body");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** A boss comes with a scene, in which nobody is hit, and falls with another. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void bossesArriveAndFall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 92);
        AcheronBoss[] boss = new AcheronBoss[1];
        ServerPlayer[] player = new ServerPlayer[1];
        site(helper, 92, 14, at -> {
            player[0] = hero(helper, at.add(0.0, 0.0, 8.0));
            boss[0] = spawn(level, AcheronKind.SMELTER, at);
            boss[0].wake(BlockPos.containing(at), null, 1);
            check(boss[0].arriving(), "no entrance");
        }).thenIdle(40).thenExecute(() -> {
            check(boss[0].arriving() && player[0].getHealth() == player[0].getMaxHealth(), "it fights before it has arrived");
            check(blow(boss[0], level.damageSources().playerAttack(player[0]), 20.0F) == 0.0F, "hurt during its entrance");
        }).thenWaitUntil(() -> check(!boss[0].arriving(), "it never arrives")).thenExecute(() -> {
            boss[0].hurt(level.damageSources().fellOutOfWorld(), 100000.0F);
            check(boss[0].isDeadOrDying() && Feat.has(player[0], Feat.SMELTER), "not beaten");
        }).thenIdle(35).thenExecute(() -> check(!boss[0].isRemoved(), "gone without a scene"))
            .thenWaitUntil(() -> check(boss[0].isRemoved(), "its body stays"))
            .thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** The bases use everybody, and each has its own mix. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void everyTroopHasAPlace(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3[] centers = {TestSuits.remote(helper, 93), TestSuits.remote(helper, 94), TestSuits.remote(helper, 95)};
        helper.startSequence().thenWaitUntil(() -> {
            for (Vec3 center : centers) {
                check(TestSuits.areaTicking(helper, center), "chunks");
            }
        }).thenExecute(() -> {
            for (BaseKind kind : new BaseKind[]{BaseKind.OUTPOST, BaseKind.FACTORY, BaseKind.PLATFORM}) {
                AcheronBases.build(new BaseBuilder(level, BlockPos.containing(centers[kind.ordinal()]), null, level.random, kind), kind, 20);
            }
        }).thenIdle(3).thenExecute(() -> {
            EnumSet<AcheronKind> all = EnumSet.noneOf(AcheronKind.class);
            for (Vec3 center : centers) {
                for (AcheronMob mob : level.getEntitiesOfClass(AcheronMob.class, new AABB(center, center).inflate(45.0))) {
                    all.add(mob.kind());
                    check(level.noCollision(mob, mob.getBoundingBox().deflate(0.05)), mob.kind() + " in a wall at " + mob.position().subtract(center));
                }

                clean(level, center);
            }

            EnumSet<AcheronKind> missing = EnumSet.complementOf(all);
            missing.removeAll(EnumSet.of(AcheronKind.SMELTER, AcheronKind.FLOCK, AcheronKind.AUDITOR, AcheronKind.CASTELLAN));
            check(missing.isEmpty(), "nowhere to be found: " + missing);
        }).thenSucceed();
    }
}

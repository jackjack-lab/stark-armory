package com.starkarmory.gametest;

import static com.starkarmory.gametest.TestSuits.check;

import com.starkarmory.acheron.AcheronAuditor;
import com.starkarmory.acheron.AcheronBoss;
import com.starkarmory.acheron.AcheronFlock;
import com.starkarmory.acheron.AcheronKind;
import com.starkarmory.acheron.AcheronMob;
import com.starkarmory.acheron.AcheronScout;
import com.starkarmory.acheron.AcheronSmelter;
import com.starkarmory.acheron.AcheronTurret;
import com.starkarmory.acheron.CopyStyle;
import com.starkarmory.acheron.base.AcheronBases;
import com.starkarmory.acheron.base.BaseBuilder;
import com.starkarmory.acheron.base.BaseKind;
import com.starkarmory.block.AcheronValveBlock;
import com.starkarmory.block.entity.AcheronConsoleBlockEntity;
import com.starkarmory.gadget.Gadget;
import com.starkarmory.ability.ModAbilities;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModEntities;
import com.starkarmory.registry.ModItems;
import com.starkarmory.story.Chapter;
import com.starkarmory.story.Story;
import com.starkarmory.story.StoryProgress;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class AcheronTests {
    private static ServerPlayer hero(GameTestHelper helper, Vec3 at) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(at);
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        return player;
    }

    @SuppressWarnings("unchecked")
    private static <T extends AcheronMob> T spawn(ServerLevel level, AcheronKind kind, Vec3 at) {
        T mob = (T)ModEntities.acheron(kind).create(level);
        mob.setPos(at);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(mob);
        return mob;
    }

    private static void floor(ServerLevel level, Vec3 center, int radius) {
        BlockPos pos = BlockPos.containing(center).below();
        BlockPos.betweenClosed(pos.offset(-radius, 0, -radius), pos.offset(radius, 0, radius)).forEach(at -> level.setBlock(at, Blocks.STONE.defaultBlockState(), 2));
    }

    private static void clean(ServerLevel level, Vec3 center, ServerPlayer... players) {
        level.getEntitiesOfClass(AcheronMob.class, new AABB(center, center).inflate(60.0)).forEach(AcheronMob::discard);
        for (ServerPlayer player : players) {
            player.discard();
        }
    }

    private static float blow(LivingEntity target, ServerPlayer from, float amount) {
        target.invulnerableTime = 0;
        float before = target.getHealth();
        target.hurt(target.damageSources().playerAttack(from), amount);
        return before - target.getHealth();
    }

    private static boolean carries(ServerPlayer player, net.minecraft.world.item.Item item) {
        return player.getInventory().hasAnyMatching(stack -> stack.is(item));
    }

    /** In order, once each, and what was done early is not lost. */
    @GameTest(template = "empty")
    public static void chaptersCloseInOrderAndPayOnce(GameTestHelper helper) {
        ServerPlayer player = hero(helper, helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        StoryProgress story = Story.of(player);
        Story.record(player, Chapter.FACTORY);
        Story.check(player);
        check(story.chapter() == Chapter.REACTOR, "started at " + story.chapter());
        player.getInventory().add(new ItemStack(ModItems.ARC_REACTOR_CORE.get()));
        Story.check(player);
        check(story.chapter() == Chapter.THEFT && carries(player, ModItems.HUD_CHIP.get()), "the reactor did not count");
        Story.record(player, Chapter.THEFT);
        check(story.chapter() == Chapter.OUTPOST && !carries(player, Gadget.PORTABLE_BATTERY.item()), "after the theft: " + story.chapter());
        Story.record(player, Chapter.OUTPOST);
        check(story.chapter() == Chapter.DUEL && carries(player, Gadget.PORTABLE_BATTERY.item()), "the factory was forgotten: " + story.chapter());
        int batteries = player.getInventory().countItem(Gadget.PORTABLE_BATTERY.item());
        Story.record(player, Chapter.FACTORY);
        check(batteries == 1 && player.getInventory().countItem(Gadget.PORTABLE_BATTERY.item()) == 1, "paid twice");
        StoryProgress copy = new StoryProgress();
        copy.load(story.save());
        check(copy.chapter() == Chapter.DUEL && copy.has(Chapter.THEFT) && !copy.has(Chapter.AUDIT), "not saved");
        Story.record(player, Chapter.DUEL);
        Story.record(player, Chapter.AUDIT);
        check(story.chapter() == null && carries(player, ModItems.NEW_ELEMENT.get()), "no end");
        copy.load(new net.minecraft.nbt.CompoundTag());
        check(copy.chapter() == Chapter.REACTOR, "old worlds start elsewhere");
        player.discard();
        helper.succeed();
    }

    /** Never close to home; its fall closes the chapter, for a friend nearby too. */
    @GameTest(template = "empty")
    public static void theThiefComesOnlyFarFromHome(GameTestHelper helper) {
        ServerPlayer player = hero(helper, helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        ServerPlayer friend = hero(helper, player.position());
        player.setRespawnPosition(player.level().dimension(), player.blockPosition(), 0.0F, true, false);
        check(Story.nearHome(player) && Story.chase(player) == null, "a thief at home");
        player.setRespawnPosition(player.level().dimension(), null, 0.0F, true, false);
        AcheronScout thief = Story.chase(player);
        check(thief != null && thief.cargo() && thief.robbed(player), "no thief");
        check(Story.chase(player) == null, "two thieves");
        thief.setPos(player.position().add(3.0, 3.0, 0.0));
        thief.hurt(thief.damageSources().genericKill(), 1000.0F);
        check(Story.of(player).has(Chapter.THEFT) && Story.of(friend).has(Chapter.THEFT), "the fall did not count");
        thief.discard();
        player.discard();
        friend.discard();
        helper.succeed();
    }

    /** The console opens when nobody defends it, and then for everybody around. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theOutpostGivesUpItsArchives(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 31);
        BlockPos at = BlockPos.containing(center);
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            AcheronBases.build(new BaseBuilder(level, at, null, level.random, BaseKind.OUTPOST), BaseKind.OUTPOST, 0);
            check(level.getBlockEntity(at.offset(0, 1, -6)) instanceof AcheronConsoleBlockEntity, "no console");
            check(level.getBlockEntity(at.offset(4, 1, -7)) != null, "no chest");
        }).thenIdle(3).thenExecute(() -> {
            AcheronConsoleBlockEntity console = (AcheronConsoleBlockEntity)level.getBlockEntity(at.offset(0, 1, -6));
            ServerPlayer player = hero(helper, center.add(0.0, 1.0, -4.0));
            ServerPlayer friend = hero(helper, center.add(0.0, 1.0, 9.0));
            ServerPlayer stranger = hero(helper, center.add(0.0, 1.0, 190.0));
            check(console.guards() == 6, "guards " + console.guards());
            console.use(player);
            check(!Story.of(player).has(Chapter.OUTPOST), "copied under fire");
            clean(level, center);
            console.use(player);
            check(Story.of(player).has(Chapter.OUTPOST) && Story.of(friend).has(Chapter.OUTPOST), "nothing copied");
            check(!Story.of(stranger).has(Chapter.OUTPOST), "a stranger was paid");
            clean(level, center, player, friend, stranger);
        }).thenSucceed();
    }

    /** A soldier hits its enemy and never its own; the technician mends and restarts. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void troopsFightAndMend(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 32);
        AcheronMob[] mobs = new AcheronMob[3];
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            floor(level, center, 14);
            player[0] = hero(helper, center.add(0.0, 0.0, 9.0));
            mobs[0] = spawn(level, AcheronKind.SOLDIER, center.add(0.0, 0.0, -2.0));
            mobs[1] = spawn(level, AcheronKind.TECHNICIAN, center.add(2.0, 0.0, -9.0));
            mobs[2] = spawn(level, AcheronKind.TURRET, center.add(4.0, 0.0, -9.0));
            check(!mobs[0].hurt(level.damageSources().mobAttack(mobs[2]), 5.0F) && !mobs[0].canAttack(mobs[1]), "they fight each other");
            mobs[2].setHealth(5.0F);
            ((AcheronTurret)mobs[2]).disrupt(100000);
        }).thenWaitUntil(() -> {
            check(!((AcheronTurret)mobs[2]).disrupted() && mobs[2].getHealth() > 8.0F, "the turret was not mended: " + mobs[2].getHealth());
            check(player[0].getHealth() < player[0].getMaxHealth(), "the soldier never hit");
        }).thenExecute(() -> clean(level, center, player)).thenSucceed();
    }

    /** Three phases; from the second the hall heats up, and a valve cools it. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theSmelterHeatsAndTheValveCools(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 33);
        BlockPos valve = BlockPos.containing(center).offset(6, 1, 0);
        AcheronSmelter[] boss = new AcheronSmelter[1];
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            floor(level, center, 14);
            player[0] = hero(helper, center.add(0.0, 0.0, 10.0));
            player[0].setInvulnerable(true);
            boss[0] = spawn(level, AcheronKind.SMELTER, center);
            check(boss[0].phase() == 1 && boss[0].heat() == 0.0F, "a hot start");
            boss[0].setHealth(boss[0].getMaxHealth() * 0.6F);
            level.setBlockAndUpdate(valve, ModBlocks.ACHERON_VALVE.get().defaultBlockState());
        }).thenWaitUntil(() -> check(boss[0].phase() == 2 && boss[0].heat() > 5.0F, "phase " + boss[0].phase() + ", heat " + boss[0].heat())).thenExecute(() -> {
            level.getBlockState(valve).use(level, player[0], InteractionHand.MAIN_HAND, new BlockHitResult(valve.getCenter(), net.minecraft.core.Direction.SOUTH, valve, false));
            check(boss[0].heat() == 0.0F && level.getBlockState(valve).getValue(AcheronValveBlock.OPEN), "still hot: " + boss[0].heat());
            boss[0].setHealth(boss[0].getMaxHealth() * 0.2F);
        }).thenIdle(3).thenExecute(() -> {
            check(boss[0].phase() == 3 && boss[0].turning(), "phase " + boss[0].phase());
            check(blow(boss[0], player[0], 50.0F) == 0.0F, "hurt between two phases");
        }).thenIdle(45).thenExecute(() -> {
            boss[0].invulnerableTime = 0;
            boss[0].hurt(level.damageSources().playerAttack(player[0]), 100000.0F);
            check(!boss[0].isAlive() && Story.of(player[0]).has(Chapter.FACTORY), "beaten for nothing");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** With three drones around Flock hardly feels a blow; without them it does. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theSwarmShieldsFlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 34);
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            ServerPlayer player = hero(helper, center.add(0.0, 0.0, 9.0));
            AcheronFlock flock = spawn(level, AcheronKind.FLOCK, center);
            float bare = blow(flock, player, 20.0F);
            for (int i = 0; i < AcheronFlock.GUARDS; i++) {
                AcheronScout.swarm(level, flock, i);
            }

            float guarded = blow(flock, player, 20.0F);
            check(flock.swarm().size() == 3 && guarded > 0.0F && guarded < bare * 0.4F, "bare " + bare + ", guarded " + guarded);
            flock.swarm().get(0).kill();
            TestSuits.near(bare, blow(flock, player, 20.0F), "after losing one drone");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** It copies the last ability and shrugs off repeated ones; anything different works again. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theAuditorPunishesHabits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 35);
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            ServerPlayer player = TestSuits.duelist(helper, "mark_7", 0.0);
            player.setPos(center.add(0.0, 0.0, -8.0));
            AcheronAuditor auditor = spawn(level, AcheronKind.AUDITOR, center);
            check(auditor.copying() == null, "it copies nothing yet");
            float fresh = blow(auditor, player, 20.0F);
            TestSuits.use(player, "micro_missiles", auditor.getId());
            check(auditor.copying() == CopyStyle.MISSILES, "missiles became " + auditor.copying());
            auditor.file(player, ModAbilities.UNIBEAM.get());
            check(auditor.copying() == CopyStyle.BEAM && !auditor.onFile(player.getUUID()), "beam became " + auditor.copying());
            TestSuits.near(fresh, blow(auditor, player, 20.0F), "first use");
            auditor.file(player, ModAbilities.UNIBEAM.get());
            float again = blow(auditor, player, 20.0F);
            check(auditor.onFile(player.getUUID()) && again > 0.0F && again < fresh * 0.35F, "fresh " + fresh + ", again " + again);
            auditor.file(player, ModAbilities.REPULSOR.get());
            TestSuits.near(fresh, blow(auditor, player, 20.0F), "after a change");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** First Flock, then the Auditor; a beaten boss needs its rest. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theConsoleWakesTheRightBoss(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = TestSuits.remote(helper, 36);
        BlockPos at = BlockPos.containing(center);
        helper.startSequence().thenWaitUntil(() -> check(TestSuits.areaTicking(helper, center), "chunks")).thenExecute(() -> {
            level.setBlockAndUpdate(at, ModBlocks.ACHERON_CONSOLE.get().defaultBlockState());
            AcheronConsoleBlockEntity console = (AcheronConsoleBlockEntity)level.getBlockEntity(at);
            console.setup(BaseKind.PLATFORM, 6);
            ServerPlayer player = hero(helper, center.add(0.0, 0.0, 9.0));
            AcheronBoss first = console.wake(player);
            check(first instanceof AcheronFlock, "woke " + first);
            check(console.wake(player) == null, "two at once");
            Story.record(player, Chapter.DUEL);
            console.asleep(true);
            first.discard();
            check(console.wake(player) == null, "no rest");
            console.load(new net.minecraft.nbt.CompoundTag());
            console.setup(BaseKind.PLATFORM, 6);
            check(console.wake(player) instanceof AcheronAuditor, "not the Auditor");
            clean(level, center, player);
        }).thenSucceed();
    }

    /** Nobody of the Consortium ever appears by itself. */
    @GameTest(template = "empty")
    public static void noNaturalSpawns(GameTestHelper helper) {
        List<net.minecraft.world.entity.EntityType<?>> ours = java.util.Arrays.stream(AcheronKind.values()).<net.minecraft.world.entity.EntityType<?>>map(ModEntities::acheron).toList();
        helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).forEach(biome -> {
            for (MobCategory category : MobCategory.values()) {
                check(biome.getMobSettings().getMobs(category).unwrap().stream().noneMatch(entry -> ours.contains(entry.type)), "natural spawns in " + biome);
            }
        });
        for (BaseKind kind : BaseKind.values()) {
            check(helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(kind.tag()).map(tag -> tag.size() == 1).orElse(false), "no structure for " + kind);
        }

        helper.succeed();
    }
}

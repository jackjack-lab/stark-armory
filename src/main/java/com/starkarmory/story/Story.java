package com.starkarmory.story;

import com.starkarmory.acheron.AcheronScout;
import com.starkarmory.acheron.base.BaseKind;
import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.data.StarkPlayerData;
import com.starkarmory.item.ChestReactorItem;
import com.starkarmory.network.ModNetwork;
import com.starkarmory.network.SyncStoryPacket;
import com.starkarmory.registry.ModBlocks;
import com.starkarmory.registry.ModEntities;
import com.starkarmory.registry.ModItems;
import com.starkarmory.suit.SuitDamage;
import com.starkarmory.vesper.Vesper;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** The jobs JARVIS gives. Nothing here ever happens by itself near a base: every fight starts because a player asked for it. */
@EventBusSubscriber(modid = "starkarmory")
public final class Story {
    static final int TRACE_TICKS = 100;
    /** Rings of the structure grid searched around a player. */
    private static final int SEARCH = 6;
    private static final int THIEF_AHEAD = 22;

    private Story() {
    }

    @Nullable
    public static StoryProgress of(ServerPlayer player) {
        return StarkPlayerData.get(player).map(StarkPlayerData::story).orElse(null);
    }

    /** Something of the story happened here: it counts for everybody who is around, and for whoever did it. */
    public static void record(ServerLevel level, Vec3 at, Chapter chapter, @Nullable UUID by) {
        double range = CommonConfig.COOP_RANGE.get();
        for (ServerPlayer player : level.players()) {
            if (player.getUUID().equals(by) || !player.isSpectator() && player.position().distanceTo(at) <= range) {
                record(player, chapter);
            }
        }
    }

    public static void record(ServerPlayer player, Chapter chapter) {
        StoryProgress story = of(player);
        if (story != null && CommonConfig.STORY.get() && story.add(chapter)) {
            advance(player, story);
        }
    }

    /** Closes what is done, pays for it and gives the next job. */
    private static void advance(ServerPlayer player, StoryProgress story) {
        for (Chapter chapter = story.chapter(); chapter != null && story.has(chapter); chapter = story.chapter()) {
            story.close();
            voice(player, chapter.text("done"));
            player.sendSystemMessage(Component.translatable("story.starkarmory.closed", chapter.number(), chapter.text("title")).withStyle(ChatFormatting.AQUA));
            StoryRewards.of(player, chapter).forEach(stack -> SuitDamage.giveOrDrop(player, stack));
        }

        tell(player, story);
        sync(player);
    }

    private static void tell(ServerPlayer player, StoryProgress story) {
        if (!story.told()) {
            story.tell();
            Chapter next = story.chapter();
            voice(player, next == null ? Component.translatable("story.starkarmory.over") : next.text("intro"));
        }
    }

    private static void voice(ServerPlayer player, Component text) {
        player.sendSystemMessage(Component.translatable("vesper.starkarmory.says", Vesper.name(player), text));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 40 == 20 && player.isAlive() && CommonConfig.STORY.get()) {
            check(player);
        }
    }

    public static void check(ServerPlayer player) {
        StoryProgress story = of(player);
        if (story != null && story.chapter() == Chapter.REACTOR) {
            if (hasReactor(player)) {
                record(player, Chapter.REACTOR);
            } else if (!story.told()) {
                tell(player, story);
            }
        }
    }

    private static boolean hasReactor(ServerPlayer player) {
        return StarkPlayerData.get(player).map(data -> data.reactor().installed()).orElse(false)
            || player.getInventory()
                .hasAnyMatching(stack -> stack.is(ModBlocks.ARC_REACTOR.get().asItem()) || stack.is(ModItems.ARC_REACTOR_CORE.get()) || stack.getItem() instanceof ChestReactorItem);
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    public static void sync(ServerPlayer player) {
        StoryProgress story = of(player);
        if (story != null) {
            ModNetwork.sendToPlayer(player, new SyncStoryPacket(CommonConfig.STORY.get() ? story.closed() : -1, story.trail()));
        }
    }

    /** The button on the missions page. */
    public static void trace(ServerPlayer player) {
        StoryProgress story = of(player);
        if (story == null || !CommonConfig.STORY.get() || !player.isAlive() || player.isSpectator()) {
            return;
        }

        Chapter chapter = story.chapter();
        if (chapter == null || !chapter.traceable()) {
            Vesper.say(player, Component.translatable("story.starkarmory.trace.nothing"), false);
        } else if (!story.mayTrace(player.level().getGameTime())) {
            Vesper.say(player, Component.translatable("story.starkarmory.trace.wait"), true);
        } else if (chapter == Chapter.THEFT) {
            chase(player);
        } else {
            locate(player, story, chapter == Chapter.OUTPOST ? BaseKind.OUTPOST : chapter == Chapter.FACTORY ? BaseKind.FACTORY : BaseKind.PLATFORM);
        }
    }

    /** Lures the thief out, far from anything the player has built for the suits. */
    @Nullable
    public static AcheronScout chase(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            Vesper.say(player, Component.translatable("story.starkarmory.peaceful"), true);
        } else if (level.dimension() != Level.OVERWORLD) {
            Vesper.say(player, Component.translatable("story.starkarmory.trace.dimension"), true);
        } else if (nearHome(player)) {
            Vesper.say(player, Component.translatable("story.starkarmory.thief.home", CommonConfig.HOME_DISTANCE.get()), true);
        } else if (!level.getEntities(ModEntities.ACHERON_SCOUT.get(), scout -> scout.isAlive() && scout.robbed(player)).isEmpty()) {
            Vesper.say(player, Component.translatable("story.starkarmory.thief.already"), false);
        } else {
            Vec3 ahead = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(THIEF_AHEAD));
            BlockPos ground = level.getHeightmapPos(Types.MOTION_BLOCKING, BlockPos.containing(ahead));
            Vesper.say(player, Component.translatable("story.starkarmory.thief.found"), true);
            return AcheronScout.thief(player, new Vec3(ahead.x, Math.max(ground.getY(), player.getY() - 10.0) + 6.0, ahead.z));
        }

        return null;
    }

    public static boolean nearHome(ServerPlayer player) {
        int range = CommonConfig.HOME_DISTANCE.get();
        for (ArmoryRecord record : ArmorySavedData.get(player.server).owned(player.getUUID())) {
            GlobalPos home = record.home();
            if (home != null && home.dimension() == player.level().dimension() && home.pos().closerToCenterThan(player.position(), range)) {
                return true;
            }
        }

        BlockPos bed = player.getRespawnPosition();
        return bed != null && player.getRespawnDimension() == player.level().dimension() && bed.closerToCenterThan(player.position(), range);
    }

    private static void locate(ServerPlayer player, StoryProgress story, BaseKind kind) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD) {
            Vesper.say(player, Component.translatable("story.starkarmory.trace.dimension"), true);
            return;
        }

        BlockPos found = level.findNearestMapStructure(kind.tag(), player.blockPosition(), SEARCH, false);
        if (found == null) {
            Vesper.say(player, Component.translatable("story.starkarmory.trace.none"), true);
            return;
        }

        story.setTrail(found);
        int distance = (int)Math.sqrt(player.blockPosition().distToLowCornerSqr(found.getX(), player.getY(), found.getZ()));
        voice(player, Component.translatable("story.starkarmory.trace." + kind.id(), found.getX(), found.getZ(), distance));
        sync(player);
    }
}

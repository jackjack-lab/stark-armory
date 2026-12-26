package com.starksolution.gametest;

import com.starksolution.energy.ChestReactor;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.ability.AbilityManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import com.mojang.authlib.GameProfile;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.registries.ForgeRegistries;

final class TestSuits {
    /** How many running tests need each chunk. */
    private static final Map<ChunkPos, Integer> HELD = new HashMap<>();

    private TestSuits() {
    }

    /** A server player with a silent connection, really present in the level. */
    static ServerPlayer player(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(id, "t" + id.toString().substring(0, 8)));
        player.setPos(helper.absoluteVec(Vec3.ZERO));
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    /** Forge's fake players refuse to ride anything; this one only borrows their silent connection. */
    static ServerPlayer rider(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        GameProfile profile = new GameProfile(id, "r" + id.toString().substring(0, 8));
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile);
        player.connection = new FakePlayer(helper.getLevel(), profile).connection;
        player.setPos(helper.absoluteVec(Vec3.ZERO));
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    /** A place of its own, far from the other tests and low enough for blocks to exist. */
    static Vec3 remote(GameTestHelper helper, int index) {
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 0.0, 2.5));
        Vec3 origin = new Vec3(at.x, 120.0, at.z + 400.0 + index * 200.0);
        keepLoaded(helper, origin);
        return origin;
    }

    static void keepLoaded(GameTestHelper helper, Vec3 center) {
        ChunkPos middle = new ChunkPos(BlockPos.containing(center));
        ChunkPos.rangeClosed(middle, 4).forEach(pos -> {
            // The saved world remembers forced chunks but the test server does not load them: only a fresh order counts.
            helper.getLevel().setChunkForced(pos.x, pos.z, false);
            helper.getLevel().setChunkForced(pos.x, pos.z, true);
            HELD.merge(pos, 1, Integer::sum);
        });
        whenPassed(helper, () -> ChunkPos.rangeClosed(middle, 4).forEach(pos -> {
            // Tests may share a place: the last one lets it go, or the server fills up with places nobody needs.
            if (HELD.merge(pos, -1, Integer::sum) <= 0) {
                HELD.remove(pos);
                helper.getLevel().setChunkForced(pos.x, pos.z, false);
            }
        }));
    }

    private static void whenPassed(GameTestHelper helper, Runnable action) {
        try {
            Field field = GameTestHelper.class.getDeclaredField("testInfo");
            field.setAccessible(true);
            ((GameTestInfo) field.get(helper)).addListener(new GameTestListener() {
                @Override
                public void testStructureLoaded(GameTestInfo test) {
                }

                @Override
                public void testPassed(GameTestInfo test) {
                    action.run();
                }

                @Override
                public void testFailed(GameTestInfo test) {
                }
            });
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static boolean areaTicking(GameTestHelper helper, Vec3 center) {
        ChunkPos middle = new ChunkPos(BlockPos.containing(center));
        return ChunkPos.rangeClosed(middle, 3).allMatch(pos -> helper.getLevel().isPositionEntityTicking(pos.getWorldPosition()));
    }

    /** Whether the light of everything placed until the first call is there; the engine does not count what still waits in its queue. */
    static java.util.function.BooleanSupplier lit(GameTestHelper helper, Vec3... centers) {
        java.util.List<java.util.concurrent.CompletableFuture<?>> waiting = new java.util.ArrayList<>();
        return () -> {
            if (waiting.isEmpty()) {
                for (Vec3 center : centers) {
                    ChunkPos.rangeClosed(new ChunkPos(BlockPos.containing(center)), 4)
                        // For a chunk that already has its light this only comes back once its queue is done.
                        .forEach(pos -> waiting.add(helper.getLevel().getChunkSource().getLightEngine().lightChunk(helper.getLevel().getChunk(pos.x, pos.z), true)));
                }
            }

            return waiting.stream().allMatch(java.util.concurrent.CompletableFuture::isDone);
        };
    }

    /** Fake players do not tick by themselves; the level only counts their age. */
    static void tick(ServerPlayer player) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
    }

    /** A full suit, high above the test area and looking at a target that neither moves nor wears armor. */
    static ServerPlayer duelist(GameTestHelper helper, String suit, double height) {
        ServerPlayer player = player(helper);
        player.setPos(helper.absoluteVec(new Vec3(0.5, height, 0.5)));
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        player.setXRot(0.0F);
        wear(player, suit(suit), SuitPiece.BODY.toArray(new SuitPiece[0]));
        return player;
    }

    static Ravager target(ServerPlayer player, double ahead, double aside) {
        Ravager target = EntityType.RAVAGER.create(player.level());
        target.setNoAi(true);
        target.setNoGravity(true);
        target.setSilent(true);
        target.setPos(player.getX() + aside, player.getY(), player.getZ() + ahead);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        target.setHealth(1000.0F);
        player.level().addFreshEntity(target);
        return target;
    }

    static float lost(LivingEntity target) {
        return target.getMaxHealth() - target.getHealth();
    }

    static void use(ServerPlayer player, String ability, int... targets) {
        AbilityManager.onInput(player, new ResourceLocation("starkarmory", ability), true, targets);
    }

    static SuitDefinition suit(String id) {
        SuitDefinition suit = ModSuits.byId(id);
        if (suit == null) {
            throw new GameTestAssertException("no suit " + id);
        }

        return suit;
    }

    static NonNullList<ItemStack> items(SuitDefinition suit) {
        NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);

        for (Item item : ForgeRegistries.ITEMS) {
            if (item instanceof SuitArmorItem armor && armor.definition() == suit) {
                items.set(SuitRack.index(armor.getEquipmentSlot()), new ItemStack(item));
            }
        }

        return items;
    }

    /** Puts on exactly the given pieces. */
    static void wear(LivingEntity wearer, SuitDefinition suit, SuitPiece... pieces) {
        if (suit.nanotech() && wearer instanceof ServerPlayer player) {
            StarkPlayerData.get(player).ifPresent(data -> data.reactor().install(ChestReactor.CLEAN_LEVEL, Integer.MAX_VALUE));
        }
        NonNullList<ItemStack> items = items(suit);
        if (com.starksolution.suit.NanoReactors.applies(suit) && wearer instanceof ServerPlayer player) {
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                player.setItemSlot(slot, ItemStack.EMPTY);
            }
            ChestReactor reactor = com.starksolution.suit.NanoReactors.reactor(player);
            check(com.starksolution.suit.NanoReactors.install(player, new ItemStack(com.starksolution.registry.ModItems.nanoReactor(suit))), "the reactor went into the chest");
            reactor.setEnergy(Integer.MAX_VALUE);
            items = reactor.takeOut();
            com.starksolution.armory.ArmorySavedData.get(player.server).get(reactor.nanoId()).setWorn(player.getUUID(), player.level().dimension(), player.blockPosition());
        }

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = items.get(SuitRack.index(slot));
            SuitAssembly.clear(stack);
            boolean used = false;

            for (SuitPiece piece : pieces) {
                if (piece.covers(slot)) {
                    SuitAssembly.attach(stack, slot, piece);
                    used = true;
                }
            }

            wearer.setItemSlot(slot, used ? stack : ItemStack.EMPTY);
        }
    }

    static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }

    static void near(double expected, double actual, String what) {
        check(Math.abs(expected - actual) < 1.0E-3, what + ": expected " + expected + ", got " + actual);
    }
}

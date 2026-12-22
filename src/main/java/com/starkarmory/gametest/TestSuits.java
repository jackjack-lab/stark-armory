package com.starkarmory.gametest;

import com.mojang.authlib.GameProfile;
import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.recall.SuitAssembly;
import com.starkarmory.recall.SuitPiece;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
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

    static void keepLoaded(GameTestHelper helper, Vec3 center) {
        ChunkPos middle = new ChunkPos(BlockPos.containing(center));
        ChunkPos.rangeClosed(middle, 4).forEach(pos -> helper.getLevel().setChunkForced(pos.x, pos.z, true));
    }

    static boolean areaTicking(GameTestHelper helper, Vec3 center) {
        ChunkPos middle = new ChunkPos(BlockPos.containing(center));
        return ChunkPos.rangeClosed(middle, 3).allMatch(pos -> helper.getLevel().isPositionEntityTicking(pos.getWorldPosition()));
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
        NonNullList<ItemStack> items = items(suit);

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

package com.starksolution.dressing;

import com.starksolution.suit.NanoReactors;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Moves single pieces between a rack and a body. What is on the body half built follows the rules of partial suits. */
public final class Fitter {
    /** Boots, legs, chest, arms, helmet: pieces of the same step go on together. */
    public static final List<List<SuitPiece>> ORDER = List.of(
        List.of(SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT),
        List.of(SuitPiece.LEFT_LEG, SuitPiece.RIGHT_LEG),
        List.of(SuitPiece.CHEST),
        List.of(SuitPiece.LEFT_ARM, SuitPiece.RIGHT_ARM),
        List.of(SuitPiece.HELMET)
    );

    private Fitter() {
    }

    private static ItemStack stack(Player player, SuitPiece piece, @Nullable SuitDefinition suit) {
        ItemStack stack = player.getItemBySlot(piece.slots()[0]);
        return stack.getItem() instanceof SuitArmorItem item && (suit == null || item.definition() == suit) ? stack : ItemStack.EMPTY;
    }

    /** The suit the player has on, whole or in part. */
    @Nullable
    public static SuitDefinition suitOn(Player player) {
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            SuitDefinition suit = SuitArmorItem.suitIn(player, slot);
            if (suit != null && !NanoReactors.applies(suit)) {
                return suit;
            }
        }

        return null;
    }

    public static boolean halfBuilt(Player player) {
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof SuitArmorItem && !SuitAssembly.isComplete(stack)) {
                return true;
            }
        }

        return false;
    }

    /** Pieces of the suit now on the body. */
    public static int on(Player player, SuitDefinition suit) {
        int mask = 0;
        for (SuitPiece piece : SuitPiece.BODY) {
            ItemStack stack = stack(player, piece, suit);
            if (!stack.isEmpty() && SuitAssembly.has(stack, piece.slots()[0], piece)) {
                mask |= piece.bit();
            }
        }

        return mask;
    }

    /** Pieces of any suit but this one, as far as machines can take them off. */
    public static int others(Player player, @Nullable SuitDefinition but) {
        int mask = 0;
        for (SuitPiece piece : SuitPiece.BODY) {
            EquipmentSlot slot = piece.slots()[0];
            ItemStack worn = stack(player, piece, null);
            if (worn.getItem() instanceof SuitArmorItem item && item.definition() != but && !NanoReactors.applies(item.definition()) && SuitAssembly.has(worn, slot, piece)) {
                mask |= piece.bit();
            }
        }

        return mask;
    }

    /** Pieces that can still go on: those in the rack and those missing from half built parts. */
    public static int missing(Player player, SuitRack rack, SuitDefinition suit) {
        int mask = 0;
        for (SuitPiece piece : SuitPiece.BODY) {
            EquipmentSlot slot = piece.slots()[0];
            ItemStack worn = stack(player, piece, suit);
            boolean racked = rack.get(slot).getItem() instanceof SuitArmorItem item && item.definition() == suit;
            if (racked || !worn.isEmpty() && !SuitAssembly.has(worn, slot, piece)) {
                mask |= piece.bit();
            }
        }

        return mask;
    }

    public static boolean attach(Player player, SuitRack rack, SuitDefinition suit, SuitPiece piece) {
        EquipmentSlot slot = piece.slots()[0];
        ItemStack worn = stack(player, piece, suit);
        ItemStack racked = rack.get(slot);
        if (worn.isEmpty() || SuitAssembly.isComplete(worn)) {
            if (NanoReactors.worn(player) || !(racked.getItem() instanceof SuitArmorItem item) || item.definition() != suit) {
                return false;
            }

            SuitAssembly.clear(racked);
            rack.dressPiece(player, slot);
            worn = racked;
        }

        SuitAssembly.attach(worn, slot, piece);
        return true;
    }

    /** Takes a piece off; the part goes to the store when its last piece is gone, to the player's hands if there is no room. */
    public static boolean detach(Player player, SuitPiece piece, Predicate<ItemStack> store) {
        EquipmentSlot slot = piece.slots()[0];
        ItemStack worn = stack(player, piece, null);
        if (worn.isEmpty() || !SuitAssembly.has(worn, slot, piece)) {
            return false;
        }

        if (SuitAssembly.detach(worn, slot, piece)) {
            player.setItemSlot(slot, ItemStack.EMPTY);
            SuitAssembly.markComplete(worn);
            if (!store.test(worn)) {
                SuitDamage.giveOrDrop(player, worn);
            }
        }

        return true;
    }
}

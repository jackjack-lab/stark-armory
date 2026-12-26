package com.starksolution.block.entity;

import com.starksolution.suit.NanoReactors;
import com.starksolution.armory.SuitIds;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class SuitRack {
    public static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(4, ItemStack.EMPTY);
    private final Runnable onChange;

    public SuitRack(Runnable onChange) {
        this.onChange = onChange;
    }

    public static int index(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            default -> 3;
        };
    }

    public ItemStack get(EquipmentSlot slot) {
        return this.stacks.get(index(slot));
    }

    public void set(EquipmentSlot slot, ItemStack stack) {
        this.stacks.set(index(slot), stack);
        this.onChange.run();
    }

    public NonNullList<ItemStack> stacks() {
        return this.stacks;
    }

    public boolean isEmpty() {
        return this.stacks.stream().allMatch(ItemStack::isEmpty);
    }

    public boolean isComplete() {
        SuitDefinition suit = this.suit();
        if (suit == null) {
            return false;
        }

        for (ItemStack stack : this.stacks) {
            if (!(stack.getItem() instanceof SuitArmorItem item) || item.definition() != suit) {
                return false;
            }
        }

        return true;
    }

    @Nullable
    public SuitDefinition suit() {
        for (ItemStack stack : this.stacks) {
            if (stack.getItem() instanceof SuitArmorItem item) {
                return item.definition();
            }
        }

        return null;
    }

    public boolean accepts(ItemStack stack) {
        if (!(stack.getItem() instanceof SuitArmorItem item) || NanoReactors.applies(item.definition())) {
            return false;
        } else {
            SuitDefinition var5 = this.suit();
            if (this.get(item.getEquipmentSlot()).isEmpty() && (var5 == null || var5 == item.definition())) {
                if (this.isEmpty()) {
                    return true;
                }

                UUID held = SuitIds.any(this.stacks);
                return Objects.equals(held, SuitIds.get(stack));
            } else {
                return false;
            }
        }
    }

    public boolean insert(ItemStack stack) {
        if (!this.accepts(stack)) {
            return false;
        }

        SuitArmorItem item = (SuitArmorItem)stack.getItem();
        this.set(item.getEquipmentSlot(), stack.split(1));
        return true;
    }

    /** A nanotech reactor shows the suit it holds; also brings suits from before the reactors up to date. */
    public void show(SuitDefinition suit, List<ItemStack> pieces) {
        NonNullList<ItemStack> all = NanoReactors.assembled(suit, pieces);
        for (int i = 0; i < 4; i++) {
            this.stacks.set(i, all.get(i));
        }
        this.onChange.run();
    }

    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();

        for (int i = 0; i < this.stacks.size(); i++) {
            if (!this.stacks.get(i).isEmpty()) {
                taken.add(this.stacks.get(i));
            }

            this.stacks.set(i, ItemStack.EMPTY);
        }

        this.onChange.run();
        return taken;
    }

    public boolean dressPiece(Player player, EquipmentSlot slot) {
        ItemStack piece = this.get(slot);
        if (piece.isEmpty() || NanoReactors.worn(player) || NanoReactors.isPiece(piece)) {
            return false;
        }

        ItemStack worn = player.getItemBySlot(slot);
        player.setItemSlot(slot, piece);
        this.stacks.set(index(slot), ItemStack.EMPTY);
        if (!worn.isEmpty()) {
            SuitDamage.giveOrDrop(player, worn);
        }

        this.onChange.run();
        return true;
    }

    public int dress(Player player) {
        int moved = 0;

        for (EquipmentSlot slot : SLOTS) {
            if (this.dressPiece(player, slot)) {
                moved++;
            }
        }

        return moved;
    }

    public boolean undressPiece(Player player, EquipmentSlot slot, SuitDefinition suit) {
        ItemStack worn = player.getItemBySlot(slot);
        if (worn.getItem() instanceof SuitArmorItem item && !NanoReactors.applies(suit) && item.definition() == suit && this.get(slot).isEmpty()) {
            this.stacks.set(index(slot), worn);
            player.setItemSlot(slot, ItemStack.EMPTY);
            this.onChange.run();
            return true;
        } else {
            return false;
        }
    }

    public int undress(Player player) {
        if (!this.isEmpty()) {
            return 0;
        }

        SuitDefinition suit = SuitArmorItem.suitIn(player, EquipmentSlot.CHEST);
        if (suit == null) {
            suit = SuitArmorItem.suitIn(player, EquipmentSlot.HEAD);
        }

        if (suit == null) {
            return 0;
        }

        int moved = 0;

        for (EquipmentSlot slot : SLOTS) {
            if (this.undressPiece(player, slot, suit)) {
                moved++;
            }
        }

        return moved;
    }

    public void save(CompoundTag tag) {
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = this.get(slot);
            if (!stack.isEmpty()) {
                tag.put(slot.getName(), stack.save(new CompoundTag()));
            }
        }
    }

    public void load(CompoundTag tag) {
        for (EquipmentSlot slot : SLOTS) {
            this.stacks.set(index(slot), tag.contains(slot.getName()) ? ItemStack.of(tag.getCompound(slot.getName())) : ItemStack.EMPTY);
        }
    }
}

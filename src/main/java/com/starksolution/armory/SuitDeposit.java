package com.starksolution.armory;

import net.minecraft.network.chat.Component;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Suits and pieces that found no free case: they are kept with the armory, outside every world, until the owner takes them back. */
public record SuitDeposit(UUID id, UUID owner, @Nullable UUID record, List<ItemStack> pieces, long ready) {
    /** Instead of an entry, in a request from the screen: load minerals. */
    public static final UUID MINERALS = new UUID(0L, 0L);

    public String suitId() {
        for (ItemStack stack : this.pieces) {
            if (stack.getItem() instanceof SuitArmorItem item) {
                return item.definition().id();
            }
        }

        return "";
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", this.id);
        tag.putUUID("Owner", this.owner);
        if (this.record != null) {
            tag.putUUID("Record", this.record);
        }

        ListTag list = new ListTag();
        this.pieces.forEach(stack -> list.add(stack.save(new CompoundTag())));
        tag.put("Pieces", list);
        tag.putLong("Ready", this.ready);
        return tag;
    }

    @Nullable
    public static SuitDeposit load(CompoundTag tag) {
        if (!tag.hasUUID("Id") || !tag.hasUUID("Owner")) {
            return null;
        }

        List<ItemStack> pieces = new ArrayList<>();
        ListTag list = tag.getList("Pieces", 10);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.of(list.getCompound(i));
            if (!stack.isEmpty()) {
                pieces.add(stack);
            }
        }

        return new SuitDeposit(tag.getUUID("Id"), tag.getUUID("Owner"), tag.hasUUID("Record") ? tag.getUUID("Record") : null, pieces, tag.getLong("Ready"));
    }

    /** What the owner's screen shows. */
    public Line line() {
        return this.line(0);
    }

    /** @param wait ticks before it can leave */
    public Line line(int wait) {
        int energy = 0;
        float integrity = 0.0F;
        for (ItemStack stack : this.pieces) {
            integrity += SuitIntegrity.ratio(stack) / this.pieces.size();
            if (stack.getItem() instanceof SuitArmorItem item && item.getEquipmentSlot() == EquipmentSlot.CHEST) {
                energy = Math.round(SuitEnergy.ratio(stack) * 1000.0F);
            }
        }

        return new Line(this.id, this.suitId(), this.pieces.size(), energy, Math.round(integrity * 1000.0F), this.record != null && this.pieces.size() == SuitRack.SLOTS.length, Component.empty(), wait);
    }

    /** {@link #where} is empty in the deposit; otherwise the pieces are there and can be called back. */
    public record Line(UUID id, String suitId, int pieces, int energy, int integrity, boolean whole, Component where, int delay) {
        public Line(UUID id, String suitId, int pieces, int energy, int integrity, boolean whole, Component where) {
            this(id, suitId, pieces, energy, integrity, whole, where, 0);
        }

        public boolean away() {
            return !this.where.getString().isEmpty();
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeUUID(this.id);
            buf.writeUtf(this.suitId);
            buf.writeVarInt(this.pieces);
            buf.writeVarInt(this.energy);
            buf.writeVarInt(this.integrity);
            buf.writeBoolean(this.whole);
            buf.writeComponent(this.where);
            buf.writeVarInt(this.delay);
        }

        public static Line read(FriendlyByteBuf buf) {
            return new Line(buf.readUUID(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readComponent(), buf.readVarInt());
        }
    }
}

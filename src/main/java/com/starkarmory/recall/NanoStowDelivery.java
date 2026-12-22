package com.starkarmory.recall;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.item.NanoHousingItem;
import com.starkarmory.suit.DeployType;
import com.starkarmory.suit.SuitDamage;
import com.starkarmory.suit.SuitDefinition;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class NanoStowDelivery extends Delivery {
    private static final SuitPiece[] ORDER = new SuitPiece[]{
        SuitPiece.HELMET,
        SuitPiece.LEFT_LEG,
        SuitPiece.RIGHT_LEG,
        SuitPiece.LEFT_GLOVE,
        SuitPiece.RIGHT_GLOVE,
        SuitPiece.LEFT_ARM,
        SuitPiece.RIGHT_ARM,
        SuitPiece.CHEST
    };
    private static final int STEP = 2;
    public static final int RETRACT_TICKS = 4;
    private final UUID wearerId;
    private final NonNullList<ItemStack> items;
    private final boolean[] owned = new boolean[4];
    private int next;
    private int gone;

    public NanoStowDelivery(ServerLevel level, UUID recordId, ServerPlayer wearer, NonNullList<ItemStack> items) {
        super(level, recordId);
        this.wearerId = wearer.getUUID();
        this.items = items;
    }

    @Override
    protected void update() {
        ServerPlayer wearer = this.wearer();
        if (wearer == null) {
            this.finishNow();
        } else {
            while (this.next < ORDER.length && this.age >= 2 + this.next * 2) {
                SuitPiece piece = ORDER[this.next++];

                for (EquipmentSlot slot : piece.slots()) {
                    ItemStack ours = this.items.get(SuitRack.index(slot));
                    if (wearer.getItemBySlot(slot) != ours) {
                        this.finishNow();
                        return;
                    }

                    SuitAssembly.setRetracting(ours, piece, true);
                }

                RecallFx.nano(this.level, wearer, piece, false);
            }

            while (this.gone < this.next && this.age >= 2 + this.gone * 2 + 4) {
                SuitPiece piece = ORDER[this.gone++];

                for (EquipmentSlot slot : piece.slots()) {
                    int index = SuitRack.index(slot);
                    ItemStack ours = this.items.get(index);
                    if (wearer.getItemBySlot(slot) != ours) {
                        this.finishNow();
                        return;
                    }

                    SuitAssembly.setRetracting(ours, piece, false);
                    if (SuitAssembly.detach(ours, slot, piece)) {
                        wearer.setItemSlot(slot, ItemStack.EMPTY);
                        this.owned[index] = true;
                    }
                }
            }

            if (this.gone >= ORDER.length) {
                this.stow(wearer);
            }
        }
    }

    private void stow(ServerPlayer wearer) {
        for (ItemStack stack : this.items) {
            SuitAssembly.markComplete(stack);
        }

        ArmorySavedData data = ArmorySavedData.get(this.level.getServer());
        ArmoryRecord record = data.get(this.recordId);
        if (record != null) {
            record.setStowed(wearer.getUUID(), wearer.level().dimension(), wearer.blockPosition(), this.items);
            data.changed(record);
            SuitDefinition suit = record.suit();
            if (suit != null && suit.deployType() != DeployType.EXTREMIS) {
                ItemStack housing = NanoHousingItem.create(record.id(), suit);
                if (wearer.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
                    wearer.setItemSlot(EquipmentSlot.CHEST, housing);
                } else {
                    SuitDamage.giveOrDrop(wearer, housing);
                }
            }
        }

        RecallFx.hud(wearer, Component.translatable("hud.starkarmory.nano_stowed"), false);
        this.finish();
    }

    @Override
    public void finishNow() {
        ServerPlayer wearer = this.wearer();
        boolean all = true;

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            int index = SuitRack.index(slot);
            if (!this.owned[index] && wearer != null && wearer.getItemBySlot(slot) == this.items.get(index)) {
                wearer.setItemSlot(slot, ItemStack.EMPTY);
                this.owned[index] = true;
            }

            all &= this.owned[index];
        }

        if (all && wearer != null) {
            this.stow(wearer);
        } else {
            for (int i = 0; i < 4; i++) {
                ItemStack stack = this.items.get(i);
                SuitAssembly.markComplete(stack);
                if (this.owned[i] && wearer != null) {
                    SuitDamage.giveOrDrop(wearer, stack);
                }
            }

            ArmorySavedData data = ArmorySavedData.get(this.level.getServer());
            ArmoryRecord record = data.get(this.recordId);
            if (record != null && wearer != null) {
                record.setLoose(wearer.level().dimension(), wearer.blockPosition());
                data.changed(record);
            }

            this.finish();
        }
    }

    @Nullable
    private ServerPlayer wearer() {
        return this.level.getServer().getPlayerList().getPlayer(this.wearerId);
    }

    @Override
    public boolean involves(Entity entity) {
        return entity.getUUID().equals(this.wearerId);
    }
}

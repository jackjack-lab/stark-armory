package com.starksolution.recall;

import java.util.List;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.Homecoming;
import com.starksolution.suit.NanoReactors;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.suit.SuitDamage;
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
        SuitPiece.LEFT_BOOT,
        SuitPiece.RIGHT_BOOT,
        SuitPiece.LEFT_LEG,
        SuitPiece.RIGHT_LEG,
        SuitPiece.LEFT_ARM,
        SuitPiece.RIGHT_ARM,
        SuitPiece.CHEST
    };
    private static final int START = 2;
    private final UUID wearerId;
    private final NonNullList<ItemStack> items;
    private final boolean[] owned = new boolean[4];
    private boolean melting;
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
            if (!this.melting && this.age >= START) {
                this.melting = true;

                for (SuitPiece piece : ORDER) {
                    for (EquipmentSlot slot : piece.slots()) {
                        ItemStack ours = this.items.get(SuitRack.index(slot));
                        if (wearer.getItemBySlot(slot) != ours) {
                            this.finishNow();
                            return;
                        }

                        SuitAssembly.setRetracting(ours, piece, true);
                    }
                }

                RecallFx.nanoSuit(this.level, wearer, false);
            }

            while (this.melting && this.gone < ORDER.length && this.age >= START + NanoTiming.detachTick(ORDER[this.gone])) {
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
            if (NanoReactors.applies(record.suit())) {
                Homecoming.suit(this.level.getServer(), record, this.items);
            } else {
                record.setStowed(wearer.getUUID(), wearer.level().dimension(), wearer.blockPosition(), this.items);
                data.changed(record);
            }
        }

        RecallFx.hud(wearer, Component.translatable(SuitEnergy.get(wearer) <= 0 ? "hud.starkarmory.nano_reserve" : "hud.starkarmory.nano_stowed"), false);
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
            ArmorySavedData data = ArmorySavedData.get(this.level.getServer());
            ArmoryRecord record = data.get(this.recordId);
            boolean nano = record != null && NanoReactors.applies(record.suit());
            for (int i = 0; i < 4; i++) {
                ItemStack stack = this.items.get(i);
                SuitAssembly.markComplete(stack);
                if (nano && this.owned[i]) {
                    Homecoming.pieces(this.level.getServer(), record.owner(), record, List.of(stack));
                } else if (this.owned[i] && wearer != null) {
                    SuitDamage.giveOrDrop(wearer, stack);
                }
            }

            if (record != null && wearer != null && record.state() != ArmoryState.STOWED) {
                record.setLoose(wearer.level().dimension(), wearer.blockPosition());
                data.changed(record);
            }

            this.finish();
        }
    }

    @Nullable
    private ServerPlayer wearer() {
        if (this.level.getEntity(this.wearerId) instanceof ServerPlayer player) {
            return player;
        }

        return this.level.getServer().getPlayerList().getPlayer(this.wearerId);
    }

    @Override
    public boolean involves(Entity entity) {
        return entity.getUUID().equals(this.wearerId);
    }
}

package com.starkarmory.recall;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.Homecoming;
import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.entity.SuitPieceEntity;
import com.starkarmory.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ReturnDelivery extends Delivery {
    private static final SuitPiece[] ORDER = new SuitPiece[]{
        SuitPiece.HELMET,
        SuitPiece.CHEST,
        SuitPiece.RIGHT_ARM,
        SuitPiece.LEFT_ARM,
        SuitPiece.RIGHT_LEG,
        SuitPiece.LEFT_LEG,
        SuitPiece.RIGHT_BOOT,
        SuitPiece.LEFT_BOOT
    };
    private static final int STEP = 4;
    private static final int MAX_FLIGHT = 140;
    private static final double VISIBLE_HOME = 160.0;
    private static final double FLY_OFF = 64.0;
    private final UUID wearerId;
    private final SuitDefinition suit;
    private final GlobalPos home;
    private final NonNullList<ItemStack> items;
    private final boolean[] owned = new boolean[4];
    private final List<ReturnDelivery.Outbound> outbound = new ArrayList<>();
    private Vec3 lastSeen;

    public ReturnDelivery(ServerLevel level, UUID recordId, LivingEntity wearer, SuitDefinition suit, GlobalPos home, NonNullList<ItemStack> items) {
        super(level, recordId);
        this.wearerId = wearer.getUUID();
        this.suit = suit;
        this.home = home;
        this.items = items;
        this.lastSeen = wearer.position();

        for (int i = 0; i < ORDER.length; i++) {
            this.outbound.add(new ReturnDelivery.Outbound(ORDER[i], 2 + i * 4));
        }
    }

    @Override
    protected void update() {
        LivingEntity wearer = this.wearer();
        if (wearer != null) {
            this.lastSeen = wearer.position();
        }

        for (ReturnDelivery.Outbound out : this.outbound) {
            if (!out.done) {
                if (!out.gone) {
                    if (this.age >= out.leaveAt && (wearer == null || !this.leave(wearer, out))) {
                        this.finishNow();
                        return;
                    }
                } else {
                    SuitPieceEntity entity = out.entity;
                    if (entity != null && !entity.isRemoved() && !entity.arrived() && this.age - out.launchedAt <= 140) {
                        ReturnDelivery.Target target = this.target(out.piece);
                        entity.plan(target.point, target.yaw, target.lockable);
                    } else {
                        if (entity != null) {
                            entity.discard();
                        }

                        out.done = true;
                    }
                }
            }
        }

        if (this.outbound.stream().allMatch(outx -> outx.done)) {
            this.arriveHome();
        }
    }

    private boolean leave(LivingEntity wearer, ReturnDelivery.Outbound out) {
        Vec3 from = out.piece.anchor(wearer);

        for (EquipmentSlot slot : out.piece.slots()) {
            int index = SuitRack.index(slot);
            ItemStack ours = this.items.get(index);
            if (wearer.getItemBySlot(slot) != ours) {
                return false;
            }

            if (SuitAssembly.detach(ours, slot, out.piece)) {
                wearer.setItemSlot(slot, ItemStack.EMPTY);
                this.owned[index] = true;
            }
        }

        RecallFx.release(this.level, wearer, out.piece);
        ReturnDelivery.Target target = this.target(out.piece);
        Vec3 toward = target.point.subtract(from);
        Vec3 velocity = new Vec3(0.0, 0.35, 0.0).add(toward.lengthSqr() > 1.0E-4 ? toward.normalize().scale(0.25) : Vec3.ZERO);
        SuitPieceEntity entity = SuitPieceEntity.create(this.level, this.suit, out.piece, from, velocity, wearer.yBodyRot).people(this.wearerId, this.wearerId);
        entity.plan(target.point, target.yaw, target.lockable);
        this.level.addFreshEntity(entity);
        out.entity = entity;
        out.launchedAt = this.age;
        out.gone = true;
        return true;
    }

    private ReturnDelivery.Target target(SuitPiece piece) {
        Vec3 feet = CaseReturn.displayFeet(this.level, this.home, this.lastSeen, 160.0);
        if (feet != null) {
            float yaw = CaseReturn.displayYaw(this.level, this.home);
            return new ReturnDelivery.Target(piece.anchor(feet, yaw), yaw, true);
        } else {
            return new ReturnDelivery.Target(CaseReturn.offTowards(this.level, this.home, this.lastSeen, 64.0), 0.0F, false);
        }
    }

    private void arriveHome() {
        CaseReturn.store(this.level.getServer(), ArmorySavedData.get(this.level.getServer()).get(this.recordId), this.home, this.items);
        this.finish();
    }

    @Override
    public void finishNow() {
        LivingEntity wearer = this.wearer();

        for (ReturnDelivery.Outbound out : this.outbound) {
            if (out.entity != null) {
                out.entity.release();
            }

            out.done = true;
        }

        boolean all = true;

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            int index = SuitRack.index(slot);
            ItemStack ours = this.items.get(index);
            if (!this.owned[index] && wearer != null && wearer.getItemBySlot(slot) == ours) {
                wearer.setItemSlot(slot, ItemStack.EMPTY);
                this.owned[index] = true;
            }

            all &= this.owned[index];
        }

        if (all) {
            this.arriveHome();
        } else {
            NonNullList<ItemStack> ours = NonNullList.withSize(4, ItemStack.EMPTY);
            for (int i = 0; i < 4; i++) {
                SuitAssembly.markComplete(this.items.get(i));
                if (this.owned[i]) {
                    ours.set(i, this.items.get(i));
                }
            }

            ArmorySavedData data = ArmorySavedData.get(this.level.getServer());
            ArmoryRecord record = data.get(this.recordId);
            if (record != null) {
                record.setLoose(this.level.dimension(), BlockPos.containing(this.lastSeen));
                data.changed(record);
                Homecoming.pieces(this.level.getServer(), record.owner(), record, ours);
            } else {
                ours.forEach(stack -> Containers.dropItemStack(this.level, this.lastSeen.x, this.lastSeen.y, this.lastSeen.z, stack));
            }

            this.finish();
        }
    }

    @Nullable
    private LivingEntity wearer() {
        return this.level.getEntity(this.wearerId) instanceof LivingEntity living ? living : null;
    }

    @Override
    public boolean involves(Entity entity) {
        return entity.getUUID().equals(this.wearerId);
    }

    private static final class Outbound {
        final SuitPiece piece;
        final int leaveAt;
        @Nullable
        SuitPieceEntity entity;
        int launchedAt;
        boolean gone;
        boolean done;

        Outbound(SuitPiece piece, int leaveAt) {
            this.piece = piece;
            this.leaveAt = leaveAt;
        }
    }

    private record Target(Vec3 point, float yaw, boolean lockable) {
    }
}

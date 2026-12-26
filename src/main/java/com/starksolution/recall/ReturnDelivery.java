package com.starksolution.recall;

import com.starksolution.config.CommonConfig;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.Homecoming;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.suit.SuitDefinition;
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
    /** From here on a piece is inside the case and nothing holds it back. */
    private static final double DOOR = 3.5;
    /** The whole suit stands there for a moment before the case takes it. */
    private static final int CLOSE_TICKS = 5;
    /** So long the pieces stay on after that: the suit in the case is not drawn at once. */
    private static final int FADE_TICKS = 3;
    @Nullable
    private final UUID wearerId;
    private int wholeAt = -1;
    private int nextIn;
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

    /** A suit that comes home by itself takes itself apart in front of its case. */
    public ReturnDelivery(ServerLevel level, SuitShellEntity shell, GlobalPos home) {
        super(level, shell.recordId());
        this.wearerId = null;
        this.suit = shell.suit();
        this.home = home;
        this.lastSeen = shell.position();
        this.items = shell.takeItems();
        java.util.Arrays.fill(this.owned, true);
        for (int i = 0; i < ORDER.length; i++) {
            ReturnDelivery.Outbound out = new ReturnDelivery.Outbound(ORDER[i], 2 + i * STEP);
            Vec3 from = out.piece.anchor(shell);
            out.entity = SuitPieceEntity.create(level, this.suit, out.piece, from, shell.getDeltaMovement(), shell.yBodyRot).harmless();
            out.entity.plan(from, shell.yBodyRot, false);
            level.addFreshEntity(out.entity);
            this.outbound.add(out);
        }
    }

    @Override
    protected void update() {
        LivingEntity wearer = this.wearer();
        if (wearer != null) {
            this.lastSeen = wearer.position();
        }

        CaseDoor door = CaseReturn.displayFeet(this.level, this.home, this.lastSeen, VISIBLE_HOME) == null ? null : CaseDoor.free(this.level, this.home);
        for (ReturnDelivery.Outbound out : this.outbound) {
            if (!out.done) {
                if (!out.gone) {
                    if (this.age >= out.leaveAt && !this.leave(wearer, out)) {
                        this.finishNow();
                        return;
                    }
                } else {
                    SuitPieceEntity entity = out.entity;
                    if (door != null && entity != null && !entity.isRemoved() && this.throughTheFront(door, out)) {
                        continue;
                    }

                    if (entity != null && !entity.isRemoved() && !entity.arrived() && this.age - out.launchedAt <= MAX_FLIGHT) {
                        ReturnDelivery.Target target = this.target(out.piece);
                        entity.plan(target.point, target.yaw, target.lockable);
                        if (target.lockable && entity.center().distanceTo(target.point) < DOOR) {
                            entity.ghost(2);
                        }
                    } else {
                        if (entity != null && entity.arrived()) {
                            // It stays there: the suit grows inside the case.
                            entity.inCase(true);
                            RecallFx.settle(this.level, entity.center());
                        } else if (entity != null) {
                            entity.discard();
                        }

                        out.done = true;
                    }
                }
            }
        }

        if (this.outbound.stream().allMatch(outx -> outx.done)) {
            if (this.wholeAt < 0) {
                this.wholeAt = this.age;
            }

            if (door != null) {
                door.open();
            }

            if (this.age - this.wholeAt >= CLOSE_TICKS || this.outbound.stream().allMatch(outx -> outx.entity == null || outx.entity.isRemoved())) {
                this.arriveHome();
            }
        }
    }

    /** To a place in front of the case, and from there in, one piece after the other, while the glass is up. True until it is in. */
    private boolean throughTheFront(CaseDoor door, ReturnDelivery.Outbound out) {
        SuitPieceEntity entity = out.entity;
        if (out.sliding) {
            door.open();
            return !entity.arrived();
        }

        Vec3 place = out.piece.anchor(door.feet(), door.yaw());
        Vec3 spot = place.add(door.step());
        int flown = this.age - out.launchedAt;
        double left = entity.center().distanceTo(spot);
        boolean open = left < 16.0 && door.open();
        if (entity.arrived()) {
            if (open && this.age >= this.nextIn) {
                this.nextIn = this.age + STEP;
                out.sliding = true;
                entity.plan(place, door.yaw(), true);
                entity.slide(place, CommonConfig.CASE_ENTER_SPEED.get() * 1.5);
            }

            return true;
        }

        if (flown > MAX_FLIGHT) {
            return false;
        }

        // Its own place in the suit, seen from where the feet would be.
        Vec3 shift = place.subtract(door.feet());
        Vec3 next = door.approach(entity.center().subtract(shift)).add(shift);
        entity.plan(next, door.yaw(), next.distanceTo(spot) < 0.01);
        if (left < DOOR && ++out.atDoor > 20) {
            entity.ghost(2);
        }

        return true;
    }

    private boolean leave(@Nullable LivingEntity wearer, ReturnDelivery.Outbound out) {
        if (this.wearerId == null) {
            RecallFx.settle(this.level, out.entity.center());
            out.launchedAt = this.age;
            out.gone = true;
            return true;
        }

        if (wearer == null) {
            return false;
        }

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
        for (ReturnDelivery.Outbound out : this.outbound) {
            if (out.entity != null && out.sliding && out.entity.arrived()) {
                out.entity.fadeIn(FADE_TICKS);
            } else if (out.entity != null) {
                out.entity.discard();
            }
        }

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
        return this.wearerId != null && this.level.getEntity(this.wearerId) instanceof LivingEntity living ? living : null;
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
        int atDoor;
        boolean gone;
        boolean sliding;
        boolean done;

        Outbound(SuitPiece piece, int leaveAt) {
            this.piece = piece;
            this.leaveAt = leaveAt;
        }
    }

    private record Target(Vec3 point, float yaw, boolean lockable) {
    }
}

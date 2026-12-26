package com.starksolution.recall;

import net.minecraft.util.Mth;
import com.starksolution.config.CommonConfig;
import com.starksolution.armory.LostPieces;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Lost pieces meet above the ground, close into one suit and fly home as one; or straight onto the owner who wears the rest. */
public final class GatherDelivery extends Delivery {
    private static final int MEET_TICKS = 100;
    private static final int HOLD_TICKS = 12;
    private static final int LEAVE_TICKS = 60;
    private static final int DOCK_TICKS = 160;
    private final UUID owner;
    private final NonNullList<ItemStack> items;
    private final List<SuitPieceEntity> flying = new ArrayList<>();
    @Nullable
    private final ServerPlayer wearer;
    @Nullable
    private final GlobalPos home;
    private float yaw;
    /** Blocks left to its place in the case, once it is in front of the glass. */
    private double inDoor = -1.0;
    private Vec3 feet;
    private int closedAt = -1;

    public GatherDelivery(
        ServerLevel level, @Nullable UUID recordId, UUID owner, SuitDefinition suit, NonNullList<ItemStack> items, Map<EquipmentSlot, Vec3> starts,
        @Nullable ServerPlayer wearer, @Nullable GlobalPos home
    ) {
        super(level, recordId);
        this.owner = owner;
        this.items = items;
        this.wearer = wearer;
        this.home = home;
        Vec3 sum = Vec3.ZERO;
        for (Vec3 start : starts.values()) {
            sum = sum.add(start);
        }

        this.feet = sum.scale(1.0 / starts.size()).add(0.0, 2.5, 0.0);
        this.yaw = level.random.nextFloat() * 360.0F;
        for (SuitPiece piece : SuitPiece.BODY) {
            Vec3 start = starts.get(piece.slots()[0]);
            if (start != null) {
                Vec3 off = new Vec3(piece.modelX() / 24.0, 0.3, 0.0);
                SuitPieceEntity entity = SuitPieceEntity.create(level, suit, piece, start.add(off), new Vec3(0.0, 0.3, 0.0), this.yaw)
                    .people(owner, wearer == null ? owner : wearer.getUUID())
                    .harmless();
                if (wearer != null) {
                    entity.dock(wearer);
                } else {
                    entity.plan(piece.anchor(this.feet, this.yaw), this.yaw, true);
                }

                level.addFreshEntity(entity);
                this.flying.add(entity);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, start.x, start.y + 0.2, start.z, 6, 0.2, 0.1, 0.2, 0.05);
            }
        }

        level.playSound(null, this.feet.x, this.feet.y, this.feet.z, ModSounds.HUD_BEEP.get(), SoundSource.PLAYERS, 0.8F, 1.1F);
    }

    public boolean carries(UUID piece) {
        return !this.isDone() && this.items.stream().anyMatch(stack -> piece.equals(LostPieces.id(stack)));
    }

    @Override
    protected void update() {
        if (this.wearer != null) {
            this.dress();
        } else if (this.closedAt < 0) {
            if (this.age >= MEET_TICKS || this.flying.stream().allMatch(piece -> piece.isRemoved() || piece.arrived())) {
                this.closedAt = this.age;
                Vec3 at = this.feet.add(0.0, 1.0, 0.0);
                this.level.playSound(null, at.x, at.y, at.z, ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 1.0F, 0.9F);
                this.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 24, 0.4, 0.7, 0.4, 0.1);
            }
        } else if (this.age > this.closedAt + HOLD_TICKS) {
            this.leave(this.age - this.closedAt - HOLD_TICKS);
        }
    }

    /** All pieces keep their place in the suit while it moves. */
    private void leave(int ticks) {
        Vec3 door = this.home == null ? null : CaseReturn.displayFeet(this.level, this.home, this.feet, 96.0);
        Vec3 goal = door != null ? door : this.home == null ? this.feet.add(0.0, 32.0, 0.0) : CaseReturn.offTowards(this.level, this.home, this.feet, 64.0);
        CaseDoor glass = door == null ? null : CaseDoor.at(this.level, this.home.pos());
        if (glass != null) {
            if (this.inDoor < 0.0 && this.feet.distanceTo(glass.outside()) < 0.05) {
                this.inDoor = glass.length();
            }

            if (this.inDoor >= 0.0) {
                this.enter(glass);
                return;
            }

            goal = glass.outside();
        }

        Vec3 way = goal.subtract(this.feet);
        double speed = Math.min(1.4, ticks * 0.06);
        if (ticks > LEAVE_TICKS || glass == null && way.length() <= speed) {
            this.finishNow();
            return;
        }

        this.feet = way.length() <= speed ? goal : this.feet.add(way.normalize().scale(speed));
        this.keepShape();
    }

    /** Waits for the glass and goes in as one. */
    private void enter(CaseDoor glass) {
        this.yaw = Mth.approachDegrees(this.yaw, glass.yaw(), 20.0F);
        if (glass.open() && this.yaw == Mth.approachDegrees(this.yaw, glass.yaw(), 1.0F)) {
            if (this.inDoor <= 0.0) {
                this.finishNow();
                return;
            }

            this.inDoor = Math.max(0.0, this.inDoor - CommonConfig.CASE_ENTER_SPEED.get());
        }

        this.feet = glass.along(this.inDoor);
        this.keepShape();
    }

    private void keepShape() {
        for (SuitPieceEntity piece : this.flying) {
            piece.plan(piece.piece().anchor(this.feet, this.yaw), this.yaw, true);
        }
    }

    private void dress() {
        if (this.wearer.isRemoved() || !this.wearer.isAlive() || this.wearer.level() != this.level || this.age > DOCK_TICKS) {
            this.finishNow();
            return;
        }

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = this.items.get(SuitRack.index(slot));
            if (!stack.isEmpty() && this.flying.stream().filter(piece -> piece.piece().covers(slot)).allMatch(piece -> piece.isRemoved() || piece.arrived())) {
                this.items.set(SuitRack.index(slot), ItemStack.EMPTY);
                SuitAssembly.markComplete(stack);
                if (this.wearer.getItemBySlot(slot).isEmpty()) {
                    this.wearer.setItemSlot(slot, stack);
                } else {
                    SuitDamage.giveOrDrop(this.wearer, stack);
                }

                LostPieces.held(this.wearer, stack);
                for (SuitPieceEntity piece : this.flying) {
                    if (piece.piece().covers(slot)) {
                        RecallFx.lock(this.level, this.wearer, piece.piece());
                        piece.discard();
                    }
                }
            }
        }

        if (this.items.stream().allMatch(ItemStack::isEmpty)) {
            this.finishNow();
        }
    }

    @Override
    public void finishNow() {
        if (!this.isDone()) {
            this.flying.forEach(Entity::discard);
            this.finish();
            LostPieces.home(this.level.getServer(), this.owner, this.recordId, this.items);
        }
    }

    @Override
    public boolean involves(Entity entity) {
        return entity == this.wearer;
    }
}

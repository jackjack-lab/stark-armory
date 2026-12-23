package com.starkarmory.block.entity;

import com.starkarmory.item.NanoReactorItem;
import com.starkarmory.block.CarouselBlock;
import com.starkarmory.registry.ModBlockEntities;
import com.starkarmory.registry.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.starkarmory.item.SuitArmorItem;

/** Which seat is in front, and the turn that brought it there. The suits themselves are in the seats. */
public class CarouselBlockEntity extends StarkBlockEntity {
    public static final float FLOOR = 0.32F;
    /** From the middle to the suits. The widest suit on foot needs 1.52 to stay in its sixth of the plate, arms and pack included. */
    public static final double RADIUS = 2.3;
    private static final float STEP = 360.0F / CarouselBlock.SEATS;
    private int position;
    private boolean powered;
    /** Steps the last turn made, negative the other way round. */
    private int steps;
    private long turned = Long.MIN_VALUE / 2;

    public CarouselBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CAROUSEL.get(), pos, state);
    }

    public Direction front() {
        return this.getBlockState().getValue(CarouselBlock.FACING);
    }

    @Nullable
    public HallOfArmorBlockEntity seat(int seat) {
        return this.level != null && this.level.getBlockEntity(CarouselBlock.seat(this.worldPosition, this.front(), seat)) instanceof HallOfArmorBlockEntity hall ? hall : null;
    }

    public int position() {
        return this.position;
    }

    private int duration() {
        return 14 + 10 * Math.abs(this.steps);
    }

    public boolean turning() {
        return this.level.getGameTime() - this.turned < this.duration();
    }

    /** From 0 to 1 while it turns, 1 at rest. */
    public float progress(float partialTick) {
        return Mth.clamp((this.level.getGameTime() - this.turned + partialTick) / this.duration(), 0.0F, 1.0F);
    }

    /** How far the plate still is from its place, in seats. */
    private float left(float partialTick) {
        float q = this.progress(partialTick);
        return this.steps * (1.0F - q * q * (3.0F - 2.0F * q));
    }

    /** Degrees the plate is turned by, with the first seat in front at 0. */
    public float angle(float partialTick) {
        return STEP * (this.position - this.left(partialTick));
    }

    public float yaw(int seat, float partialTick) {
        return this.front().toYRot() + STEP * seat - this.angle(partialTick);
    }

    public Vec3 feet(int seat, float partialTick) {
        return this.feet(seat, partialTick, RADIUS);
    }

    public Vec3 feet(int seat, float partialTick, double radius) {
        return Vec3.atBottomCenterOf(this.worldPosition).add(Vec3.directionFromRotation(0.0F, this.yaw(seat, partialTick)).scale(radius)).add(0.0, FLOOR, 0.0);
    }

    public boolean turn(int by) {
        if (by == 0 || this.turning()) {
            return false;
        }

        this.steps = by;
        this.position = Math.floorMod(this.position + by, CarouselBlock.SEATS);
        this.turned = this.level.getGameTime();
        this.level.playSound(null, this.worldPosition, ModSounds.CAROUSEL_TURN.get(), SoundSource.BLOCKS, 0.8F, 34.0F / (10.0F + this.duration()));
        this.sync();
        ((CarouselBlock)this.getBlockState().getBlock()).parts(this.worldPosition, this.front())
            .forEach(pos -> this.level.updateNeighbourForOutputSignal(pos, this.getBlockState().getBlock()));
        return true;
    }

    /** The short way round. */
    public boolean bringToFront(int seat) {
        int by = Math.floorMod(seat - this.position, CarouselBlock.SEATS);
        return this.turn(by > CarouselBlock.SEATS / 2 ? by - CarouselBlock.SEATS : by);
    }

    /** One step for each pulse, however many of its blocks the wire touches. */
    public void powered(boolean now) {
        if (now != this.powered) {
            this.powered = now;
            this.setChanged();
            if (now) {
                this.turn(1);
            }
        }
    }

    public InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            this.turn(1);
            return InteractionResult.SUCCESS;
        }

        if (held.getItem() instanceof NanoReactorItem) {
            for (int i = 0; i < CarouselBlock.SEATS; i++) {
                HallOfArmorBlockEntity seat = this.seat((this.position + i) % CarouselBlock.SEATS);
                if (seat != null) {
                    seat.ensureValidated();
                    if (seat.rack().isEmpty()) {
                        return seat.use(player, hand);
                    }
                }
            }
            player.displayClientMessage(Component.translatable("message.starkarmory.carousel_full"), true);
            return InteractionResult.CONSUME;
        }
        if (!(held.getItem() instanceof SuitArmorItem item)) {
            return InteractionResult.PASS;
        }

        if (item.definition().mech()) {
            player.displayClientMessage(Component.translatable("message.starkarmory.case_too_small"), true);
            return InteractionResult.CONSUME;
        }

        // Beside the rest of its suit first, then on the nearest free seat.
        for (boolean empty : new boolean[]{false, true}) {
            for (int i = 0; i < CarouselBlock.SEATS; i++) {
                HallOfArmorBlockEntity seat = this.seat((this.position + i) % CarouselBlock.SEATS);
                if (seat != null) {
                    seat.ensureValidated();
                    if (seat.rack().isEmpty() == empty && seat.rack().accepts(held)) {
                        return seat.use(player, hand);
                    }
                }
            }
        }

        player.displayClientMessage(Component.translatable("message.starkarmory.carousel_full"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Position", this.position);
        tag.putBoolean("Powered", this.powered);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.position = Math.floorMod(tag.getInt("Position"), CarouselBlock.SEATS);
        this.powered = tag.getBoolean("Powered");
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        tag.putInt("Position", this.position);
        tag.putInt("Steps", this.steps);
        tag.putLong("Turned", this.turned);
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.position = tag.getInt("Position");
        this.steps = tag.getInt("Steps");
        this.turned = tag.getLong("Turned");
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(3.0, 0.0, 3.0).expandTowards(0.0, 3.0, 0.0);
    }
}

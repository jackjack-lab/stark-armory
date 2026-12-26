package com.starksolution.block.entity;

import com.starksolution.armory.ArmorySavedData;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import java.util.List;
import com.starksolution.config.CommonConfig;
import com.starksolution.carousel.CarouselShape;
import com.starksolution.carousel.CarouselPlan;
import com.starksolution.item.NanoReactorItem;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModSounds;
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
import com.starksolution.item.SuitArmorItem;

/** The size of a carousel, which seat is in front, and the turn that brought it there. The suits themselves are in the seats. */
public class CarouselBlockEntity extends StarkBlockEntity {
    /** Null in the carousels of before 1.2, until they are converted. */
    @Nullable
    private CarouselShape shape;
    private List<BlockPos> seats = List.of();
    private int position;
    private String name = "";
    private boolean powered;
    /** Steps the last turn made, negative the other way round. */
    private int steps;
    /** Ticks the last turn takes. */
    private int time = 1;
    private long turned = Long.MIN_VALUE / 2;

    public CarouselBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CAROUSEL.get(), pos, state);
    }

    /** Its blocks are in place: from now on it has this size. */
    public void stand(CarouselShape shape, int position, boolean powered, String name) {
        this.setShape(shape);
        this.name = name;
        this.position = position < this.seats() ? position : 0;
        this.powered = powered;
        this.steps = 0;
        this.turned = Long.MIN_VALUE / 2;
        this.sync();
    }

    private void setShape(@Nullable CarouselShape shape) {
        this.shape = shape;
        this.seats = shape == null ? List.of() : shape.seatBlocks();
    }

    @Nullable
    public CarouselShape shape() {
        return this.shape;
    }

    public int seats() {
        return this.seats.size();
    }

    public List<BlockPos> seatBlocks() {
        return this.seats;
    }

    public BlockPos seatPos(int seat) {
        return this.seats.get(seat);
    }

    @Nullable
    public HallOfArmorBlockEntity seat(int seat) {
        return this.level != null && seat >= 0 && seat < this.seats() && this.level.getBlockEntity(this.seats.get(seat)) instanceof HallOfArmorBlockEntity hall ? hall : null;
    }

    /** Given by a player, or empty. */
    public String name() {
        return this.name;
    }

    public void rename(ServerLevel level, String wanted) {
        this.name = DressingPlatformBlockEntity.clean(wanted);
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        this.seats.forEach(seat -> data.hallMachine(GlobalPos.of(level.dimension(), seat), this.shape.origin(), this.name));
        this.sync();
    }

    public int position() {
        return this.position;
    }

    public boolean isPowered() {
        return this.powered;
    }

    /** Suits at the end of a row or in the shaft need time for the floor or the lift. */
    private int duration(int steps) {
        boolean steady = this.shape.plan().steady(this.shape.floors());
        int ticks = steady ? 14 + 10 * Math.abs(steps) : 26 + 14 * Math.abs(steps);
        return Math.max(4, (int)Math.round(ticks / CommonConfig.CAROUSEL_SPEED.get()));
    }

    public boolean turning() {
        return this.level.getGameTime() - this.turned < this.time;
    }

    /** From 0 to 1 while it turns, 1 at rest. */
    public float progress(float partialTick) {
        return Mth.clamp((this.level.getGameTime() - this.turned + partialTick) / this.time, 0.0F, 1.0F);
    }

    /** Steps done of the last turn, not counting which way. */
    private double done(float partialTick) {
        double q = this.progress(partialTick);
        return Math.abs(this.steps) * (this.shape.plan().steady(this.shape.floors()) ? q * q * (3.0 - 2.0 * q) : q);
    }

    /** Degrees a round plate is turned by. */
    public float angle(float partialTick) {
        double left = Math.signum(this.steps) * (Math.abs(this.steps) - this.done(partialTick));
        return (float)(360.0 / this.seats() * (this.position - left));
    }

    /** Where the suit of a seat is drawn: nowhere, once, or twice, see the plan. */
    public List<CarouselPlan.Pose> poses(int seat, float partialTick) {
        CarouselPlan plan = this.shape.plan();
        int slot = seat - this.position;
        int most = Math.abs(this.steps);
        double done = this.done(partialTick);
        if (most == 0 || done >= most) {
            return plan.poses(this.shape.height(), slot, 0.0);
        }

        int whole = (int)done;
        // A step back is a step ahead, seen from its end.
        return this.steps > 0
            ? plan.poses(this.shape.height(), slot + most - whole, done - whole)
            : plan.poses(this.shape.height(), slot - most + whole + 1, 1.0 - done + whole);
    }

    private CarouselPlan.Pose pose(int seat, float partialTick) {
        List<CarouselPlan.Pose> poses = this.poses(seat, partialTick);
        return poses.isEmpty() ? this.shape.plan().poses(this.shape.height(), seat - this.position, 0.0).get(0) : poses.get(0);
    }

    public float yaw(int seat, float partialTick) {
        return this.shape.front().toYRot() + this.pose(seat, partialTick).yaw();
    }

    public Vec3 feet(int seat, float partialTick) {
        CarouselPlan.Pose pose = this.pose(seat, partialTick);
        Vec3 ahead = Vec3.atLowerCornerOf(this.shape.front().getNormal());
        Vec3 side = Vec3.atLowerCornerOf(this.shape.front().getClockWise().getNormal());
        return this.shape.middle().add(ahead.scale(pose.ahead())).add(side.scale(pose.side())).add(0.0, pose.y(), 0.0);
    }

    public boolean turn(int by) {
        if (by == 0 || this.seats() < 2 || this.turning()) {
            return false;
        }

        this.steps = by;
        this.position = Math.floorMod(this.position + by, this.seats());
        this.time = this.duration(by);
        this.turned = this.level.getGameTime();
        this.level.playSound(null, this.worldPosition, ModSounds.CAROUSEL_TURN.get(), SoundSource.BLOCKS, 0.8F, Math.max(0.6F, 34.0F / (10.0F + this.time)));
        this.sync();
        this.shape.cells().forEach(pos -> this.level.updateNeighbourForOutputSignal(pos, this.level.getBlockState(pos).getBlock()));
        return true;
    }

    /** The short way round. */
    public boolean bringToFront(int seat) {
        int by = Math.floorMod(seat - this.position, this.seats());
        return this.turn(by > this.seats() / 2 ? by - this.seats() : by);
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
            for (int i = 0; i < this.seats(); i++) {
                HallOfArmorBlockEntity seat = this.seat((this.position + i) % this.seats());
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
            for (int i = 0; i < this.seats(); i++) {
                HallOfArmorBlockEntity seat = this.seat((this.position + i) % this.seats());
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
        tag.putString("Name", this.name);
        if (this.shape != null) {
            tag.put("Shape", this.shape.save());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.setShape(tag.contains("Shape") ? CarouselShape.load(this.worldPosition, tag.getCompound("Shape")) : null);
        this.position = Math.max(0, tag.getInt("Position"));
        this.powered = tag.getBoolean("Powered");
        this.name = tag.getString("Name");
        if (this.shape != null && this.position >= this.seats()) {
            this.position = 0;
        }
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        tag.putInt("Position", this.position);
        tag.putInt("Steps", this.steps);
        tag.putInt("Time", this.time);
        tag.putLong("Turned", this.turned);
        tag.putString("Name", this.name);
        if (this.shape != null) {
            tag.put("Shape", this.shape.save());
        }
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.setShape(tag.contains("Shape") ? CarouselShape.load(this.worldPosition, tag.getCompound("Shape")) : null);
        this.position = tag.getInt("Position");
        this.steps = tag.getInt("Steps");
        this.time = Math.max(1, tag.getInt("Time"));
        this.turned = tag.getLong("Turned");
        this.name = tag.getString("Name");
    }

    @Override
    public AABB getRenderBoundingBox() {
        return this.shape == null ? super.getRenderBoundingBox() : this.shape.box();
    }
}

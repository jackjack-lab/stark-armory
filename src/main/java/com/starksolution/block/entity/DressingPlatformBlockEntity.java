package com.starksolution.block.entity;

import com.starksolution.assistant.AssistantOrders;
import com.starksolution.armory.SuitIds;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryRecord;
import java.util.Comparator;
import com.starksolution.progress.Milestone;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction.Axis;
import net.minecraft.SharedConstants;
import java.util.Map;
import java.util.HashMap;
import com.starksolution.suit.NanoReactors;
import com.starksolution.network.PlatformInfoPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.dressing.PlatformRow;
import com.starksolution.block.RowPart;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.block.DressingPlatformBlock;
import com.starksolution.config.CommonConfig;
import com.starksolution.dressing.ArmMotion;
import com.starksolution.dressing.DressingPlan;
import com.starksolution.dressing.DressingPlan.Mode;
import com.starksolution.dressing.DressingPlan.Step;
import com.starksolution.dressing.Fitter;
import com.starksolution.dressing.Platforms;
import com.starksolution.energy.BlockEnergy;
import com.starksolution.energy.WirelessGrid;
import com.starksolution.energy.WirelessReceiver;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModBlockEntities;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.PlatformSuits;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

/**
 * Six arms under the floor put a suit on whoever stands above, or take it off. Hit or gone, the pilot keeps what is
 * already on; the rest follows the next time. Up to five in a line are one machine: the first one does the work for all,
 * its arms run along the row after the pilot, suits and energy belong to everybody.
 */
public class DressingPlatformBlockEntity extends StarkBlockEntity implements DropsContents, WirelessReceiver {
    public static final int CAPACITY = 40000;
    public static final int NAME_LENGTH = 24;
    private static final int STILL_TO_DRESS = 8;
    private static final int STILL_TO_UNDRESS = 20;
    private static final int BACK_AGAIN = 4;
    /** For somebody who keeps moving on a single platform: longer than it takes to walk across. */
    private static final int MOVING_TO_DRESS = 16;
    private static final int MOVING_TO_UNDRESS = 28;
    private static final int HIT_PAUSE = 40;
    private static final double WALKING = 0.06;
    /** Faster than anybody walks, also with the legs of a suit on. */
    private static final double RUNNING = 0.4;
    /** Ticks a landed suit takes to sink under the floor. */
    private static final float SINK = 44.0F;
    /** Longer than any flight home. */
    private static final int RESERVED = 1000;
    private final SuitRack rack = new SuitRack(this::changed);
    /** The old suit during a change, when there is no other place for it. */
    private final SuitRack outgoing = new SuitRack(this::changed);
    private final BlockEnergy energy = new BlockEnergy(CAPACITY, 1000, 0, this::setChanged);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> new RowEnergy());
    private String name = "";
    @Nullable
    private UUID owner;
    private long reserved;
    private boolean joined;
    @Nullable
    private SuitDefinition landed;
    private long landedAt;

    // Only the first of a row uses what follows.
    /** What players on this machine are in the middle of: coming back means going on with it. */
    private final Map<UUID, Goal> goals = new HashMap<>();
    /** When the suit in here was whole, 0 if there is none; it decides which one goes on first. */
    private long arrived;
    private boolean lastFirst;
    /** The suit that goes home once it is off. */
    @Nullable
    private UUID homeward;
    @Nullable
    private UUID served;
    @Nullable
    private UUID watched;
    private double lastX;
    private double lastZ;
    private double moved;
    private int still;
    private int over;
    private int hold;
    private BlockPos source = BlockPos.ZERO;
    private float before;
    private float speed = 1.0F;
    private boolean slowed;
    private int changing;

    // The work in progress, the same on both sides.
    @Nullable
    private DressingPlan plan;
    /** The suit that comes, and those that go, by slot. */
    @Nullable
    private SuitDefinition suit;
    private final SuitDefinition[] taken = new SuitDefinition[4];
    private int off;
    private int on;
    private float yaw;
    private int occupant = -1;
    private long started;
    /** How far the work was when it began to go at this rate. */
    private float done;
    private float rate = 1.0F;
    /** How far the work had got when it stopped; negative while it goes on. */
    private float stopped = -1.0F;
    private Vec3 feet = Vec3.ZERO;
    private float bodyYaw;
    private Vec3 carriage;

    // Clients only.
    private float open;
    private float openBefore;

    /** @param module where the suit to put on is, or null to be undressed */
    private record Goal(@Nullable BlockPos module, @Nullable SuitDefinition suit) {
    }

    public DressingPlatformBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRESSING_PLATFORM.get(), pos, state);
        this.carriage = this.floor();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DressingPlatformBlockEntity platform) {
        if (!platform.joined) {
            // Those from before the rows find each other the first time they are loaded.
            platform.joined = true;
            PlatformRow.join(platform);
            Platforms.note(platform);
        }

        if (platform.leader() == platform) {
            platform.tick();
        } else {
            platform.halt();
        }
    }

    private void tick() {
        if (this.working()) {
            this.work();
            return;
        }

        if (this.homeward != null) {
            this.sendHome();
        }

        if (this.hold > 0) {
            this.hold--;
            return;
        }

        Player player = this.playerAbove();
        if (player == null) {
            this.served = null;
            this.watched = null;
            this.over = 0;
            return;
        }

        this.follow(player);
        this.over = this.moved < 0.0 ? 0 : this.over + 1;
        this.still = this.moved >= 0.0 && this.moved < 0.03 ? this.still + 1 : 0;
        this.decide(player);
    }

    /** How far the player went since the last tick; negative if it is not the same one. */
    private void follow(Player player) {
        boolean known = player.getUUID().equals(this.watched);
        this.moved = known ? Math.hypot(player.getX() - this.lastX, player.getZ() - this.lastZ) : -1.0;
        this.watched = player.getUUID();
        this.lastX = player.getX();
        this.lastZ = player.getZ();
    }

    /** Rows put suits on and take them off in passing. */
    private boolean walkway() {
        return CommonConfig.PLATFORM_ROW_WALK.get() && this.row().size() > 1;
    }

    private void decide(Player player) {
        List<DressingPlatformBlockEntity> row = this.row();
        boolean moving = CommonConfig.PLATFORM_ROW_WALK.get();
        boolean walkway = this.walkway();
        Goal goal = this.goals.get(player.getUUID());
        if (goal != null) {
            if (this.still >= STILL_TO_DRESS || moving && this.over >= BACK_AGAIN) {
                this.pursue(player, goal);
            }

            return;
        }

        if (player.getUUID().equals(this.served)) {
            return;
        }

        SuitDefinition worn = Fitter.suitOn(player);
        boolean half = worn != null && Fitter.halfBuilt(player);
        if (worn != null && !worn.mech() && !half && walkway && this.moved > WALKING && !player.isSprinting() && this.room(row, worn)) {
            this.start(player, Mode.WALK, Fitter.others(player, null), 0, null, this.worldPosition);
        } else if (worn == null || half) {
            if (this.still >= STILL_TO_DRESS || moving && !player.isSprinting() && (walkway && this.moved > WALKING || this.over >= (walkway ? STILL_TO_DRESS : MOVING_TO_DRESS))) {
                this.goOn(player, row, worn);
            }
        } else if (!worn.mech() && (this.still >= STILL_TO_UNDRESS || moving && this.over >= MOVING_TO_UNDRESS && !player.isSprinting())) {
            if (this.room(row, worn)) {
                this.undress(player);
            } else {
                this.loaded(row).stream().filter(module -> module.rack.suit() != worn).findFirst().ifPresent(module -> this.dress(player, module, module.rack.suit()));
            }
        }
    }

    /** Somebody without a suit, or with half of one the machine knows nothing about. */
    private void goOn(Player player, List<DressingPlatformBlockEntity> row, @Nullable SuitDefinition worn) {
        if (worn == null) {
            this.loaded(row).stream().findFirst().ifPresent(module -> this.dress(player, module, module.rack.suit()));
            return;
        }

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            SuitDefinition half = SuitArmorItem.suitIn(player, slot);
            for (DressingPlatformBlockEntity module : row) {
                if (half != null && !module.rack.isEmpty() && module.rack.suit() == half) {
                    this.dress(player, module, half);
                    return;
                }
            }
        }

        this.dress(player, this, worn);
    }

    private void pursue(Player player, Goal goal) {
        if (goal.module == null) {
            this.undress(player);
        } else if (this.row().stream().anyMatch(module -> module.worldPosition.equals(goal.module))
            && this.level.getBlockEntity(goal.module) instanceof DressingPlatformBlockEntity module) {
            this.dress(player, module, goal.suit);
        } else {
            this.goals.remove(player.getUUID());
        }
    }

    private void undress(Player player) {
        int mask = Fitter.others(player, null);
        if (mask == 0) {
            this.finished(player);
        } else {
            this.start(player, this.walkway() ? Mode.WALK : Mode.UNDRESS, mask, 0, null, this.worldPosition);
        }
    }

    private void dress(Player player, DressingPlatformBlockEntity module, SuitDefinition wanted) {
        if (NanoReactors.worn(player)) {
            player.displayClientMessage(Component.translatable("message.starkarmory.nano_compress_first"), true);
            this.finished(player);
            return;
        }

        int old = Fitter.others(player, wanted);
        int fresh = Fitter.missing(player, module.rack, wanted);
        if (fresh == 0) {
            this.finished(player);
        } else {
            this.start(player, old != 0 ? Mode.SWAP : this.walkway() ? Mode.WALK_ON : Mode.DRESS, old, fresh, wanted, module.worldPosition);
        }
    }

    private void finished(Player player) {
        this.goals.remove(player.getUUID());
        this.served = player.getUUID();
    }

    private void start(Player player, Mode mode, int old, int fresh, @Nullable SuitDefinition wanted, BlockPos module) {
        this.goals.put(player.getUUID(), new Goal(wanted == null ? null : module, wanted));
        this.suit = wanted;
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            this.taken[SuitRack.index(slot)] = SuitArmorItem.suitIn(player, slot);
        }

        this.source = module;
        this.off = old;
        this.on = fresh;
        this.yaw = this.turned(player);
        this.plan = new DressingPlan(mode, old, fresh, this.yaw);
        this.occupant = player.getId();
        this.started = this.level.getGameTime();
        this.done = 0.0F;
        this.before = 0.0F;
        this.stopped = -1.0F;
        this.slowed = false;
        this.changing = 0;
        this.body(1.0F);
        int cost = CommonConfig.PLATFORM_COST.get();
        boolean powered = this.stored() >= cost;
        SuitDefinition handled = wanted == null ? Fitter.suitOn(player) : wanted;
        this.speed = mode.quick() ? 1.0F : (powered ? 1.0F : 0.5F) / AbilityTuning.passive(handled, "assembly_time", 1.0F);
        this.rate = this.speed;
        if (powered) {
            for (DressingPlatformBlockEntity each : this.row()) {
                cost -= each.energy.take(cost);
            }
        }

        this.sound(ModSounds.PLATFORM_OPEN.get(), 0.9F, mode.quick() ? 1.4F : 1.0F);
        if (!mode.quick()) {
            player.displayClientMessage(
                Component.translatable(
                    switch (mode) {
                        case DRESS -> "message.starkarmory.platform_dress";
                        case SWAP -> "message.starkarmory.platform_swap";
                        default -> "message.starkarmory.platform_undress";
                    }
                ),
                true
            );
        }

        this.sync();
    }

    /** The body as seen from the rails. */
    private float turned(Player player) {
        return player.yBodyRot - this.direction().toYRot() + 180.0F;
    }

    private void work() {
        Player player = this.level.getEntity(this.occupant) instanceof Player found && found.isAlive() && this.above(found) ? found : null;
        if (player == null || player.hurtTime > 0) {
            this.stop(player == null ? 0 : HIT_PAUSE);
            return;
        }

        this.follow(player);
        this.body(1.0F);
        this.keepUp(player);
        float now = this.elapsed(0.0F);
        for (Step step : this.plan.steps()) {
            Mode how = step.mode();
            float touch = step.start() + how.touch;
            if (this.passed(now, touch)) {
                this.touch(player, step);
            } else if (how == Mode.DRESS && this.passed(now, touch + 2.0F) || how == Mode.UNDRESS && this.passed(now, touch - 5.0F)) {
                this.sound(ModSounds.PLATFORM_SCREW.get(), 0.6F, 0.95F + step.arm() * 0.02F);
            }
        }

        this.before = now;
        if (now >= this.plan.workEnd()) {
            ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            if (this.on != 0 && helmet.getItem() instanceof SuitArmorItem && SuitArmorItem.isFaceplateOpen(helmet)) {
                SuitArmorItem.setFaceplateOpen(helmet, false);
                this.sound(ModSounds.FACEPLATE_CLOSE.get(), 0.9F, 1.0F);
            }

            if (this.on != 0 && player instanceof ServerPlayer dressed) {
                Milestone.PLATFORM.reached(dressed);
            }

            this.finished(player);
            this.stop(0);
        }
    }

    private boolean passed(float now, float moment) {
        return this.before < moment && now >= moment;
    }

    /** The arms turn with the pilot and take their time with somebody who runs, but do not let go. */
    private void keepUp(Player player) {
        boolean runs = this.moved > RUNNING || player.isSprinting() && this.moved > WALKING;
        this.changing = runs == this.slowed ? 0 : this.changing + 1;
        boolean change = false;
        if (this.changing >= 3) {
            this.done = this.elapsed(0.0F);
            this.started = this.level.getGameTime();
            this.slowed = runs;
            this.rate = runs ? this.speed * CommonConfig.PLATFORM_RUN_RATE.get().floatValue() : this.speed;
            change = true;
        }

        float turned = this.turned(player);
        if (Math.abs(Mth.wrapDegrees(turned - this.yaw)) > 90.0F) {
            this.yaw = turned;
            this.plan.assign(turned, this.elapsed(0.0F));
            change = true;
        }

        if (change) {
            this.sync();
        }
    }

    private void touch(Player player, Step step) {
        SuitPiece piece = step.piece();
        boolean dressing = step.mode().dressing();
        boolean moved;
        if (dressing) {
            moved = this.level.getBlockEntity(this.source) instanceof DressingPlatformBlockEntity module && Fitter.attach(player, module.rack, this.suit, piece);
        } else {
            moved = Fitter.detach(player, piece, this::store);
        }

        if (moved) {
            if (dressing && piece == SuitPiece.HELMET) {
                SuitArmorItem.setFaceplateOpen(player.getItemBySlot(EquipmentSlot.HEAD), true);
            }

            this.sound(ModSounds.METAL_CLANK.get(), 0.8F, 0.9F + piece.ordinal() * 0.03F);
        }
    }

    /** Beside the other parts of the same suit, wherever in the row the undressing began; then in an empty place. */
    private boolean store(ItemStack part) {
        List<DressingPlatformBlockEntity> row = this.row();
        for (DressingPlatformBlockEntity module : row) {
            if (!module.rack.isEmpty() && module.rack.insert(part) || !module.outgoing.isEmpty() && module.outgoing.insert(part)) {
                return true;
            }
        }

        for (DressingPlatformBlockEntity module : row) {
            if (module.empty() && !module.expecting() && module.rack.insert(part)) {
                return true;
            }
        }

        return this.suit != null
            && this.level.getBlockEntity(this.source) instanceof DressingPlatformBlockEntity module
            && module.outgoing.isEmpty()
            && module.outgoing.insert(part);
    }

    private boolean room(List<DressingPlatformBlockEntity> row, SuitDefinition worn) {
        return row.stream().anyMatch(module -> module.empty() && !module.expecting() || module.rack.suit() == worn && !module.rack.isComplete());
    }

    /** The old suit moves to the place the new one has left. */
    private void settle() {
        if (this.rack.isEmpty() && !this.outgoing.isEmpty()) {
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                this.rack.set(slot, this.outgoing.get(slot));
            }

            this.outgoing.takeAll();
        }
    }

    private void stop(int hold) {
        this.stopped = this.elapsed(0.0F);
        this.hold = hold;
        this.still = 0;
        this.over = 0;
        this.row().forEach(DressingPlatformBlockEntity::settle);
        this.sound(ModSounds.PLATFORM_OPEN.get(), 0.6F, 0.8F);
        this.sync();
    }

    /** The row is no longer what it was. */
    public void halt() {
        if (this.working()) {
            this.stop(0);
        }

        this.goals.clear();
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        Vec3 at = this.carriage;
        this.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** Whether somebody stands on any part of the row. */
    public boolean above(Player player) {
        List<DressingPlatformBlockEntity> row = this.row();
        Vec3 first = row.get(0).floor();
        Vec3 last = row.get(row.size() - 1).floor();
        Vec3 at = player.position();
        return at.x >= first.x - 1.5 && at.x <= last.x + 1.5
            && at.z >= first.z - 1.5 && at.z <= last.z + 1.5
            && at.y > first.y - 0.1 && at.y < first.y + 0.7
            && !player.isSpectator() && !player.isPassenger() && !player.getAbilities().flying;
    }

    @Nullable
    private Player playerAbove() {
        Player first = null;
        for (Player player : this.level.players()) {
            if (player.isAlive() && this.above(player)) {
                // Whoever is already served leaves the machine to the next one.
                if (!player.getUUID().equals(this.served)) {
                    return player;
                }

                first = player;
            }
        }

        return first;
    }

    public InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof SuitArmorItem item) {
            if (item.definition().mech()) {
                player.displayClientMessage(Component.translatable("message.starkarmory.platform_no_mechs"), true);
            } else if (this.rack.insert(held) || this.row().stream().anyMatch(module -> module.rack.insert(held))) {
                this.sound(ModSounds.METAL_CLANK.get(), 0.8F, 1.1F);
                this.showLoad(player, item.definition());
            } else {
                player.displayClientMessage(Component.translatable("message.starkarmory.case_mismatch"), true);
            }

            return InteractionResult.SUCCESS;
        }

        if (!held.isEmpty()) {
            return InteractionResult.PASS;
        }

        DressingPlatformBlockEntity leader = this.leader();
        if (player.isShiftKeyDown()) {
            if (!this.rack.isEmpty() && !leader.working()) {
                this.rack.takeAll().forEach(piece -> SuitDamage.giveOrDrop(player, piece));
                // Whoever stands here with the pieces in hand did not ask to be dressed again.
                leader.served = player.getUUID();
            }
        } else if (player instanceof ServerPlayer server) {
            ModNetwork.sendToPlayer(server, PlatformInfoPacket.of(leader, server));
        }

        return InteractionResult.SUCCESS;
    }

    private void showLoad(Player player, SuitDefinition loaded) {
        SuitRack rack = this.row().stream().map(DressingPlatformBlockEntity::rack).filter(each -> each.suit() == loaded).findFirst().orElse(this.rack);
        player.displayClientMessage(
            rack.isComplete()
                ? Component.translatable("message.starkarmory.platform_ready", Component.translatable(loaded.translationKey()))
                : Component.translatable("message.starkarmory.platform_load", rack.stacks().stream().filter(stack -> !stack.isEmpty()).count()),
            true
        );
    }

    /** Somebody chose the suit in one of the places of the row: it goes on as soon as they stand here, over whatever they wear. */
    public boolean wish(Player player, BlockPos module) {
        DressingPlatformBlockEntity leader = this.leader();
        if (leader != this) {
            return leader.wish(player, module);
        }

        SuitDefinition wanted = this.row().stream().filter(each -> each.worldPosition.equals(module) && each.rack.isComplete()).map(each -> each.rack.suit()).findFirst().orElse(null);
        return wanted != null && this.aim(player, new Goal(module.immutable(), wanted));
    }

    /** Which suit goes on when nobody chose one: the last left here, or the first. */
    public boolean lastFirst() {
        return this.leader().lastFirst;
    }

    public void setLastFirst(boolean last) {
        for (DressingPlatformBlockEntity module : this.row()) {
            module.lastFirst = last;
            module.setChanged();
        }
    }

    /** Off, and then home by itself. */
    public boolean wishHome(Player player) {
        DressingPlatformBlockEntity leader = this.leader();
        if (leader != this) {
            return leader.wishHome(player);
        }

        UUID worn = SuitIds.wornWhole(player);
        if (!this.wishOff(player)) {
            return false;
        }

        this.homeward = worn;
        return true;
    }

    /** The one just taken off leaves as soon as the floor has closed over it. */
    private void sendHome() {
        ArmoryRecord record = ArmorySavedData.get(this.level.getServer()).get(this.homeward);
        if (record == null || record.state() != ArmoryState.PLATFORM && !this.goals.containsKey(record.owner())) {
            this.homeward = null;
        } else if (record.state() == ArmoryState.PLATFORM) {
            this.homeward = null;
            if (this.level.getPlayerByUUID(record.owner()) instanceof ServerPlayer owner) {
                AssistantOrders.homeFrom(owner, record.id());
            }
        }
    }

    /** The places with a whole suit, the one to put on first in front. */
    private List<DressingPlatformBlockEntity> loaded(List<DressingPlatformBlockEntity> row) {
        Comparator<DressingPlatformBlockEntity> order = Comparator.comparingLong(module -> module.arrived);
        return row.stream().filter(module -> module.rack.isComplete()).sorted(this.lastFirst() ? order.reversed() : order).toList();
    }

    /** Chosen by hand, also with other suits still under the floor. */
    public boolean wishOff(Player player) {
        DressingPlatformBlockEntity leader = this.leader();
        if (leader != this) {
            return leader.wishOff(player);
        }

        SuitDefinition worn = Fitter.suitOn(player);
        if (worn == null || worn.mech()) {
            return false;
        }

        if (!this.room(this.row(), worn)) {
            player.displayClientMessage(Component.translatable("message.starkarmory.platform_full"), true);
            return false;
        }

        return this.aim(player, new Goal(null, null));
    }

    private boolean aim(Player player, Goal goal) {
        if (this.working()) {
            if (this.occupant != player.getId()) {
                player.displayClientMessage(Component.translatable("message.starkarmory.platform_busy"), true);
                return false;
            }

            this.stop(0);
        }

        this.goals.put(player.getUUID(), goal);
        if (this.above(player)) {
            this.pursue(player, goal);
        } else {
            player.displayClientMessage(Component.translatable("message.starkarmory.platform_step_on"), true);
        }

        return true;
    }

    /** A suit called or sent here takes its place under the floor. */
    public boolean receive(List<ItemStack> items) {
        if (!this.free() || items.stream().anyMatch(ItemStack::isEmpty)) {
            return false;
        }

        this.landed = items.get(0).getItem() instanceof SuitArmorItem item ? item.definition() : null;
        this.landedAt = this.level.getGameTime();
        this.reserved = 0L;
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            this.rack.set(slot, items.get(SuitRack.index(slot)));
        }

        this.sound(ModSounds.METAL_CLANK.get(), 1.0F, 0.8F);
        this.sound(ModSounds.PLATFORM_OPEN.get(), 0.8F, 0.9F);
        return true;
    }

    private boolean empty() {
        return this.rack.isEmpty() && this.outgoing.isEmpty();
    }

    private boolean expecting() {
        return this.level.getGameTime() < this.reserved;
    }

    /** Whether a suit can be put down here. With only one place, not while it is being filled. */
    public boolean free() {
        return this.empty() && !(this.working() && this.part() == RowPart.SINGLE);
    }

    /** Free, and nothing else is on its way here. */
    public boolean open() {
        return this.free() && !this.expecting();
    }

    public void reserve() {
        this.reserved = this.level.getGameTime() + RESERVED;
    }

    public void release() {
        this.reserved = 0L;
    }

    private void changed() {
        if (this.level != null && !this.level.isClientSide) {
            this.arrived = !this.rack.isComplete() ? 0L : this.arrived == 0L ? this.level.getGameTime() : this.arrived;
        }

        this.sync();
        Platforms.changed(this);
    }

    public RowPart part() {
        return this.getBlockState().getValue(DressingPlatformBlock.ROW);
    }

    /** All platforms of this machine, in order. */
    public List<DressingPlatformBlockEntity> row() {
        return PlatformRow.of(this);
    }

    public DressingPlatformBlockEntity leader() {
        return this.part().goesOn(-1) ? this.row().get(0) : this;
    }

    /** Energy in the whole row. */
    public int stored() {
        return this.row().stream().mapToInt(module -> module.energy.getEnergyStored()).sum();
    }

    /** The name of the row; empty if nobody gave it one. */
    public String name() {
        return this.name;
    }

    public String ownName() {
        return this.name;
    }

    public void setOwnName(String name) {
        this.name = name;
        this.setChanged();
    }

    /** A name as it was typed, without what does not belong in one. */
    public static String clean(String wanted) {
        String plain = SharedConstants.filterText(wanted).strip();
        return plain.length() > NAME_LENGTH ? plain.substring(0, NAME_LENGTH).strip() : plain;
    }

    public void rename(String wanted) {
        String cut = clean(wanted);
        this.row().forEach(module -> module.setOwnName(cut));
        Platforms.note(this.leader());
    }

    @Nullable
    public UUID owner() {
        return this.owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        this.setChanged();
        Platforms.note(this);
    }

    public SuitRack rack() {
        return this.rack;
    }

    public BlockEnergy energy() {
        return this.energy;
    }

    @Nullable
    public DressingPlan plan() {
        return this.plan;
    }

    /** The suit a step moves a piece of. */
    @Nullable
    public SuitDefinition suit(Step step) {
        return step.mode().dressing() ? this.suit : this.taken[SuitRack.index(step.piece().slots()[0])];
    }

    /** The suit now sinking under the floor of this platform, or null. */
    @Nullable
    public SuitDefinition landed(float partialTick) {
        return this.landed != null && this.sunk(partialTick) < 1.0F ? this.landed : null;
    }

    public float sunk(float partialTick) {
        return Math.max(0.0F, (this.level.getGameTime() - this.landedAt + partialTick) / SINK);
    }

    public boolean working() {
        return this.plan != null && this.stopped < 0.0F;
    }

    public float stopped() {
        return this.stopped;
    }

    public float elapsed(float partialTick) {
        return this.done + (this.level.getGameTime() - this.started + partialTick) * this.rate;
    }

    /** Whether an arm is still above the floor. */
    public boolean moving(float partialTick) {
        return this.plan != null && this.elapsed(partialTick) < (this.working() ? this.plan.end() : Math.min(this.plan.end(), this.stopped + Mode.DRESS.end)) + 2.0F;
    }

    public Direction front() {
        return this.getBlockState().getValue(DressingPlatformBlock.FACING);
    }

    /** Where the rails run to; on a single platform its front. */
    public Direction direction() {
        Axis axis = this.part().axis();
        return axis == null ? this.front() : axis == Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    /** The middle of the walking surface. */
    public Vec3 floor() {
        return new Vec3(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5);
    }

    /** The point between the arms: level with the pilot, as far as the rails go. */
    public Vec3 carriage() {
        return this.carriage;
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, DressingPlatformBlockEntity platform) {
        platform.openBefore = platform.open;
        boolean moving = platform.moving(0.0F);
        platform.open = Math.max(0.0F, Math.min(1.0F, platform.open + (moving ? 0.2F : -0.12F)));
        if (moving) {
            platform.body(1.0F);
            for (Step step : platform.plan.steps()) {
                ArmMotion motion = ArmMotion.of(platform, step, 1.0F);
                if (motion != null && motion.screwing()) {
                    Vec3 at = motion.tip();
                    for (int i = 0; i < 3; i++) {
                        level.addParticle(
                            i == 0 ? ParticleTypes.CRIT : ParticleTypes.ELECTRIC_SPARK,
                            at.x, at.y, at.z,
                            motion.out().x * 0.3 + (level.random.nextDouble() - 0.5) * 0.5,
                            level.random.nextDouble() * 0.4,
                            motion.out().z * 0.3 + (level.random.nextDouble() - 0.5) * 0.5
                        );
                    }
                }
            }
        }
    }

    public float open(float partialTick) {
        return this.openBefore + (this.open - this.openBefore) * partialTick;
    }

    /** Follows the body while the work goes on; afterwards the arms finish where it was last. */
    public void body(float partialTick) {
        if (this.working() && this.level.getEntity(this.occupant) instanceof Player player) {
            this.feet = player.getPosition(partialTick);
            this.bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
            List<DressingPlatformBlockEntity> row = this.row();
            Vec3 first = row.get(0).floor();
            Vec3 last = row.get(row.size() - 1).floor();
            this.carriage = new Vec3(Mth.clamp(this.feet.x, first.x, last.x), first.y, Mth.clamp(this.feet.z, first.z, last.z));
        }
    }

    public Vec3 feet() {
        return this.feet;
    }

    public float bodyYaw() {
        return this.bodyYaw;
    }

    @Override
    public int receiveWireless(int amount) {
        int taken = 0;
        for (DressingPlatformBlockEntity module : this.row()) {
            taken += module.energy.add(amount - taken);
        }

        return taken;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!this.level.isClientSide) {
            WirelessGrid.join(this.level, this);
            Platforms.join(this.level, this);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide) {
            WirelessGrid.leave(this.level, this);
            Platforms.leave(this.level, this);
        }

        super.setRemoved();
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ENERGY ? this.energyCapability.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCapability.invalidate();
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        for (SuitRack each : new SuitRack[]{this.rack, this.outgoing}) {
            for (ItemStack stack : each.takeAll()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), stack);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag suit = new CompoundTag();
        this.rack.save(suit);
        tag.put("Suit", suit);
        tag.putLong("Arrived", this.arrived);
        tag.putBoolean("LastFirst", this.lastFirst);
        if (!this.outgoing.isEmpty()) {
            CompoundTag old = new CompoundTag();
            this.outgoing.save(old);
            tag.put("Outgoing", old);
        }

        tag.putInt("Energy", this.energy.getEnergyStored());
        tag.putString("Name", this.name);
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.rack.load(tag.getCompound("Suit"));
        this.outgoing.load(tag.getCompound("Outgoing"));
        this.energy.set(tag.getInt("Energy"));
        this.name = tag.getString("Name");
        this.arrived = tag.getLong("Arrived");
        this.lastFirst = tag.getBoolean("LastFirst");
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    @Override
    protected void writeClient(CompoundTag tag) {
        if (this.landed != null) {
            tag.putString("Landed", this.landed.id());
            tag.putLong("LandedAt", this.landedAt);
        }

        if (this.plan != null) {
            tag.putString("Suit", this.suit == null ? "" : this.suit.id());
            for (int i = 0; i < 4; i++) {
                tag.putString("Taken" + i, this.taken[i] == null ? "" : this.taken[i].id());
            }

            tag.putByte("Mode", (byte)this.plan.mode().ordinal());
            tag.putInt("Off", this.off);
            tag.putInt("On", this.on);
            tag.putByteArray("Arms", this.plan.arms());
            tag.putInt("Occupant", this.occupant);
            tag.putLong("Started", this.started);
            tag.putFloat("Done", this.done);
            tag.putFloat("Rate", this.rate);
            tag.putFloat("Stopped", this.stopped);
        }
    }

    @Override
    protected void readClient(CompoundTag tag) {
        this.landed = ModSuits.byId(tag.getString("Landed"));
        this.landedAt = tag.getLong("LandedAt");
        this.suit = ModSuits.byId(tag.getString("Suit"));
        for (int i = 0; i < 4; i++) {
            this.taken[i] = ModSuits.byId(tag.getString("Taken" + i));
        }

        this.plan = tag.contains("Mode") ? new DressingPlan(Mode.values()[tag.getByte("Mode")], tag.getInt("Off"), tag.getInt("On"), tag.getByteArray("Arms")) : null;
        this.occupant = tag.getInt("Occupant");
        this.started = tag.getLong("Started");
        this.done = tag.getFloat("Done");
        this.rate = tag.getFloat("Rate");
        this.stopped = tag.getFloat("Stopped");
    }

    @Override
    public AABB getRenderBoundingBox() {
        Axis axis = this.part().axis();
        AABB box = new AABB(this.worldPosition).inflate(1.5, 0.0, 1.5).expandTowards(0.0, 3.5, 0.0);
        int more = axis == null || this.part().goesOn(-1) ? 0 : 3 * (PlatformRow.MOST - 1);
        return axis == null ? box : axis == Axis.X ? box.expandTowards(more, 0.0, 0.0) : box.expandTowards(0.0, 0.0, more);
    }

    /** What a cable sees, whichever platform it ends at. */
    private final class RowEnergy implements IEnergyStorage {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int taken = 0;
            for (DressingPlatformBlockEntity module : row()) {
                taken += module.energy.receiveEnergy(amount - taken, simulate);
            }

            return taken;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return stored();
        }

        @Override
        public int getMaxEnergyStored() {
            return CAPACITY * row().size();
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}

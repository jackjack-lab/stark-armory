package com.starksolution.recall;

import net.minecraft.world.level.levelgen.Heightmap;
import com.starksolution.armory.SuitIds;
import com.starksolution.suit.NanoReactors;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.Homecoming;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.IncomingPiecesPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitTrait;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AssemblyDelivery extends Delivery {
    private static final int TIMEOUT = 600;
    private static final int FACEPLATE_CLOSE_DELAY = 8;
    private static final SuitPiece[] NANO_ORDER = new SuitPiece[]{
        SuitPiece.CHEST,
        SuitPiece.LEFT_ARM,
        SuitPiece.RIGHT_ARM,
        SuitPiece.LEFT_LEG,
        SuitPiece.RIGHT_LEG,
        SuitPiece.LEFT_BOOT,
        SuitPiece.RIGHT_BOOT,
        SuitPiece.HELMET
    };
    private final UUID wearerId;
    @Nullable
    private final UUID ownerId;
    private final SuitDefinition suit;
    private final NonNullList<ItemStack> items;
    private final boolean[] placed = new boolean[4];
    private final AssemblyDelivery.Style style;
    private final List<AssemblyDelivery.Inbound> inbound = new ArrayList<>();
    private Vec3 lastSeen;
    private int faceplateCloseAt = -1;
    private int shownIncoming;
    @Nullable
    private CaseDoor door;
    private int doorAt = -1;
    /** Ticks until a falling wearer hits the ground, 0 for everybody else. */
    private int left;

    public AssemblyDelivery(
        ServerLevel level,
        @Nullable UUID recordId,
        LivingEntity wearer,
        @Nullable UUID ownerId,
        SuitDefinition suit,
        NonNullList<ItemStack> items,
        AssemblyDelivery.Style style,
        Map<SuitPiece, Vec3> spawns,
        boolean fromCase
    ) {
        super(level, recordId);
        this.wearerId = wearer.getUUID();
        this.ownerId = ownerId;
        this.suit = suit;
        this.items = items;
        this.style = style;
        this.lastSeen = wearer.position();
        if (style == AssemblyDelivery.Style.NANO) {
            for (int i = 0; i < NANO_ORDER.length; i++) {
                this.inbound.add(new AssemblyDelivery.Inbound(NANO_ORDER[i], Vec3.ZERO, NanoTiming.attachTick(NANO_ORDER[i]), 0));
            }
        } else {
            List<SuitPiece> order = new ArrayList<>(SuitPiece.BODY);
            Collections.shuffle(order, new Random(level.random.nextLong()));
            int min = CommonConfig.PIECE_GAP_MIN.get();
            int max = Math.max(min, CommonConfig.PIECE_GAP_MAX.get());
            int delay = 0;

            for (SuitPiece piece : order) {
                int gap = min + level.random.nextInt(max - min + 1);
                float seconds = AbilityTuning.passive(suit, "assembly_seconds", 0.0F);
                if (seconds > 0.0F) {
                    // All pieces have locked on when the time is over: the last one needs a second and a half to get there.
                    delay = Math.round(Math.max(0.0F, seconds * 20.0F - 30.0F) * this.inbound.size() / (order.size() - 1));
                } else {
                    delay += Math.max(1, Math.round(gap * pace(suit)));
                }

                this.inbound.add(new AssemblyDelivery.Inbound(piece, spawns.getOrDefault(piece, wearer.position()), delay, fromCase ? 14 : 0));
            }
        }
    }

    /** The pieces stand in this case and leave it one by one through the front, once the glass is up. */
    public AssemblyDelivery through(@Nullable CaseDoor door) {
        this.door = door;
        if (door != null) {
            this.inbound.forEach(in -> in.inside = true);
        }

        return this;
    }

    private int untilImpact(LivingEntity wearer) {
        double falling = this.lastSeen.y - wearer.getY();
        if (falling < 0.5 || falling > 12.0) {
            return 0;
        }

        double height = wearer.getY() - this.level.getHeight(Heightmap.Types.MOTION_BLOCKING, wearer.getBlockX(), wearer.getBlockZ());
        // It only gets faster from here on.
        return height <= 0.0 ? 1 : 1 + (int)(height / (falling + Math.min(1.0, height * 0.02)));
    }

    /** Who falls gets all pieces at once, or nearly so. */
    private int due(AssemblyDelivery.Inbound in) {
        return this.left > 0 ? Math.min(in.delay, this.inbound.indexOf(in)) : in.delay;
    }

    /** One piece on its way out of the case. */
    private void leaveCase(LivingEntity wearer, AssemblyDelivery.Inbound in) {
        if (in.entity == null) {
            in.entity = SuitPieceEntity.create(this.level, this.suit, in.piece, in.spawn, Vec3.ZERO, this.door.yaw()).people(this.ownerId, this.wearerId).hold();
            in.entity.inCase(true);
            this.level.addFreshEntity(in.entity);
        }

        boolean hurry = this.left > 0;
        if (this.door.open(hurry) && this.doorAt < 0) {
            this.doorAt = this.age;
        }

        if (this.doorAt >= 0 && !in.sliding && this.age - this.doorAt >= this.due(in)) {
            in.sliding = true;
            in.entity.inCase(false);
            in.entity.slide(in.spawn.add(this.door.step()), CommonConfig.CASE_LEAVE_SPEED.get() * (hurry ? 6.0 : 1.5));
            this.level.playSound(null, in.spawn.x, in.spawn.y, in.spawn.z, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.6F, 1.3F);
        } else if (in.entity.isRemoved() || in.sliding && in.entity.arrived()) {
            in.inside = false;
            in.launchedAt = this.age;
            this.tune(in.entity);
            in.entity.dock(wearer);
        }
    }

    private void tune(SuitPieceEntity entity) {
        if (pace(this.suit) < 0.8F || AbilityTuning.passive(this.suit, "assembly_seconds", 0.0F) > 0.0F) {
            entity.tune(1.8, 0.26, 4.0F);
        }
    }

    @Override
    protected void update() {
        LivingEntity wearer = this.wearer();
        if (wearer != null && this.age <= TIMEOUT && !this.lostPlacedItem(wearer)) {
            this.left = this.untilImpact(wearer);
            this.lastSeen = wearer.position();

            for (AssemblyDelivery.Inbound in : this.inbound) {
                if (!in.done) {
                    if (this.style == AssemblyDelivery.Style.NANO) {
                        if (this.age >= in.delay) {
                            if (in.piece == SuitPiece.CHEST) {
                                RecallFx.nanoSuit(this.level, wearer, true);
                            }

                            this.attach(wearer, in.piece);
                            in.done = true;
                        }
                    } else {
                        this.guide(wearer, in);
                    }
                }
            }

            this.showIncoming(wearer);
            if (this.faceplateCloseAt >= 0 && this.age >= this.faceplateCloseAt) {
                this.closeFaceplate(wearer);
            }

            boolean settled = this.style != AssemblyDelivery.Style.NANO || this.age > CommonConfig.NANO_FORM_TICKS.get();
            if (settled && this.inbound.stream().allMatch(inx -> inx.done) && (this.faceplateCloseAt < 0 || this.age >= this.faceplateCloseAt)) {
                this.complete(wearer);
            }
        } else {
            this.finishNow();
        }
    }

    private void guide(LivingEntity wearer, AssemblyDelivery.Inbound in) {
        if (in.entity != null) {
            in.entity.hurry(this.left);
        }

        if (in.inside) {
            this.leaveCase(wearer, in);
        } else if (in.entity == null) {
            if (this.age >= this.due(in)) {
                this.launch(wearer, in);
                in.launchedAt = this.age;
            }
        } else if (in.entity.isRemoved() || in.entity.arrived()) {
            in.entity.discard();
            this.lockOn(wearer, in);
        } else if (this.age - in.launchedAt > CommonConfig.PIECE_TIMEOUT.get()) {
            in.entity.discard();
            Vec3 at = in.piece.anchor(wearer);
            this.level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
            this.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 30, 0.4, 0.4, 0.4, 0.25);
            this.lockOn(wearer, in);
        }
    }

    private void launch(LivingEntity wearer, AssemblyDelivery.Inbound in) {
        Vec3 toward = in.piece.anchor(wearer).subtract(in.spawn);
        Vec3 start = toward.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.3, 0.0) : toward.normalize().scale(in.ghostTicks > 0 ? 0.25 : 0.8).add(0.0, 0.15, 0.0);
        float yaw = in.ghostTicks > 0 ? wearer.yBodyRot : (float)Math.toDegrees(Math.atan2(-toward.x, toward.z));
        SuitPieceEntity entity = SuitPieceEntity.create(this.level, this.suit, in.piece, in.spawn, start, yaw)
            .ghost(in.ghostTicks)
            .people(this.ownerId, this.wearerId);
        this.tune(entity);
        entity.dock(wearer);
        this.level.addFreshEntity(entity);
        in.entity = entity;
        if (in.ghostTicks > 0) {
            this.level.playSound(null, in.spawn.x, in.spawn.y, in.spawn.z, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.6F, 1.3F);
        }
    }

    /** Pauses between the pieces: below 1 the suit is quicker than usual. */
    private static float pace(SuitDefinition suit) {
        return AbilityTuning.passive(suit, "assembly_time", suit.has(SuitTrait.RAPID_ASSEMBLY) ? 0.5F : 1.0F);
    }

    private void lockOn(LivingEntity wearer, AssemblyDelivery.Inbound in) {
        this.attach(wearer, in.piece);
        RecallFx.lock(this.level, wearer, in.piece);
        in.done = true;
    }

    private void attach(LivingEntity wearer, SuitPiece piece) {
        for (EquipmentSlot slot : piece.slots()) {
            int index = SuitRack.index(slot);
            ItemStack ours = this.items.get(index);
            if (!this.placed[index]) {
                ItemStack old = wearer.getItemBySlot(slot);
                SuitAssembly.clear(ours);
                wearer.setItemSlot(slot, ours);
                this.placed[index] = true;
                this.returnOld(wearer, old);
            }

            SuitAssembly.attach(ours, slot, piece);
        }

        if (piece == SuitPiece.HELMET) {
            ItemStack helmet = this.items.get(SuitRack.index(EquipmentSlot.HEAD));
            if (this.style == AssemblyDelivery.Style.NANO) {
                SuitArmorItem.setFaceplateOpen(helmet, false);
            } else {
                SuitArmorItem.setFaceplateOpen(helmet, true);
                this.faceplateCloseAt = this.age + 8;
            }
        }
    }

    private void returnOld(LivingEntity wearer, ItemStack old) {
        if (NanoReactors.isPiece(old)) {
            ArmoryRecord other = ArmorySavedData.get(this.level.getServer()).get(SuitIds.get(old));
            if (other != null) {
                Homecoming.pieces(this.level.getServer(), other.owner(), other, List.of(old));
            }
        } else if (!old.isEmpty()) {
            giveBack(wearer, old);
        }
    }

    private void closeFaceplate(LivingEntity wearer) {
        this.faceplateCloseAt = -1;
        ItemStack helmet = this.items.get(SuitRack.index(EquipmentSlot.HEAD));
        if (SuitArmorItem.isFaceplateOpen(helmet)) {
            SuitArmorItem.setFaceplateOpen(helmet, false);
            this.level.playSound(null, wearer.getX(), wearer.getEyeY(), wearer.getZ(), ModSounds.FACEPLATE_CLOSE.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
        }
    }

    private void showIncoming(@Nullable LivingEntity wearer) {
        int mask = 0;

        for (AssemblyDelivery.Inbound in : this.inbound) {
            if (!in.done) {
                mask |= in.piece.bit();
            }
        }

        if (mask != this.shownIncoming && wearer instanceof ServerPlayer player) {
            this.shownIncoming = mask;
            ModNetwork.sendToPlayer(player, new IncomingPiecesPacket(mask));
        }
    }

    private void complete(LivingEntity wearer) {
        this.closeFaceplate(wearer);

        for (ItemStack stack : this.items) {
            SuitAssembly.markComplete(stack);
        }

        this.recordWorn(wearer);
        if (wearer instanceof ServerPlayer player) {
            RecallFx.hud(player, Component.translatable("hud.starkarmory.suit_online", Component.translatable(this.suit.translationKey())), false);
        }

        this.finish();
    }

    @Override
    public void finishNow() {
        for (AssemblyDelivery.Inbound in : this.inbound) {
            if (in.entity != null) {
                in.entity.release();
            }

            in.done = true;
        }

        LivingEntity wearer = this.wearer();
        this.showIncoming(wearer);
        NonNullList<ItemStack> left = NonNullList.withSize(4, ItemStack.EMPTY);

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            int index = SuitRack.index(slot);
            ItemStack ours = this.items.get(index);
            if (!this.placed[index]) {
                if (wearer != null) {
                    ItemStack old = wearer.getItemBySlot(slot);
                    wearer.setItemSlot(slot, ours);
                    this.placed[index] = true;
                    this.returnOld(wearer, old);
                } else {
                    left.set(index, ours);
                }
            }

            SuitAssembly.markComplete(ours);
            SuitArmorItem.setFaceplateOpen(ours, false);
        }

        if (wearer != null && SuitRack.SLOTS.length == this.countPlacedOn(wearer)) {
            this.recordWorn(wearer);
        } else {
            this.recordLoose();
        }

        this.finish();
        ArmoryRecord record = this.record();
        if (record != null) {
            // The wearer is gone: what never reached the body turns back.
            if (left.stream().noneMatch(ItemStack::isEmpty)) {
                Homecoming.suit(this.level.getServer(), record, left);
            } else {
                Homecoming.pieces(this.level.getServer(), record.owner(), record, left);
            }
        } else {
            for (ItemStack stack : left) {
                Containers.dropItemStack(this.level, this.lastSeen.x, this.lastSeen.y, this.lastSeen.z, stack);
            }
        }
    }

    private int countPlacedOn(LivingEntity wearer) {
        int count = 0;

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            if (wearer.getItemBySlot(slot) == this.items.get(SuitRack.index(slot))) {
                count++;
            }
        }

        return count;
    }

    private boolean lostPlacedItem(LivingEntity wearer) {
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            int index = SuitRack.index(slot);
            if (this.placed[index] && wearer.getItemBySlot(slot) != this.items.get(index)) {
                return true;
            }
        }

        return false;
    }

    private void recordWorn(LivingEntity wearer) {
        ArmoryRecord record = this.record();
        if (record != null) {
            record.setWorn(wearer.getUUID(), wearer.level().dimension(), wearer.blockPosition());
            record.updateEnergy(this.items.get(SuitRack.index(EquipmentSlot.CHEST)));
            ArmorySavedData.get(this.level.getServer()).changed(record);
        }
    }

    private void recordLoose() {
        ArmoryRecord record = this.record();
        if (record != null) {
            record.setLoose(this.level.dimension(), BlockPos.containing(this.lastSeen));
            ArmorySavedData.get(this.level.getServer()).changed(record);
        }
    }

    @Nullable
    private ArmoryRecord record() {
        return this.recordId == null ? null : ArmorySavedData.get(this.level.getServer()).get(this.recordId);
    }

    @Nullable
    private LivingEntity wearer() {
        return this.level.getEntity(this.wearerId) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    private static void giveBack(LivingEntity wearer, ItemStack stack) {
        if (wearer instanceof Player player) {
            SuitDamage.giveOrDrop(player, stack);
        } else {
            wearer.spawnAtLocation(stack);
        }
    }

    public UUID wearerId() {
        return this.wearerId;
    }

    @Override
    public boolean involves(Entity entity) {
        return entity.getUUID().equals(this.wearerId);
    }

    private static final class Inbound {
        final SuitPiece piece;
        final Vec3 spawn;
        final int delay;
        final int ghostTicks;
        @Nullable
        SuitPieceEntity entity;
        int launchedAt;
        boolean inside;
        boolean sliding;
        boolean done;

        Inbound(SuitPiece piece, Vec3 spawn, int delay, int ghostTicks) {
            this.piece = piece;
            this.spawn = spawn;
            this.delay = delay;
            this.ghostTicks = ghostTicks;
        }
    }

    public enum Style {
        FLY,
        NANO;
    }
}

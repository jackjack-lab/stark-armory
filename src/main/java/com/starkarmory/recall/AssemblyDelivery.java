package com.starkarmory.recall;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.entity.SuitPieceEntity;
import com.starkarmory.item.NanoHousingItem;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitDamage;
import com.starkarmory.suit.SuitDefinition;
import com.starkarmory.suit.SuitTrait;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
        SuitPiece.LEFT_GLOVE,
        SuitPiece.RIGHT_GLOVE,
        SuitPiece.LEFT_LEG,
        SuitPiece.RIGHT_LEG,
        SuitPiece.HELMET
    };
    private static final int NANO_STEP = 3;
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
                this.inbound.add(new AssemblyDelivery.Inbound(NANO_ORDER[i], Vec3.ZERO, 2 + i * 3, 0));
            }
        } else {
            for (SuitPiece piece : SuitPiece.values()) {
                int delay = suit.has(SuitTrait.RAPID_ASSEMBLY) ? piece.stage() * 2 + level.random.nextInt(3) : piece.stage() * 5 + level.random.nextInt(8);
                this.inbound.add(new AssemblyDelivery.Inbound(piece, spawns.getOrDefault(piece, wearer.position()), delay, fromCase ? 14 : 0));
            }
        }
    }

    @Override
    protected void update() {
        LivingEntity wearer = this.wearer();
        if (wearer != null && this.age <= 600 && !this.lostPlacedItem(wearer)) {
            this.lastSeen = wearer.position();
            int stage = this.currentStage();

            for (AssemblyDelivery.Inbound in : this.inbound) {
                if (!in.done) {
                    if (this.style == AssemblyDelivery.Style.NANO) {
                        if (this.age >= in.delay) {
                            this.attach(wearer, in.piece);
                            RecallFx.nano(this.level, wearer, in.piece, true);
                            in.done = true;
                        }
                    } else {
                        this.guide(wearer, in, stage);
                    }
                }
            }

            if (this.inbound.stream().allMatch(inx -> inx.done) && (this.faceplateCloseAt < 0 || this.age >= this.faceplateCloseAt)) {
                this.complete(wearer);
            }
        } else {
            this.finishNow();
        }
    }

    private void guide(LivingEntity wearer, AssemblyDelivery.Inbound in, int stage) {
        boolean turn = in.piece.stage() <= stage;
        if (in.entity == null) {
            if (this.age >= in.delay) {
                this.launch(wearer, in);
            }
        } else if (in.entity.isRemoved()) {
            if (turn) {
                in.entity = null;
                this.lockOn(wearer, in);
            }
        } else if (turn && in.entity.arrived()) {
            in.entity.discard();
            this.lockOn(wearer, in);
        } else {
            Vec3 goal = turn ? in.piece.anchor(wearer) : holdingPoint(wearer, in);
            in.entity.plan(goal, wearer.yBodyRot, turn);
        }
    }

    private void launch(LivingEntity wearer, AssemblyDelivery.Inbound in) {
        Vec3 toward = in.piece.anchor(wearer).subtract(in.spawn);
        Vec3 start = toward.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.3, 0.0) : toward.normalize().scale(in.ghostTicks > 0 ? 0.25 : 0.8).add(0.0, 0.15, 0.0);
        float yaw = in.ghostTicks > 0 ? wearer.yBodyRot : (float)Math.toDegrees(Math.atan2(-toward.x, toward.z));
        SuitPieceEntity entity = SuitPieceEntity.create(this.level, this.suit, in.piece, in.spawn, start, yaw)
            .ghost(in.ghostTicks)
            .people(this.ownerId, this.wearerId);
        if (this.suit.has(SuitTrait.RAPID_ASSEMBLY)) {
            entity.tune(1.8, 0.26, 4.0F);
        }

        this.level.addFreshEntity(entity);
        in.entity = entity;
        if (in.ghostTicks > 0) {
            this.level.playSound(null, in.spawn.x, in.spawn.y, in.spawn.z, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.6F, 1.3F);
        }
    }

    private static Vec3 holdingPoint(LivingEntity wearer, AssemblyDelivery.Inbound in) {
        Vec3 anchor = in.piece.anchor(wearer);
        Vec3 from = in.entity == null ? in.spawn : in.entity.center();
        Vec3 out = new Vec3(from.x - wearer.getX(), 0.0, from.z - wearer.getZ());
        if (out.lengthSqr() < 0.001) {
            out = new Vec3(in.piece.modelX() >= 0.0 ? 1.0 : -1.0, 0.0, 0.0);
        }

        return anchor.add(out.normalize().scale(2.2)).add(0.0, 0.6, 0.0);
    }

    private void lockOn(LivingEntity wearer, AssemblyDelivery.Inbound in) {
        this.attach(wearer, in.piece);
        RecallFx.lock(this.level, wearer, in.piece);
        in.done = true;
    }

    private int currentStage() {
        int stage = 5;

        for (AssemblyDelivery.Inbound in : this.inbound) {
            if (!in.done) {
                stage = Math.min(stage, in.piece.stage());
            }
        }

        return stage;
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
        if (!old.isEmpty() && !NanoHousingItem.holds(old, this.recordId)) {
            giveBack(wearer, old);
        }
    }

    private void complete(LivingEntity wearer) {
        ItemStack helmet = this.items.get(SuitRack.index(EquipmentSlot.HEAD));
        if (SuitArmorItem.isFaceplateOpen(helmet)) {
            SuitArmorItem.setFaceplateOpen(helmet, false);
            this.level.playSound(null, wearer.getX(), wearer.getEyeY(), wearer.getZ(), ModSounds.FACEPLATE_CLOSE.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
        }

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
        }

        LivingEntity wearer = this.wearer();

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
                    Containers.dropItemStack(this.level, this.lastSeen.x, this.lastSeen.y, this.lastSeen.z, ours);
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

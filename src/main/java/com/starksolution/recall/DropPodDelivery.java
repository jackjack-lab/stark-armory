package com.starksolution.recall;

import com.starksolution.ability.Shockwave;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.entity.DropPodEntity;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.SuitPieceEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class DropPodDelivery extends Delivery {
    private static final double FALL_HEIGHT = 70.0;
    private static final int LANDED_TICKS = 25;
    private static final int OPEN_TICKS = 20;
    private static final int TIMEOUT = 400;
    private static final double IMPACT_RADIUS = 4.5;
    private final UUID wearerId;
    @Nullable
    private final UUID ownerId;
    private final SuitDefinition suit;
    private final NonNullList<ItemStack> items;
    private final Vec3 landing;
    private final DropPodEntity pod;
    /** What the suit does once it is whole; opens for its wearer if there is nothing. */
    @Nullable
    private final Consumer<SuitShellEntity> then;
    private Vec3 lastSeen;
    private int stageTicks;
    /** From the ground up, the head last. */
    private static final SuitPiece[] ORDER = {
        SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT, SuitPiece.LEFT_LEG, SuitPiece.RIGHT_LEG, SuitPiece.CHEST, SuitPiece.LEFT_ARM, SuitPiece.RIGHT_ARM, SuitPiece.HELMET
    };
    private static final int BETWEEN_PIECES = 6;
    private static final int LAST_PIECE_TICKS = 40;
    private static final int LOCKED_TICKS = 5;
    private final List<SuitPieceEntity> pieces = new ArrayList<>();
    private final Set<SuitPieceEntity> placed = new HashSet<>();
    private int lastPlaced;

    private DropPodDelivery(
        ServerLevel level,
        @Nullable UUID recordId,
        LivingEntity wearer,
        @Nullable UUID ownerId,
        SuitDefinition suit,
        NonNullList<ItemStack> items,
        Vec3 landing,
        @Nullable Consumer<SuitShellEntity> then
    ) {
        super(level, recordId);
        this.then = then;
        this.wearerId = wearer.getUUID();
        this.ownerId = ownerId;
        this.suit = suit;
        this.items = items;
        this.landing = landing;
        this.lastSeen = wearer.position();
        float yaw = (float)(Mth.atan2(-(wearer.getX() - landing.x), wearer.getZ() - landing.z) * 180.0F / (float)Math.PI);
        double top = Math.min(landing.y + 70.0, level.getMaxBuildHeight() - 4);
        this.pod = DropPodEntity.create(level, new Vec3(landing.x, top, landing.z), yaw);
        level.addFreshEntity(this.pod);
        level.playSound(null, landing.x, landing.y, landing.z, ModSounds.MISSILE_LAUNCH.get(), SoundSource.NEUTRAL, 3.0F, 0.5F);
    }

    public static void launch(
        ServerLevel level,
        @Nullable UUID recordId,
        LivingEntity wearer,
        @Nullable UUID ownerId,
        SuitDefinition suit,
        NonNullList<ItemStack> items,
        Vec3 landing
    ) {
        launch(level, recordId, wearer, ownerId, suit, items, landing, null);
    }

    public static void launch(
        ServerLevel level,
        @Nullable UUID recordId,
        LivingEntity wearer,
        @Nullable UUID ownerId,
        SuitDefinition suit,
        NonNullList<ItemStack> items,
        Vec3 landing,
        @Nullable Consumer<SuitShellEntity> then
    ) {
        DeliveryManager.start(new DropPodDelivery(level, recordId, wearer, ownerId, suit, items, landing, then));
    }

    @Override
    protected void update() {
        LivingEntity wearer = this.wearer();
        if (wearer != null && this.age <= 400 && !this.pod.isRemoved()) {
            this.lastSeen = wearer.position();
            switch (this.pod.stage()) {
                case FALLING:
                    double speed = Math.min(2.8, 1.2 + this.age * 0.08);
                    if (this.pod.getY() - this.landing.y <= speed) {
                        this.impact();
                    } else {
                        this.pod.setDeltaMovement(0.0, -speed, 0.0);
                    }
                    break;
                case LANDED:
                    if (++this.stageTicks >= 25) {
                        this.pod.setStage(DropPodEntity.Stage.OPEN);
                        this.stageTicks = 0;
                        this.level
                            .playSound(
                                null, this.landing.x, this.landing.y + 1.0, this.landing.z, ModSounds.FACEPLATE_OPEN.get(), SoundSource.NEUTRAL, 1.5F, 0.5F
                            );
                    }
                    break;
                default:
                    if (++this.stageTicks >= 20) {
                        this.unpack(this.stageTicks - 20, wearer);
                    }
            }
        } else {
            this.finishNow();
        }
    }

    /** One piece after the other flies out and takes its place in the suit, in front of the door. */
    private void unpack(int ticks, LivingEntity wearer) {
        float yaw = this.pod.getYRot();
        Vec3 feet = this.inFront(this.landing);
        if (ticks % BETWEEN_PIECES == 0 && this.pieces.size() < ORDER.length) {
            SuitPiece piece = ORDER[this.pieces.size()];
            Vec3 door = this.landing.add(0.0, 1.3, 0.0);
            Vec3 push = Vec3.directionFromRotation(-25.0F, yaw).scale(0.3);
            SuitPieceEntity entity = SuitPieceEntity.create(this.level, this.suit, piece, door, push, yaw)
                .people(this.ownerId, this.wearerId)
                .harmless()
                .tune(0.32, 0.07, 0.0F)
                .ghost(LAST_PIECE_TICKS);
            entity.plan(piece.anchor(feet, yaw, this.suit.mech() ? MechEntity.SCALE : 1.0F), yaw, true);
            this.level.addFreshEntity(entity);
            this.pieces.add(entity);
            this.level.playSound(null, door.x, door.y, door.z, ModSounds.NANO_FORM.get(), SoundSource.NEUTRAL, 0.5F, 1.3F);
        }

        for (SuitPieceEntity piece : this.pieces) {
            if (piece.arrived() && this.placed.add(piece)) {
                Vec3 at = piece.center();
                this.lastPlaced = ticks;
                this.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.2, 0.2, 0.2, 0.08);
                this.level.playSound(null, at.x, at.y, at.z, ModSounds.METAL_CLANK.get(), SoundSource.NEUTRAL, 0.8F, 0.8F + 0.05F * this.placed.size());
            }
        }

        boolean whole = this.placed.size() == ORDER.length && ticks >= this.lastPlaced + LOCKED_TICKS;
        if (whole || ticks > ORDER.length * BETWEEN_PIECES + LAST_PIECE_TICKS) {
            this.release(wearer, this.landing);
        }
    }

    private Vec3 inFront(Vec3 where) {
        return where.add(Vec3.directionFromRotation(0.0F, this.pod.getYRot()).scale(2.2));
    }

    private void impact() {
        this.pod.setDeltaMovement(Vec3.ZERO);
        this.pod.setPos(this.landing.x, this.landing.y, this.landing.z);
        this.pod.setStage(DropPodEntity.Stage.LANDED);
        this.stageTicks = 0;
        Player owner = this.ownerId == null ? null : this.level.getPlayerByUUID(this.ownerId);
        Shockwave.blast(this.level, this.pod, owner, this.landing, 4.5, 8.0F, 1.6F);
        Shockwave.effects(this.level, this.pod, this.landing, 4.5, 2.5F, 1.4F);
        this.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.landing.x, this.landing.y + 0.5, this.landing.z, 1, 0.0, 0.0, 0.0, 0.0);
        this.level.playSound(null, this.landing.x, this.landing.y, this.landing.z, ModSounds.EXPLOSION.get(), SoundSource.NEUTRAL, 2.5F, 0.7F);
    }

    private void release(@Nullable LivingEntity wearer, Vec3 where) {
        Vec3 out = this.inFront(where);
        // They stay in the picture until the suit is there to be seen.
        this.pieces.forEach(piece -> piece.fadeIn(2));
        SuitShellEntity shell = SuitShellEntity.forSuit(this.level, this.suit, this.items, out, this.pod.getYRot(), this.recordId, this.ownerId);
        ArmorySavedData data = ArmorySavedData.get(this.level.getServer());
        ArmoryRecord record = data.get(this.recordId);
        if (record != null) {
            record.setShell(shell.getUUID(), this.level.dimension(), BlockPos.containing(out), this.items);
            data.changed(record);
        }

        this.level.addFreshEntity(shell);
        if (this.then != null) {
            this.then.accept(shell);
        } else if (wearer != null) {
            shell.openFor(wearer);
        }

        this.finish();
    }

    @Override
    public void finishNow() {
        if (!this.isDone()) {
            boolean landed = this.pod.stage() != DropPodEntity.Stage.FALLING;
            if (!landed) {
                this.pod.discard();
            }

            Vec3 where = landed && this.level.isLoaded(BlockPos.containing(this.landing)) ? this.landing : this.lastSeen;
            this.release(null, where);
        }
    }

    @Override
    public boolean involves(Entity entity) {
        return entity.getUUID().equals(this.wearerId);
    }

    @Nullable
    private LivingEntity wearer() {
        return this.level.getEntity(this.wearerId) instanceof LivingEntity living && living.isAlive() ? living : null;
    }
}

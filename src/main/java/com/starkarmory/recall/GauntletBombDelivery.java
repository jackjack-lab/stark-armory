package com.starkarmory.recall;

import com.starkarmory.ability.AbilityExplosions;
import com.starkarmory.ability.AbilityTargets;
import com.starkarmory.entity.SuitPieceEntity;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitDefinition;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class GauntletBombDelivery extends Delivery {
    private static final int SEEK_TICKS = 30;
    private static final int FUSE_TICKS = 200;
    private static final int GIVE_UP_TICKS = 400;
    private static final double RANGE = 24.0;
    private static final float BLAST_RADIUS = 3.0F;
    private static final Map<UUID, GauntletBombDelivery> ACTIVE = new HashMap<>();
    private final UUID ownerId;
    private final ItemStack chest;
    private final SuitPieceEntity entity;
    private final Vec3 aim;
    private final float damage;
    private GauntletBombDelivery.Phase phase = GauntletBombDelivery.Phase.SEEKING;
    private int stuckTo = -1;
    private Vec3 stuckAt;
    private int stuckAge;

    private GauntletBombDelivery(ServerLevel level, ServerPlayer owner, ItemStack chest, SuitPieceEntity entity, Vec3 aim, float damage) {
        super(level, null);
        this.ownerId = owner.getUUID();
        this.chest = chest;
        this.entity = entity;
        this.aim = aim;
        this.damage = damage;
    }

    public static boolean armed(ServerPlayer owner) {
        GauntletBombDelivery bomb = ACTIVE.get(owner.getUUID());
        return bomb != null && !bomb.isDone() && bomb.phase != GauntletBombDelivery.Phase.RETURNING;
    }

    public static void trigger(ServerPlayer owner) {
        GauntletBombDelivery bomb = ACTIVE.get(owner.getUUID());
        if (bomb != null && !bomb.isDone() && bomb.phase != GauntletBombDelivery.Phase.RETURNING) {
            bomb.detonate(owner);
        }
    }

    public static boolean fire(ServerPlayer owner, SuitDefinition suit, float damage) {
        ItemStack chest = owner.getItemBySlot(EquipmentSlot.CHEST);
        if (SuitAssembly.isLaunched(chest, SuitPiece.RIGHT_GLOVE)) {
            return false;
        }

        ServerLevel level = owner.serverLevel();
        Vec3 look = owner.getLookAngle();
        Vec3 from = SuitPiece.RIGHT_GLOVE.anchor(owner);
        Vec3 aim = owner.getEyePosition().add(look.scale(24.0));
        SuitAssembly.setLaunched(chest, SuitPiece.RIGHT_GLOVE, true);
        SuitPieceEntity entity = SuitPieceEntity.create(level, suit, SuitPiece.RIGHT_GLOVE, from, look.scale(1.2), owner.getYRot())
            .tune(1.7, 0.45, 2.0F)
            .people(owner.getUUID(), owner.getUUID());
        entity.plan(aim, owner.getYRot(), false);
        level.addFreshEntity(entity);
        level.playSound(null, from.x, from.y, from.z, ModSounds.MISSILE_LAUNCH.get(), SoundSource.PLAYERS, 0.8F, 1.4F);
        GauntletBombDelivery bomb = new GauntletBombDelivery(level, owner, chest, entity, aim, damage);
        ACTIVE.put(owner.getUUID(), bomb);
        DeliveryManager.start(bomb);
        return true;
    }

    @Override
    protected void update() {
        ServerPlayer owner = this.owner();
        if (owner != null && owner.getItemBySlot(EquipmentSlot.CHEST) == this.chest && !this.entity.isRemoved() && this.age <= 400) {
            switch (this.phase) {
                case SEEKING:
                    this.seek();
                    break;
                case STUCK:
                    this.hold();
                    if (++this.stuckAge > 200) {
                        this.detonate(owner);
                    }
                    break;
                case RETURNING:
                    if (this.entity.arrived()) {
                        this.entity.discard();
                        SuitAssembly.setLaunched(this.chest, SuitPiece.RIGHT_GLOVE, false);
                        RecallFx.lock(this.level, owner, SuitPiece.RIGHT_GLOVE);
                        this.end();
                        return;
                    }

                    this.entity.plan(SuitPiece.RIGHT_GLOVE.anchor(owner), owner.yBodyRot, true);
            }
        } else {
            this.finishNow();
        }
    }

    private void seek() {
        if (this.entity.hits() > 0) {
            LivingEntity victim = this.level
                .getEntitiesOfClass(
                    LivingEntity.class,
                    this.entity.getBoundingBox().inflate(2.0),
                    e -> e.isAlive() && !e.getUUID().equals(this.ownerId) && AbilityTargets.canHarm(this.owner(), e)
                )
                .stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(this.entity)))
                .orElse(null);
            this.stick(victim);
        } else if (this.entity.blocked()) {
            this.stick(null);
        } else if (this.age <= 30 && !(this.entity.center().distanceTo(this.aim) < 1.0)) {
            this.entity.plan(this.aim, this.entity.getYRot(), false);
        } else {
            this.stick(null);
        }
    }

    private void stick(@Nullable LivingEntity victim) {
        this.phase = GauntletBombDelivery.Phase.STUCK;
        this.stuckTo = victim == null ? -1 : victim.getId();
        this.stuckAt = this.entity.center();
        this.level.playSound(null, this.stuckAt.x, this.stuckAt.y, this.stuckAt.z, ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
        this.hold();
    }

    private void hold() {
        Entity victim = this.stuckTo < 0 ? null : this.level.getEntity(this.stuckTo);
        if (victim != null && victim.isAlive()) {
            this.stuckAt = victim.getBoundingBox().getCenter().add(0.0, victim.getBbHeight() * 0.2, 0.0);
        }

        this.entity.setDeltaMovement(Vec3.ZERO);
        this.entity.setCenter(this.stuckAt);
        this.entity.plan(this.stuckAt, this.entity.getYRot(), false);
        if (this.stuckAge % 10 == 0) {
            this.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.stuckAt.x, this.stuckAt.y, this.stuckAt.z, 3, 0.1, 0.1, 0.1, 0.02);
            this.level
                .playSound(
                    null,
                    this.stuckAt.x,
                    this.stuckAt.y,
                    this.stuckAt.z,
                    SoundEvents.NOTE_BLOCK_HAT.value(),
                    SoundSource.PLAYERS,
                    0.6F,
                    1.6F + this.stuckAge / 200.0F
                );
        }
    }

    private void detonate(ServerPlayer owner) {
        Vec3 at = this.entity.center();
        AbilityExplosions.detonate(this.entity, owner, at, 3.0F, this.damage);
        this.phase = GauntletBombDelivery.Phase.RETURNING;
        this.stuckTo = -1;
        this.entity.plan(SuitPiece.RIGHT_GLOVE.anchor(owner), owner.yBodyRot, true);
    }

    @Override
    public void finishNow() {
        this.entity.release();
        SuitAssembly.setLaunched(this.chest, SuitPiece.RIGHT_GLOVE, false);
        this.end();
    }

    private void end() {
        ACTIVE.remove(this.ownerId, this);
        this.finish();
    }

    @Nullable
    private ServerPlayer owner() {
        ServerPlayer player = this.level.getServer().getPlayerList().getPlayer(this.ownerId);
        return player != null && player.isAlive() && player.level() == this.level ? player : null;
    }

    @Override
    public boolean involves(Entity entity) {
        return entity.getUUID().equals(this.ownerId);
    }

    private enum Phase {
        SEEKING,
        STUCK,
        RETURNING;
    }
}

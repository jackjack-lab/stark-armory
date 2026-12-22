package com.starkarmory.recall;

import com.starkarmory.ability.AbilityExplosions;
import com.starkarmory.entity.SuitPieceEntity;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitDefinition;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class RocketPunchDelivery extends Delivery {
    private static final int OUT_TICKS = 20;
    private static final int GIVE_UP_TICKS = 200;
    private static final double RANGE = 24.0;
    private final UUID ownerId;
    private final SuitPiece piece;
    private final ItemStack chest;
    private final SuitPieceEntity entity;
    private final Vec3 aim;
    private final float damage;
    private boolean returning;

    private RocketPunchDelivery(ServerLevel level, ServerPlayer owner, SuitPiece piece, ItemStack chest, SuitPieceEntity entity, Vec3 aim, float damage) {
        super(level, null);
        this.ownerId = owner.getUUID();
        this.piece = piece;
        this.chest = chest;
        this.entity = entity;
        this.aim = aim;
        this.damage = damage;
    }

    public static boolean fire(ServerPlayer owner, SuitDefinition suit, float damage) {
        ItemStack chest = owner.getItemBySlot(EquipmentSlot.CHEST);
        SuitPiece glove = !SuitAssembly.isLaunched(chest, SuitPiece.RIGHT_GLOVE)
            ? SuitPiece.RIGHT_GLOVE
            : (!SuitAssembly.isLaunched(chest, SuitPiece.LEFT_GLOVE) ? SuitPiece.LEFT_GLOVE : null);
        if (glove == null) {
            return false;
        }

        ServerLevel level = owner.serverLevel();
        Vec3 look = owner.getLookAngle();
        Vec3 from = glove.anchor(owner);
        Vec3 aim = owner.getEyePosition().add(look.scale(24.0));
        SuitAssembly.setLaunched(chest, glove, true);
        SuitPieceEntity entity = SuitPieceEntity.create(level, suit, glove, from, look.scale(1.2), owner.getYRot())
            .tune(1.9, 0.45, damage)
            .people(owner.getUUID(), owner.getUUID());
        entity.plan(aim, owner.getYRot(), false);
        level.addFreshEntity(entity);
        level.playSound(null, from.x, from.y, from.z, ModSounds.MISSILE_LAUNCH.get(), SoundSource.PLAYERS, 0.9F, 1.2F);
        DeliveryManager.start(new RocketPunchDelivery(level, owner, glove, chest, entity, aim, damage));
        return true;
    }

    @Override
    protected void update() {
        ServerPlayer owner = this.owner();
        if (owner != null && owner.getItemBySlot(EquipmentSlot.CHEST) == this.chest && !this.entity.isRemoved() && this.age <= 200) {
            if (!this.returning && (this.entity.hits() > 0 || this.entity.blocked() || this.age > 20 || this.entity.center().distanceTo(this.aim) < 1.0)) {
                this.returning = true;
                if (this.entity.hits() > 0 || this.entity.blocked()) {
                    AbilityExplosions.detonate(this.entity, owner, this.entity.center(), 1.2F, this.damage * 0.4F);
                }
            }

            if (!this.returning) {
                this.entity.plan(this.aim, owner.getYRot(), false);
            } else if (this.entity.arrived()) {
                this.entity.discard();
                SuitAssembly.setLaunched(this.chest, this.piece, false);
                RecallFx.lock(this.level, owner, this.piece);
                this.finish();
            } else {
                this.entity.plan(this.piece.anchor(owner), owner.yBodyRot, true);
            }
        } else {
            this.finishNow();
        }
    }

    @Override
    public void finishNow() {
        this.entity.release();
        SuitAssembly.setLaunched(this.chest, this.piece, false);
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
}

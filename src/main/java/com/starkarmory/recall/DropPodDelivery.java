package com.starkarmory.recall;

import com.starkarmory.ability.Shockwave;
import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.entity.DropPodEntity;
import com.starkarmory.entity.SuitShellEntity;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitDefinition;
import java.util.UUID;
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
    private Vec3 lastSeen;
    private int stageTicks;

    private DropPodDelivery(
        ServerLevel level,
        @Nullable UUID recordId,
        LivingEntity wearer,
        @Nullable UUID ownerId,
        SuitDefinition suit,
        NonNullList<ItemStack> items,
        Vec3 landing
    ) {
        super(level, recordId);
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
        DeliveryManager.start(new DropPodDelivery(level, recordId, wearer, ownerId, suit, items, landing));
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
                        this.release(wearer, this.landing);
                    }
            }
        } else {
            this.finishNow();
        }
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
        Vec3 out = where.add(Vec3.directionFromRotation(0.0F, this.pod.getYRot()).scale(2.2));
        SuitShellEntity shell = SuitShellEntity.forSuit(this.level, this.suit, this.items, out, this.pod.getYRot(), this.recordId, this.ownerId);
        ArmorySavedData data = ArmorySavedData.get(this.level.getServer());
        ArmoryRecord record = data.get(this.recordId);
        if (record != null) {
            record.setShell(shell.getUUID(), this.level.dimension(), BlockPos.containing(out), this.items);
            data.changed(record);
        }

        this.level.addFreshEntity(shell);
        if (wearer != null) {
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

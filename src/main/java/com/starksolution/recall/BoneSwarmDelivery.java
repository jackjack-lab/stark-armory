package com.starksolution.recall;

import com.starksolution.ability.AbilityTargets;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BoneSwarmDelivery extends Delivery {
    private static final int OUT_TICKS = 40;
    private static final int THROW_TICKS = 24;
    private static final double THROW_RANGE = 28.0;
    private static final String NEXT_THROW = "starkarmory.next_throw";
    private static final int GIVE_UP_TICKS = 240;
    private static final SuitPiece[] ORDER = new SuitPiece[]{
        SuitPiece.RIGHT_ARM, SuitPiece.LEFT_ARM, SuitPiece.RIGHT_LEG, SuitPiece.LEFT_LEG, SuitPiece.RIGHT_BOOT, SuitPiece.LEFT_BOOT
    };
    private final UUID ownerId;
    private final List<BoneSwarmDelivery.Flight> flights;
    private int orbitTicks;
    @Nullable
    private Vec3 aim;

    private BoneSwarmDelivery(ServerLevel level, ServerPlayer owner, List<BoneSwarmDelivery.Flight> flights) {
        super(level, null);
        this.ownerId = owner.getUUID();
        this.flights = flights;
    }

    public static boolean fire(ServerPlayer owner, SuitDefinition suit, List<LivingEntity> targets, float damage) {
        ServerLevel level = owner.serverLevel();
        List<BoneSwarmDelivery.Flight> flights = new ArrayList<>();

        for (SuitPiece piece : ORDER) {
            if (flights.size() >= targets.size()) {
                break;
            }

            ItemStack[] stacks = stacksOf(owner, piece);
            if (stacks != null) {
                LivingEntity target = targets.get(flights.size());
                Vec3 from = piece.anchor(owner);
                Vec3 toward = target.getBoundingBox().getCenter().subtract(from).normalize();

                for (ItemStack stack : stacks) {
                    SuitAssembly.setLaunched(stack, piece, true);
                }

                SuitPieceEntity entity = SuitPieceEntity.create(level, suit, piece, from, toward.scale(0.9).add(0.0, 0.3, 0.0), owner.getYRot())
                    .tune(1.8, 0.5, damage)
                    .people(owner.getUUID(), owner.getUUID());
                entity.plan(target.getBoundingBox().getCenter(), owner.getYRot(), false);
                level.addFreshEntity(entity);
                flights.add(new BoneSwarmDelivery.Flight(piece, stacks, entity, target.getId()));
            }
        }

        if (flights.isEmpty()) {
            return false;
        }

        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.PIECE_WHOOSH.get(), SoundSource.PLAYERS, 1.2F, 0.8F);
        DeliveryManager.start(new BoneSwarmDelivery(level, owner, flights));
        return true;
    }

    /** Arms, legs and boots circle around the wearer for a while and come back on. */
    public static boolean scatter(ServerPlayer owner, SuitDefinition suit, int ticks) {
        ServerLevel level = owner.serverLevel();
        List<BoneSwarmDelivery.Flight> flights = new ArrayList<>();
        for (SuitPiece piece : ORDER) {
            ItemStack[] stacks = stacksOf(owner, piece);
            if (stacks != null) {
                for (ItemStack stack : stacks) {
                    SuitAssembly.setLaunched(stack, piece, true);
                }

                Vec3 from = piece.anchor(owner);
                Vec3 out = from.subtract(owner.position()).multiply(1.0, 0.0, 1.0);
                SuitPieceEntity entity = SuitPieceEntity.create(level, suit, piece, from, out.normalize().scale(0.5), owner.getYRot())
                    .tune(0.9, 0.3, 0.0F)
                    .people(owner.getUUID(), owner.getUUID())
                    .harmless();
                level.addFreshEntity(entity);
                flights.add(new BoneSwarmDelivery.Flight(piece, stacks, entity, -1));
            }
        }

        if (flights.isEmpty()) {
            return false;
        }

        BoneSwarmDelivery delivery = new BoneSwarmDelivery(level, owner, flights);
        delivery.orbitTicks = Math.max(1, ticks - 8);
        DeliveryManager.start(delivery);
        return true;
    }

    /** Throws the next piece in turn at whatever the owner looks at. */
    public static boolean throwNext(ServerPlayer owner, SuitDefinition suit, float damage) {
        SuitPiece[] all = {
            SuitPiece.RIGHT_ARM, SuitPiece.LEFT_ARM, SuitPiece.RIGHT_LEG, SuitPiece.LEFT_LEG,
            SuitPiece.RIGHT_BOOT, SuitPiece.LEFT_BOOT, SuitPiece.CHEST, SuitPiece.HELMET
        };
        int first = owner.getPersistentData().getInt(NEXT_THROW);
        for (int i = 0; i < all.length; i++) {
            SuitPiece piece = all[(first + i) % all.length];
            ItemStack[] stacks = stacksOf(owner, piece);
            if (stacks == null) {
                continue;
            }

            ServerLevel level = owner.serverLevel();
            owner.getPersistentData().putInt(NEXT_THROW, (first + i + 1) % all.length);
            for (ItemStack stack : stacks) {
                SuitAssembly.setLaunched(stack, piece, true);
            }

            Vec3 look = owner.getLookAngle();
            Vec3 aim = AbilityTargets.beamEnd(level, owner, owner.getEyePosition(), look, THROW_RANGE);
            Vec3 from = piece.anchor(owner);
            SuitPieceEntity entity = SuitPieceEntity.create(level, suit, piece, from, aim.subtract(from).normalize().scale(1.4), owner.getYRot())
                .tune(2.0, 0.6, damage)
                .people(owner.getUUID(), owner.getUUID())
                .exact();
            entity.plan(aim, owner.getYRot(), false);
            level.addFreshEntity(entity);
            BoneSwarmDelivery delivery = new BoneSwarmDelivery(level, owner, List.of(new BoneSwarmDelivery.Flight(piece, stacks, entity, -1)));
            delivery.aim = aim;
            level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.PIECE_WHOOSH.get(), SoundSource.PLAYERS, 1.0F, 1.1F);
            DeliveryManager.start(delivery);
            return true;
        }

        return false;
    }

    private static Vec3 orbit(ServerPlayer owner, int index, int count, int age) {
        double angle = Math.PI * 2.0 * index / count + age * 0.22;
        return owner.position().add(Math.cos(angle) * 1.7, 0.4 + 1.3 * index / count, Math.sin(angle) * 1.7);
    }

    @Nullable
    private static ItemStack[] stacksOf(ServerPlayer owner, SuitPiece piece) {
        EquipmentSlot[] slots = piece.slots();
        ItemStack[] stacks = new ItemStack[slots.length];

        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = owner.getItemBySlot(slots[i]);
            if (!SuitAssembly.has(stack, slots[i], piece) || SuitAssembly.isLaunched(stack, piece)) {
                return null;
            }

            stacks[i] = stack;
        }

        return stacks;
    }

    @Override
    protected void update() {
        ServerPlayer owner = this.owner();
        if (owner != null && this.age <= 240) {
            boolean all = true;

            for (BoneSwarmDelivery.Flight flight : this.flights) {
                if (!flight.done) {
                    if (this.wornStill(owner, flight) && !flight.entity.isRemoved()) {
                        all = false;
                        if (this.age <= this.orbitTicks) {
                            flight.entity.plan(orbit(owner, this.flights.indexOf(flight), this.flights.size(), this.age), owner.getYRot(), false);
                            continue;
                        }

                        if (this.aim != null && !flight.returning) {
                            if (this.age <= THROW_TICKS
                                && flight.entity.hits() <= 0
                                && !flight.entity.blocked()
                                && flight.entity.center().distanceTo(this.aim) > 1.0) {
                                flight.entity.plan(this.aim, flight.entity.getYRot(), false);
                                continue;
                            }

                            flight.entity.harmless();
                        }

                        if (!flight.returning) {
                            Entity target = this.level.getEntity(flight.targetId);
                            if (target != null && target.isAlive() && flight.entity.hits() <= 0 && !flight.entity.blocked() && this.age <= 40) {
                                flight.entity.plan(target.getBoundingBox().getCenter(), flight.entity.getYRot(), false);
                                continue;
                            }

                            flight.returning = true;
                        }

                        if (flight.entity.arrived()) {
                            flight.entity.discard();
                            this.land(flight);
                            RecallFx.lock(this.level, owner, flight.piece);
                        } else {
                            flight.entity.dock(owner);
                        }
                    } else {
                        this.land(flight);
                    }
                }
            }

            if (all) {
                this.finish();
            }
        } else {
            this.finishNow();
        }
    }

    private boolean wornStill(ServerPlayer owner, BoneSwarmDelivery.Flight flight) {
        EquipmentSlot[] slots = flight.piece.slots();

        for (int i = 0; i < slots.length; i++) {
            if (owner.getItemBySlot(slots[i]) != flight.stacks[i]) {
                return false;
            }
        }

        return true;
    }

    private void land(BoneSwarmDelivery.Flight flight) {
        for (ItemStack stack : flight.stacks) {
            SuitAssembly.setLaunched(stack, flight.piece, false);
        }

        flight.done = true;
    }

    @Override
    public void finishNow() {
        for (BoneSwarmDelivery.Flight flight : this.flights) {
            if (!flight.done) {
                flight.entity.release();
                this.land(flight);
            }
        }

        this.finish();
    }

    @Nullable
    private ServerPlayer owner() {
        return this.level.getPlayerByUUID(this.ownerId) instanceof ServerPlayer player && player.isAlive() ? player : null;
    }

    @Override
    public boolean involves(Entity entity) {
        return entity.getUUID().equals(this.ownerId);
    }

    private static final class Flight {
        final SuitPiece piece;
        final ItemStack[] stacks;
        final SuitPieceEntity entity;
        final int targetId;
        boolean returning;
        boolean done;

        Flight(SuitPiece piece, ItemStack[] stacks, SuitPieceEntity entity, int targetId) {
            this.piece = piece;
            this.stacks = stacks;
            this.entity = entity;
            this.targetId = targetId;
        }
    }
}

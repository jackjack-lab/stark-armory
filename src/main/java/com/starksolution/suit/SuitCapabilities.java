package com.starksolution.suit;

import com.starksolution.energy.SuitPowerHandler;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.config.CommonConfig;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitPiece;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The only place that decides what a wearer can do with the pieces that are mounted right now.
 * It reads the armor slots (synced to every client), so server and client always agree.
 * Pieces of different suits do not add up: the chest decides the suit, then boots, legs, helmet.
 */
public final class SuitCapabilities {
    private static final EquipmentSlot[] PRIORITY = {EquipmentSlot.CHEST, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.HEAD};
    private static final SuitCapabilities NONE = new SuitCapabilities(null, 0);
    private static final int FULL = SuitPiece.bodyMask();
    @Nullable
    private final SuitDefinition suit;
    private final int mask;

    private SuitCapabilities(@Nullable SuitDefinition suit, int mask) {
        this.suit = suit;
        this.mask = mask;
    }

    /** What the wearer can do: nothing at all while the suit is switched off. */
    public static SuitCapabilities of(LivingEntity entity) {
        return SuitPowerHandler.online(entity) ? mounted(entity) : NONE;
    }

    /** What is on the body, powered or not. */
    public static SuitCapabilities mounted(LivingEntity entity) {
        SuitDefinition suit = null;
        int mask = 0;

        for (EquipmentSlot slot : PRIORITY) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.getItem() instanceof SuitArmorItem item && item.getEquipmentSlot() == slot) {
                int mounted = SuitAssembly.mask(stack, slot);
                if (mounted != 0 && (suit == null || suit == item.definition())) {
                    suit = item.definition();
                    mask |= mounted;
                }
            }
        }

        return suit == null ? NONE : new SuitCapabilities(suit, mask);
    }

    /** The suit, only when all eight pieces are mounted. */
    @Nullable
    public static SuitDefinition fullSuit(LivingEntity entity) {
        SuitCapabilities caps = of(entity);
        return caps.full() ? caps.suit : null;
    }

    /** The suit worn whole, even if it is switched off. */
    @Nullable
    public static SuitDefinition wornSuit(LivingEntity entity) {
        SuitCapabilities caps = mounted(entity);
        return caps.full() ? caps.suit : null;
    }

    @Nullable
    public SuitDefinition suit() {
        return this.suit;
    }

    public int mask() {
        return this.mask;
    }

    public boolean any() {
        return this.mask != 0;
    }

    public boolean full() {
        return this.mask == FULL;
    }

    public boolean has(SuitPiece piece) {
        return (this.mask & piece.bit()) != 0;
    }

    public boolean chest() {
        return this.has(SuitPiece.CHEST);
    }

    public boolean helmet() {
        return this.has(SuitPiece.HELMET);
    }

    public boolean arm(boolean left) {
        return this.has(left ? SuitPiece.LEFT_ARM : SuitPiece.RIGHT_ARM);
    }

    public int boots() {
        return this.count(SuitPiece.LEFT_BOOT, SuitPiece.RIGHT_BOOT);
    }

    public int legs() {
        return this.count(SuitPiece.LEFT_LEG, SuitPiece.RIGHT_LEG);
    }

    private int count(SuitPiece a, SuitPiece b) {
        return (this.has(a) ? 1 : 0) + (this.has(b) ? 1 : 0);
    }

    public boolean canFly() {
        return this.suit != null && this.boots() == 2 && this.suit.stats().canFly();
    }

    /** A single boot only softens the fall, and badly. */
    public boolean unstableHover() {
        return this.suit != null && this.boots() == 1 && this.suit.stats().canFly();
    }

    public boolean canBoost() {
        return this.canFly() && this.legs() == 2 && this.chest();
    }

    /** Share of the suit's flight speed: every group of pieces adds its own part. */
    public float flightFactor() {
        if (!this.canFly()) {
            return 0.0F;
        }

        if (this.full()) {
            return 1.0F;
        }

        double factor = CommonConfig.PARTIAL_FLIGHT_BOOTS.get();
        if (this.legs() == 2) {
            factor += CommonConfig.PARTIAL_FLIGHT_LEGS.get();
        }

        if (this.chest()) {
            factor += CommonConfig.PARTIAL_FLIGHT_CHEST.get();
        }

        return (float)Mth.clamp(factor, 0.05, 1.0);
    }

    public boolean absorbsFall() {
        return this.full() || this.boots() == 2;
    }

    public double runBonus() {
        return CommonConfig.LEGS_SPEED_BONUS.get() * this.legs() / 2.0;
    }

    public double jumpBonus() {
        return CommonConfig.LEGS_JUMP_BONUS.get() * this.legs() / 2.0;
    }

    public float punchBonus() {
        return this.arm(false) || this.arm(true) ? CommonConfig.ARM_PUNCH_BONUS.get().floatValue() : 0.0F;
    }

    public float repulsorPower(boolean left) {
        if (!this.chest()) {
            return 0.0F;
        }

        return this.full() || this.arm(left) ? 1.0F : CommonConfig.PARTIAL_WEAPON_POWER.get().floatValue();
    }

    public float unibeamPower() {
        if (!this.chest()) {
            return 0.0F;
        }

        return this.full() ? 1.0F : CommonConfig.PARTIAL_WEAPON_POWER.get().floatValue();
    }

    public boolean allows(Ability ability) {
        return this.full() || this.chest() && (ability.slot() == AbilitySlot.REPULSOR || ability.slot() == AbilitySlot.UNIBEAM);
    }

    /** Energy the mounted pieces can draw on: the reactor, or their small reserves while there is no chest. */
    public int energy(LivingEntity entity) {
        if (this.any() && (this.chest() || SuitEnergy.hasChestReactor(entity))) {
            return SuitEnergy.get(entity);
        }

        int total = 0;

        for (EquipmentSlot slot : PRIORITY) {
            if (this.powered(entity, slot)) {
                total += SuitEnergy.reserve(entity.getItemBySlot(slot));
            }
        }

        return total;
    }

    /** All the small batteries of the mounted pieces, full. */
    public int reserveCapacity(LivingEntity entity) {
        int total = 0;
        for (EquipmentSlot slot : PRIORITY) {
            if (this.powered(entity, slot)) {
                total += SuitEnergy.reserveCapacity();
            }
        }

        return total;
    }

    public void drain(LivingEntity entity, int amount) {
        if (this.chest() || SuitEnergy.hasChestReactor(entity)) {
            SuitEnergy.extract(entity, amount, false);
            return;
        }

        for (EquipmentSlot slot : PRIORITY) {
            if (amount > 0 && this.powered(entity, slot)) {
                ItemStack stack = entity.getItemBySlot(slot);
                int taken = Math.min(amount, SuitEnergy.reserve(stack));
                SuitEnergy.setReserve(stack, SuitEnergy.reserve(stack) - taken);
                amount -= taken;
            }
        }
    }

    /** With the reactor online the pieces fill their reserves again from it. */
    public void refillReserves(LivingEntity entity) {
        if (this.chest()) {
            for (EquipmentSlot slot : PRIORITY) {
                if (this.powered(entity, slot)) {
                    ItemStack stack = entity.getItemBySlot(slot);
                    int missing = SuitEnergy.reserveCapacity() - SuitEnergy.reserve(stack);
                    if (missing > 0) {
                        int moved = SuitEnergy.extract(entity, Math.min(missing, 200), false);
                        SuitEnergy.setReserve(stack, SuitEnergy.reserve(stack) + moved);
                    }
                }
            }
        }
    }

    private boolean powered(LivingEntity entity, EquipmentSlot slot) {
        return entity.getItemBySlot(slot).getItem() instanceof SuitArmorItem item
            && item.definition() == this.suit
            && (this.mask & SuitPiece.fullMask(slot)) != 0;
    }
}

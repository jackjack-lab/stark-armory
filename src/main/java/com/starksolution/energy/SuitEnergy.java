package com.starksolution.energy;

import com.starksolution.suit.SuitCapabilities;
import net.minecraft.world.entity.player.Player;
import com.starksolution.suit.SuitAccess;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.config.CommonConfig;
import com.starksolution.item.SuitArmorItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class SuitEnergy {
    public static final String TAG = "Energy";

    private SuitEnergy() {
    }

    public static ItemStack reactor(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof SuitArmorItem ? chest : ItemStack.EMPTY;
    }

    // What a wearer draws on: the mech they drive, the reactor in their chest, or else the battery of the suit.

    @org.jetbrains.annotations.Nullable
    private static ChestReactor chestReactor(LivingEntity entity) {
        if (entity instanceof Player player && SuitAccess.drivenMech(entity) == null) {
            ChestReactor reactor = StarkPlayerData.get(player).map(StarkPlayerData::reactor).orElse(null);
            return reactor != null && reactor.installed() ? reactor : null;
        }

        return null;
    }

    public static int get(LivingEntity entity) {
        ChestReactor reactor = chestReactor(entity);
        return reactor != null ? reactor.energy() : get(SuitAccess.reactor(entity));
    }

    public static float ratio(LivingEntity entity) {
        com.starksolution.entity.MechEntity mech = SuitAccess.drivenMech(entity);
        if (mech != null && entity.level().isClientSide) {
            // Clients know how full a mech is, not what its pieces hold.
            return mech.charge();
        }

        ChestReactor reactor = chestReactor(entity);
        return reactor != null ? reactor.ratio() : ratio(SuitAccess.reactor(entity));
    }

    public static boolean powered(LivingEntity entity) {
        return chestReactor(entity) != null || !SuitAccess.reactor(entity).isEmpty();
    }

    /** Where the energy of a wearer comes from. */
    public enum Source {
        REACTOR,
        BATTERY,
        NONE
    }

    /** The reactor in the chest, or the one of the mech they drive; the battery of the suit only when there is none. */
    public static Source source(LivingEntity entity) {
        if (chestReactor(entity) != null || SuitAccess.drivenMech(entity) != null) {
            return Source.REACTOR;
        }

        return SuitCapabilities.mounted(entity).any() ? Source.BATTERY : Source.NONE;
    }

    /** How full that source is: without a chest piece the battery is the sum of the small ones in the other pieces. */
    public static float sourceRatio(LivingEntity entity) {
        SuitCapabilities caps = SuitCapabilities.mounted(entity);
        if (source(entity) != Source.BATTERY || caps.chest()) {
            return ratio(entity);
        }

        int most = caps.reserveCapacity(entity);
        return most == 0 ? 0.0F : (float)caps.energy(entity) / most;
    }

    public static boolean hasChestReactor(LivingEntity entity) {
        return chestReactor(entity) != null;
    }

    public static int extract(LivingEntity entity, int amount, boolean simulate) {
        ChestReactor reactor = chestReactor(entity);
        return reactor != null ? reactor.extract(amount, simulate) : extract(SuitAccess.reactor(entity), amount, simulate);
    }

    public static int receive(LivingEntity entity, int amount, boolean simulate) {
        ChestReactor reactor = chestReactor(entity);
        return reactor != null ? reactor.receive(amount, simulate) : receive(SuitAccess.reactor(entity), amount, simulate);
    }

    public static boolean setRatio(LivingEntity entity, float share) {
        ChestReactor reactor = chestReactor(entity);
        ItemStack battery = SuitAccess.reactor(entity);
        if (reactor != null) {
            reactor.setEnergy(Math.round(reactor.capacity() * share));
        } else if (battery.isEmpty()) {
            return false;
        } else {
            set(battery, Math.round(capacity(battery) * share));
        }

        return true;
    }

    /** Small battery inside every piece, used only while there is no chest to feed it. */
    public static int reserveCapacity() {
        return CommonConfig.PIECE_RESERVE.get();
    }

    public static int reserve(ItemStack stack) {
        if (!(stack.getItem() instanceof SuitArmorItem)) {
            return 0;
        }

        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("Reserve") ? Math.min(tag.getInt("Reserve"), reserveCapacity()) : reserveCapacity();
    }

    public static void setReserve(ItemStack stack, int value) {
        if (value >= reserveCapacity()) {
            stack.removeTagKey("Reserve");
        } else {
            stack.getOrCreateTag().putInt("Reserve", Math.max(0, value));
        }
    }

    public static int capacity(ItemStack stack) {
        if (!(stack.getItem() instanceof SuitArmorItem item)) {
            return 0;
        }

        // Mechs carry their own reactor; a suit only a battery, for standing guard and for flying home.
        int full = item.definition().stats().energyCapacity();
        return item.definition().mech() ? full : (int)Math.round(full * CommonConfig.SUIT_BATTERY_SHARE.get());
    }

    public static int get(ItemStack stack) {
        int capacity = capacity(stack);
        if (capacity == 0) {
            return 0;
        }

        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("Energy") ? Math.min(tag.getInt("Energy"), capacity) : capacity;
    }

    public static void set(ItemStack stack, int value) {
        if (stack.getItem() instanceof SuitArmorItem) {
            stack.getOrCreateTag().putInt("Energy", Math.max(0, Math.min(value, capacity(stack))));
        }
    }

    public static float ratio(ItemStack stack) {
        int capacity = capacity(stack);
        return capacity == 0 ? 0.0F : (float)get(stack) / capacity;
    }

    public static int extract(ItemStack stack, int amount, boolean simulate) {
        int stored = get(stack);
        int removed = Math.min(stored, Math.max(0, amount));
        if (!simulate && removed > 0) {
            set(stack, stored - removed);
        }

        return removed;
    }

    public static int receive(ItemStack stack, int amount, boolean simulate) {
        int stored = get(stack);
        int added = Math.min(capacity(stack) - stored, Math.max(0, amount));
        if (!simulate && added > 0) {
            set(stack, stored + added);
        }

        return added;
    }
}

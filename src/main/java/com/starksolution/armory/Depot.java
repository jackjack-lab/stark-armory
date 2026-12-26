package com.starksolution.armory;

import com.starksolution.block.entity.RepairStationBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModTags;
import com.starksolution.suit.SuitIntegrity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * The workshop behind the deposit and the orbit. A suit that ends up in the deposit needs some minutes before it can leave, more if it is
 * battered; the minerals its owner loads from the holo table mend it meanwhile, and the batteries fill up.
 */
@EventBusSubscriber(modid = "starkarmory")
public final class Depot {
    /** One whole piece of armor. An ingot is worth what it is worth in a repair station. */
    private static final double PIECE = 1000.0;
    /** Share of a piece mended every second. */
    private static final double MEND = 0.004;
    /** Share of a battery filled every second. */
    private static final double CHARGE = 1.0 / 300.0;

    private Depot() {
    }

    /** How long a suit in this state has to stay. */
    public static int stay(List<ItemStack> pieces) {
        double integrity = pieces.stream().mapToDouble(SuitIntegrity::ratio).average().orElse(1.0);
        double least = CommonConfig.DEPOSIT_MINUTES.get();
        double most = Math.max(least, CommonConfig.DEPOSIT_MINUTES_BROKEN.get());
        return (int)Math.round((least + (most - least) * (1.0 - integrity)) * 1200.0);
    }

    public static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    /** Ticks before it can leave. */
    public static int waiting(MinecraftServer server, SuitDeposit entry) {
        return (int)Math.max(0L, entry.ready() - now(server));
    }

    /** The deposit entry with this whole suit. */
    @org.jetbrains.annotations.Nullable
    public static SuitDeposit entry(MinecraftServer server, ArmoryRecord record) {
        return ArmorySavedData.get(server).depositOf(record.owner()).stream()
            .filter(entry -> record.id().equals(entry.record()) && entry.pieces().size() == SuitRack.SLOTS.length)
            .findFirst().orElse(null);
    }

    public static int waiting(MinecraftServer server, ArmoryRecord record) {
        SuitDeposit entry = record.state() == ArmoryState.DEPOSIT ? entry(server, record) : null;
        return entry == null ? 0 : waiting(server, entry);
    }

    public static String clock(int ticks) {
        int seconds = (ticks + 19) / 20;
        return String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    public static int minerals(MinecraftServer server, UUID owner) {
        return (int)Math.round(ArmorySavedData.get(server).minerals(owner));
    }

    /** What is still missing to mend everything of this owner. */
    public static int needed(MinecraftServer server, UUID owner) {
        double missing = 0.0;
        for (ItemStack stack : kept(ArmorySavedData.get(server), owner)) {
            missing += PIECE * (1.0 - SuitIntegrity.stored(stack) / (double)Math.max(1, SuitIntegrity.max(stack)));
        }

        return (int)Math.ceil(Math.max(0.0, missing - ArmorySavedData.get(server).minerals(owner)));
    }

    private static List<ItemStack> kept(ArmorySavedData data, UUID owner) {
        List<ItemStack> all = new ArrayList<>();
        data.depositOf(owner).forEach(entry -> all.addAll(entry.pieces()));
        data.owned(owner).stream().filter(record -> record.state() == ArmoryState.ORBIT).forEach(record -> all.addAll(record.kept()));
        all.removeIf(stack -> !(stack.getItem() instanceof SuitArmorItem));
        return all;
    }

    /** Takes from the bag of a player as many minerals as it takes, the poorest first. Returns how many items. */
    public static int load(ServerPlayer player) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        List<ItemStack> minerals = player.getInventory().items.stream()
            .filter(stack -> stack.is(ModTags.Items.REPAIR_MATERIALS))
            .sorted(Comparator.comparing(RepairStationBlockEntity::value))
            .toList();
        double need = needed(player.server, player.getUUID());
        int taken = 0;
        for (ItemStack stack : minerals) {
            double worth = PIECE * RepairStationBlockEntity.value(stack);
            while (need > 0.0 && !stack.isEmpty()) {
                stack.shrink(1);
                taken++;
                need -= worth;
                data.addMinerals(player.getUUID(), worth);
            }
        }

        return taken;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer().getTickCount() % 20 == 13 && ArmorySavedData.known(event.getServer()) != null) {
            tick(event.getServer());
        }
    }

    /** One second of work. */
    public static void tick(MinecraftServer server) {
        ArmorySavedData data = ArmorySavedData.get(server);
        for (SuitDeposit entry : List.copyOf(data.deposits())) {
            if (work(data, entry.owner(), entry.pieces())) {
                ArmoryRecord record = data.get(entry.record());
                if (record != null && record.state() == ArmoryState.DEPOSIT && entry.pieces().size() == SuitRack.SLOTS.length) {
                    record.takeSnapshot(entry.pieces());
                }

                data.setDirty();
            }
        }

        for (ArmoryRecord record : data.all()) {
            if (record.state() == ArmoryState.ORBIT && work(data, record.owner(), record.kept())) {
                if (record.updateEnergy(record.kept().get(SuitRack.index(EquipmentSlot.CHEST)))) {
                    data.changed(record);
                }

                data.setDirty();
            }
        }
    }

    private static boolean work(ArmorySavedData data, UUID owner, List<ItemStack> pieces) {
        boolean changed = false;
        for (ItemStack stack : pieces) {
            if (!(stack.getItem() instanceof SuitArmorItem item)) {
                continue;
            }

            if (item.getEquipmentSlot() == EquipmentSlot.CHEST && SuitEnergy.get(stack) < SuitEnergy.capacity(stack)) {
                changed |= SuitEnergy.receive(stack, Math.max(1, (int)(SuitEnergy.capacity(stack) * CHARGE)), false) > 0;
            }

            int max = SuitIntegrity.max(stack);
            int now = SuitIntegrity.stored(stack);
            if (now < max) {
                int gain = Math.min(max - now, Math.max(1, (int)Math.round(max * MEND)));
                double cost = PIECE * gain / max;
                if (data.minerals(owner) >= cost - 0.01) {
                    data.addMinerals(owner, -cost);
                    SuitIntegrity.set(stack, now + gain);
                    if (now + gain >= max) {
                        SuitIntegrity.setDamaged(stack, false);
                    }

                    changed = true;
                }
            }
        }

        return changed;
    }
}

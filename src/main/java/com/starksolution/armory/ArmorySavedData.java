package com.starksolution.armory;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtUtils;
import java.util.HashSet;
import java.util.Set;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.protocol.CoreTerminal;
import com.starksolution.registry.ModBlocks;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

public final class ArmorySavedData extends SavedData {
    private static final String NAME = "starkarmory_armory";
    private final Map<UUID, ArmoryRecord> records = new LinkedHashMap<>();
    private final Map<UUID, GlobalPos> cores = new HashMap<>();
    /** Every known case, also in chunks that are not loaded. */
    private final Map<GlobalPos, Hall> halls = new LinkedHashMap<>();
    /** Grows with every new case: the older ones come first in the names of the places. */
    private long nextHall;
    private final Map<UUID, SuitDeposit> deposit = new LinkedHashMap<>();
    /** What each owner has loaded to mend suits in the deposit and in the sky; see {@link Depot}. */
    private final Map<UUID, Double> minerals = new HashMap<>();
    /** Suits from before the reactors that already became one: a piece of theirs found later cannot make a second. */
    private final Set<UUID> nano = new HashSet<>();

    public static ArmorySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ArmorySavedData::load, ArmorySavedData::new, "starkarmory_armory");
    }

    /** Null while the server is still creating its worlds. */
    @Nullable
    public static ArmorySavedData known(MinecraftServer server) {
        return server.getLevel(Level.OVERWORLD) == null ? null : get(server);
    }

    @Nullable
    public ArmoryRecord get(@Nullable UUID id) {
        return id == null ? null : this.records.get(id);
    }

    public Collection<ArmoryRecord> all() {
        return Collections.unmodifiableCollection(this.records.values());
    }

    public List<ArmoryRecord> owned(UUID owner) {
        List<ArmoryRecord> list = new ArrayList<>();

        for (ArmoryRecord record : this.records.values()) {
            if (record.owner().equals(owner)) {
                list.add(record);
            }
        }

        return list;
    }

    public ArmoryRecord create(UUID id, UUID owner, SuitDefinition suit) {
        ArmoryRecord record = new ArmoryRecord(id, owner, suit.id());
        this.records.put(id, record);
        this.changed(record);
        return record;
    }

    public void forget(@Nullable UUID id) {
        ArmoryRecord gone = id == null ? null : this.records.remove(id);
        if (gone != null) {
            this.changed(gone);
        }
    }

    public boolean isNano(UUID id) {
        return this.nano.contains(id);
    }

    public void madeNano(UUID id) {
        if (this.nano.add(id)) {
            this.setDirty();
        }
    }

    public void linkCore(UUID owner, GlobalPos core) {
        if (!core.equals(this.cores.put(owner, core))) {
            this.setDirty();
        }
    }

    public boolean coreLinked(UUID owner, MinecraftServer server) {
        GlobalPos core = this.cores.get(owner);
        if (core == null) {
            return false;
        }

        ServerLevel level = server.getLevel(core.dimension());
        if (level != null && level.isLoaded(core.pos())) {
            boolean linked = level.getBlockState(core.pos()).is(ModBlocks.ASSISTANT_CORE.get()) && CoreTerminal.linkedCase(level, core.pos()) != null;
            if (!linked) {
                this.cores.remove(owner);
                this.setDirty();
            }

            return linked;
        } else {
            return level != null;
        }
    }

    @Nullable
    public UUID hallOwner(GlobalPos at) {
        Hall hall = this.halls.get(at);
        return hall == null ? null : hall.owner;
    }

    private Hall hall(GlobalPos at) {
        return this.halls.computeIfAbsent(at, k -> new Hall(this.nextHall++));
    }

    /**
     * @param machine the carousel it is a seat of
     * @param name the name of that carousel, or empty
     */
    public record Case(GlobalPos at, @Nullable UUID owner, @Nullable BlockPos machine, String name, long since) {
    }

    public List<Case> cases() {
        return this.halls.entrySet().stream().map(e -> new Case(e.getKey(), e.getValue().owner, e.getValue().machine, e.getValue().name, e.getValue().since)).toList();
    }

    /** Since when there is a case here; a number larger than any other if there is none. */
    public long hallSince(GlobalPos at) {
        Hall hall = this.halls.get(at);
        return hall == null ? Long.MAX_VALUE : hall.since;
    }

    /** The seats of a carousel that was changed are as old as the first ones it had. */
    public void hallSince(GlobalPos at, long since) {
        Hall hall = this.halls.get(at);
        if (hall != null && since < hall.since) {
            hall.since = since;
            this.setDirty();
        }
    }

    public void hallMachine(GlobalPos at, @Nullable BlockPos machine, String name) {
        Hall hall = this.halls.get(at);
        if (hall != null && !(java.util.Objects.equals(machine, hall.machine) && name.equals(hall.name))) {
            hall.machine = machine;
            hall.name = name;
            this.setDirty();
            if (hall.owner != null) {
                ArmorySync.markDirty(hall.owner);
            }
        }
    }

    public void hallOwner(GlobalPos at, UUID owner, boolean big) {
        Hall hall = this.hall(at);
        hall.big = big;
        if (hall.owner == null) {
            hall.owner = owner;
            this.setDirty();
        }
    }

    public void hallChanged(GlobalPos at, SuitRack rack, boolean big) {
        Hall hall = this.hall(at);
        hall.big = big;
        ArmoryRecord inside = this.inHall(at);
        hall.foreign = !rack.isEmpty() && inside == null;
        if (hall.owner == null && inside != null) {
            hall.owner = inside.owner();
        }

        this.setDirty();
    }

    public void hallGone(GlobalPos at) {
        if (this.halls.remove(at) != null) {
            this.setDirty();
        }
    }

    public List<GlobalPos> hallsOf(UUID owner, boolean big) {
        return this.halls.entrySet().stream().filter(e -> owner.equals(e.getValue().owner) && e.getValue().big == big).map(Map.Entry::getKey).toList();
    }

    public List<GlobalPos> hallsIn(ResourceKey<Level> dimension, ChunkPos chunk) {
        return this.halls.keySet().stream().filter(at -> at.dimension().equals(dimension) && new ChunkPos(at.pos()).equals(chunk)).toList();
    }

    public boolean hallFree(GlobalPos at) {
        Hall hall = this.halls.get(at);
        return hall != null && !hall.foreign && this.inHall(at) == null;
    }

    @Nullable
    private ArmoryRecord inHall(GlobalPos at) {
        for (ArmoryRecord record : this.records.values()) {
            if (record.state() == ArmoryState.HALL && record.at(at.dimension(), at.pos())) {
                return record;
            }
        }

        return null;
    }

    public void deposit(UUID owner, @Nullable UUID record, List<ItemStack> pieces) {
        UUID id = UUID.randomUUID();
        boolean whole = record != null && pieces.stream().filter(stack -> !stack.isEmpty()).count() == SuitRack.SLOTS.length;
        if (whole) {
            // A suit is in one place only: an older copy of it in here is gone.
            this.withdrawSuit(record);
        }

        long ready = whole ? Depot.now(net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer()) + Depot.stay(pieces) : 0L;
        this.deposit.put(id, new SuitDeposit(id, owner, record, pieces.stream().map(ItemStack::copy).toList(), ready));
        this.setDirty();
    }

    @Nullable
    public SuitDeposit deposited(UUID id) {
        return this.deposit.get(id);
    }

    public List<SuitDeposit> depositOf(UUID owner) {
        return this.deposit.values().stream().filter(entry -> entry.owner().equals(owner)).toList();
    }

    /** From when on a suit may leave the deposit. */
    public void depositReady(UUID id, long at) {
        this.deposit.computeIfPresent(id, (key, entry) -> new SuitDeposit(id, entry.owner(), entry.record(), entry.pieces(), at));
        this.setDirty();
    }

    public Collection<SuitDeposit> deposits() {
        return this.deposit.values();
    }

    public double minerals(UUID owner) {
        return this.minerals.getOrDefault(owner, 0.0);
    }

    public void addMinerals(UUID owner, double worth) {
        this.minerals.put(owner, Math.max(0.0, this.minerals(owner) + worth));
        this.setDirty();
    }

    public void withdraw(UUID id) {
        if (this.deposit.remove(id) != null) {
            this.setDirty();
        }
    }

    /** Before 3.8 a suit could end up twice in here: of each, the least worn copy stays. */
    private void forgetTwins() {
        Map<UUID, SuitDeposit> best = new HashMap<>();
        for (SuitDeposit entry : List.copyOf(this.deposit.values())) {
            if (entry.record() == null || entry.pieces().stream().filter(stack -> !stack.isEmpty()).count() != SuitRack.SLOTS.length) {
                continue;
            }

            SuitDeposit other = best.get(entry.record());
            if (other == null) {
                best.put(entry.record(), entry);
                continue;
            }

            SuitDeposit worse = plating(entry) > plating(other) ? other : entry;
            this.deposit.remove(worse.id());
            best.put(entry.record(), worse == entry ? other : entry);
            this.setDirty();
        }
    }

    private static int plating(SuitDeposit entry) {
        return entry.pieces().stream().mapToInt(com.starksolution.suit.SuitIntegrity::stored).sum();
    }

    /** Every whole copy of this suit in the deposit. */
    public void withdrawSuit(UUID record) {
        if (this.deposit.values().removeIf(entry -> record.equals(entry.record()) && entry.pieces().stream().filter(stack -> !stack.isEmpty()).count() == SuitRack.SLOTS.length)) {
            this.setDirty();
        }
    }

    private static final class Hall {
        @Nullable
        UUID owner;
        /** Holds something that is no registered suit. */
        boolean foreign;
        boolean big;
        /** First block of the carousel it is a seat of. */
        @Nullable
        BlockPos machine;
        String name = "";
        long since;

        Hall(long since) {
            this.since = since;
        }
    }

    public void changed(ArmoryRecord record) {
        this.setDirty();
        ArmorySync.markDirty(record.owner());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();

        for (ArmoryRecord record : this.records.values()) {
            list.add(record.save());
        }

        tag.put("Suits", list);
        ListTag cores = new ListTag();
        this.cores.forEach((owner, core) -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, core).result().ifPresent(pos -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Owner", owner);
            entry.put("Core", pos);
            cores.add(entry);
        }));
        tag.put("Jarvis", cores);
        ListTag cases = new ListTag();
        this.halls.forEach((at, hall) -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, at).result().ifPresent(pos -> {
            CompoundTag entry = new CompoundTag();
            entry.put("At", pos);
            entry.putBoolean("Foreign", hall.foreign);
            entry.putBoolean("Big", hall.big);
            entry.putLong("Since", hall.since);
            if (hall.machine != null) {
                entry.putLong("Machine", hall.machine.asLong());
                entry.putString("Name", hall.name);
            }

            if (hall.owner != null) {
                entry.putUUID("Owner", hall.owner);
            }

            cases.add(entry);
        }));
        tag.put("Halls", cases);
        ListTag kept = new ListTag();
        this.deposit.values().forEach(entry -> kept.add(entry.save()));
        tag.put("Deposit", kept);
        CompoundTag minerals = new CompoundTag();
        this.minerals.forEach((owner, worth) -> minerals.putDouble(owner.toString(), worth));
        tag.put("Minerals", minerals);
        ListTag nano = new ListTag();
        this.nano.forEach(id -> nano.add(NbtUtils.createUUID(id)));
        tag.put("NanoReactors", nano);
        return tag;
    }

    public static ArmorySavedData load(CompoundTag tag) {
        ArmorySavedData data = new ArmorySavedData();
        ListTag list = tag.getList("Suits", 10);

        for (int i = 0; i < list.size(); i++) {
            ArmoryRecord record = ArmoryRecord.load(list.getCompound(i));
            if (record != null) {
                data.records.put(record.id(), record);
            }
        }

        ListTag cores = tag.getList("Jarvis", 10);

        for (int i = 0; i < cores.size(); i++) {
            CompoundTag entry = cores.getCompound(i);
            if (entry.hasUUID("Owner")) {
                GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry.get("Core")).result().ifPresent(core -> data.cores.put(entry.getUUID("Owner"), core));
            }
        }

        if (tag.contains("Halls")) {
            for (Tag each : tag.getList("Halls", 10)) {
                CompoundTag entry = (CompoundTag)each;
                GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry.get("At")).result().ifPresent(at -> {
                    Hall hall = new Hall(entry.contains("Since") ? entry.getLong("Since") : data.nextHall);
                    hall.machine = entry.contains("Machine") ? BlockPos.of(entry.getLong("Machine")) : null;
                    hall.name = entry.getString("Name");
                    data.nextHall = Math.max(data.nextHall, hall.since + 1);
                    hall.foreign = entry.getBoolean("Foreign");
                    hall.big = entry.getBoolean("Big");
                    hall.owner = entry.hasUUID("Owner") ? entry.getUUID("Owner") : null;
                    data.halls.put(at, hall);
                });
            }
        } else {
            // A world from before the list existed: the homes of the suits are the cases known for sure.
            for (ArmoryRecord record : data.records.values()) {
                if (record.home() != null) {
                    data.hallOwner(record.home(), record.owner(), false);
                }
            }
        }

        for (Tag each : tag.getList("NanoReactors", 11)) {
            data.nano.add(NbtUtils.loadUUID(each));
        }
        CompoundTag minerals = tag.getCompound("Minerals");
        minerals.getAllKeys().forEach(owner -> data.minerals.put(UUID.fromString(owner), minerals.getDouble(owner)));
        for (Tag each : tag.getList("Deposit", 10)) {
            SuitDeposit entry = SuitDeposit.load((CompoundTag)each);
            if (entry != null) {
                data.deposit.put(entry.id(), entry);
            }
        }

        data.forgetTwins();
        return data;
    }
}

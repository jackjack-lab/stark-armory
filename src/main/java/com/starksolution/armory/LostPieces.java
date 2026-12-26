package com.starksolution.armory;

import com.starksolution.armory.PieceBook.Piece;
import com.starksolution.armory.PieceBook.Where;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.item.NanoReactorItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.GatherDelivery;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitIntegrity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.items.IItemHandler;

/**
 * Pieces left on the ground find each other and go home by themselves. A piece out of reach (chunk not loaded, other
 * dimension, gone for good) comes back from its copy in the {@link PieceBook} with a higher version: whatever turns up
 * later with the old one is deleted. Nanotech suits have their own rules, see {@link NanoReactors}.
 */
@EventBusSubscriber(modid = "starkarmory")
public final class LostPieces {
    private static final String ID = "PieceId";
    private static final String VERSION = "PieceVersion";
    private static final double SHOW_RANGE = 96.0;
    private static final Map<UUID, Integer> ORPHANS = new HashMap<>();
    /** Suits somebody has thrown away in the creative inventory: by whom, and when. */
    private static final Map<UUID, Deleted> DELETED = new HashMap<>();
    private static final int DELETED_TICKS = 100;

    private LostPieces() {
    }

    public static boolean follows(ItemStack stack) {
        return stack.getItem() instanceof SuitArmorItem item && !NanoReactors.applies(item.definition());
    }

    @Nullable
    public static UUID id(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(ID) ? tag.getUUID(ID) : null;
    }

    private static int version(ItemStack stack) {
        return stack.getTag() == null ? 0 : stack.getTag().getInt(VERSION);
    }

    /** A copy of a piece that has already gone home by another way. */
    public static boolean stale(MinecraftServer server, ItemStack stack) {
        if (!follows(stack)) {
            return false;
        }

        Piece piece = PieceBook.get(server).get(id(stack));
        return piece != null && version(stack) < piece.version;
    }

    @Nullable
    private static UUID owner(MinecraftServer server, Piece piece) {
        ArmoryRecord record = ArmorySavedData.get(server).get(SuitIds.get(piece.copy));
        return record != null ? record.owner() : piece.owner;
    }

    private static SuitDefinition suit(ItemStack stack) {
        return ((SuitArmorItem)stack.getItem()).definition();
    }

    private static int index(ItemStack stack) {
        return SuitRack.index(((SuitArmorItem)stack.getItem()).getEquipmentSlot());
    }

    /** Pieces that belong together: of one registered suit, or of the same model and owner. */
    private static Object group(MinecraftServer server, Piece piece) {
        UUID suit = SuitIds.get(piece.copy);
        return ArmorySavedData.get(server).get(suit) != null ? suit : List.of(suit(piece.copy).id(), String.valueOf(piece.owner));
    }

    /** Writes down where a piece is now, giving it an identity the first time. */
    private static Piece note(ServerLevel level, ItemStack stack, Where where, BlockPos pos, @Nullable UUID holder) {
        PieceBook book = PieceBook.get(level.getServer());
        UUID id = id(stack);
        if (id == null) {
            id = UUID.randomUUID();
            stack.getOrCreateTag().putUUID(ID, id);
        }

        Piece piece = book.get(id);
        if (piece == null) {
            piece = book.add(id, version(stack));
        }

        piece.version = Math.max(piece.version, version(stack));
        if (piece.owner == null) {
            piece.owner = holder;
        }

        piece.where = where;
        piece.holder = where == Where.HELD ? holder : null;
        piece.dimension = level.dimension();
        piece.pos = pos.immutable();
        piece.entity = null;
        if (!ItemStack.matches(piece.copy, stack)) {
            piece.copy = stack.copy();
        }

        book.setDirty();
        return piece;
    }

    /** In the hands of somebody, who becomes the owner if it had none. */
    public static void held(ServerPlayer player, ItemStack stack) {
        if (follows(stack)) {
            note(player.serverLevel(), stack, Where.HELD, player.blockPosition(), player.getUUID());
        }
    }

    /** Called for every change in a case. */
    public static void inCase(ServerLevel level, BlockPos pos, SuitRack rack) {
        UUID host = ArmorySavedData.get(level.getServer()).hallOwner(GlobalPos.of(level.dimension(), pos.immutable()));
        for (ItemStack stack : rack.stacks()) {
            if (follows(stack)) {
                Piece piece = note(level, stack, Where.SAFE, pos, null);
                UUID owner = owner(level.getServer(), piece);
                if (host != null && owner != null && !host.equals(owner)) {
                    piece.where = Where.CHEST;
                }
            }
        }
    }

    public static void removeStale(ServerLevel level, SuitRack rack) {
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            if (stale(level.getServer(), rack.get(slot))) {
                rack.set(slot, ItemStack.EMPTY);
            }
        }
    }

    /** The creative inventory has just written over this stack: it may be on the cursor, or gone for good. */
    public static void deleted(ServerPlayer player, ItemStack stack) {
        ArmoryRecord record = ArmorySavedData.get(player.server).get(SuitIds.get(stack));
        if (record != null) {
            DELETED.put(record.id(), new Deleted(player.getUUID(), now(player.server)));
        }
    }

    /** After a while on nobody's cursor a deleted suit is written off. */
    private static void writeOff(ServerPlayer player) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        for (Map.Entry<UUID, Deleted> entry : List.copyOf(DELETED.entrySet())) {
            if (!entry.getValue().by.equals(player.getUUID()) || now(player.server) - entry.getValue().since < DELETED_TICKS) {
                continue;
            }

            DELETED.remove(entry.getKey());
            ArmoryRecord record = data.get(entry.getKey());
            boolean loose = record != null && (record.state() == ArmoryState.LOOSE || record.state() == ArmoryState.WORN);
            if (loose && !DeliveryManager.isBusy(record.id()) && !anywhere(player, record.id())) {
                record.setDestroyed(player.level().dimension(), player.blockPosition(), List.of());
                data.changed(record);
            }
        }
    }

    private static boolean anywhere(ServerPlayer player, UUID suit) {
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (carries(other, suit)) {
                return true;
            }
        }

        // What a player is said to hold, and does not, is what was deleted.
        return carries(player, suit)
            || PieceBook.get(player.server).all().stream().anyMatch(
                piece -> suit.equals(SuitIds.get(piece.copy)) && (piece.where != Where.HELD || !player.getUUID().equals(piece.holder))
            );
    }

    private static boolean carries(ServerPlayer player, UUID suit) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (suit.equals(SuitIds.get(inventory.getItem(i)))) {
                return true;
            }
        }

        return suit.equals(SuitIds.get(player.containerMenu.getCarried()))
            || player.containerMenu.slots.stream().anyMatch(slot -> suit.equals(SuitIds.get(slot.getItem())));
    }

    /** A piece of a suit that had been written off has turned up. */
    private static void revive(ServerLevel level, ItemStack stack, BlockPos pos) {
        ArmorySavedData data = ArmorySavedData.get(level.getServer());
        ArmoryRecord record = data.get(SuitIds.get(stack));
        if (record != null && record.state() == ArmoryState.DESTROYED) {
            record.setLoose(level.dimension(), pos);
            data.changed(record);
        }
    }

    private record Deleted(UUID by, long since) {
    }

    /** Everything a player carries: old copies vanish, the rest is written down. */
    public static void scan(ServerPlayer player) {
        Set<UUID> seen = new HashSet<>();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof NanoReactorItem) {
                revive(player.serverLevel(), stack, player.blockPosition());
            }

            if (!follows(stack)) {
                continue;
            }

            if (stale(player.server, stack)) {
                inventory.setItem(i, ItemStack.EMPTY);
                player.displayClientMessage(Component.translatable("message.starkarmory.piece_old_copy", stack.getHoverName()), true);
                continue;
            }

            UUID id = id(stack);
            if (id != null && !seen.add(id)) {
                // Cloned in creative: a piece of its own, of no registered suit.
                stack.removeTagKey(ID);
                stack.removeTagKey(VERSION);
                stack.removeTagKey(SuitIds.TAG_ID);
            }

            held(player, stack);
            revive(player.serverLevel(), stack, player.blockPosition());
        }

        writeOff(player);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 7) {
            scan(player);
        }
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            for (Slot slot : event.getContainer().slots) {
                if (slot.container != player.getInventory() && stale(player.server, slot.getItem())) {
                    slot.set(ItemStack.EMPTY);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getContainer() != player.inventoryMenu) {
            for (Slot slot : event.getContainer().slots) {
                ItemStack stack = slot.getItem();
                if (slot.container != player.getInventory() && follows(stack)) {
                    note(player.serverLevel(), stack, Where.CHEST, container(player, stack), null);
                }
            }
        }
    }

    /** The block near the player that has this very stack inside: also right for the two halves of a large chest. */
    private static BlockPos container(ServerPlayer player, ItemStack stack) {
        ChunkPos center = player.chunkPosition();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (player.level().hasChunk(center.x + x, center.z + z)) {
                    for (BlockEntity block : player.level().getChunk(center.x + x, center.z + z).getBlockEntities().values()) {
                        if (block instanceof Container container && block.getBlockPos().closerThan(player.blockPosition(), 10.0)) {
                            for (int i = 0; i < container.getContainerSize(); i++) {
                                if (container.getItem(i) == stack) {
                                    return block.getBlockPos();
                                }
                            }
                        }
                    }
                }
            }
        }

        return player.blockPosition();
    }

    /** On the ground, thrown now or saved there long ago. It no longer expires, burns or breaks. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel thrown && event.getEntity() instanceof ItemEntity item) {
            // Thrown on the ground, not away.
            DELETED.remove(SuitIds.get(item.getItem()));
        }

        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ItemEntity item && follows(item.getItem())) {
            if (ArmorySavedData.known(level.getServer()) == null) {
                return;
            }

            ItemStack stack = item.getItem();
            if (stale(level.getServer(), stack)) {
                event.setCanceled(true);
                return;
            }

            Piece before = PieceBook.get(level.getServer()).get(id(stack));
            boolean waiting = before != null && before.where == Where.GROUND;
            long since = waiting ? before.since : now(level.getServer());
            Piece piece = note(level, stack, Where.GROUND, item.blockPosition(), null);
            if (piece.owner == null && item.getOwner() instanceof ServerPlayer thrower) {
                piece.owner = thrower.getUUID();
            }

            piece.since = since;
            piece.entity = item.getUUID();
            item.setUnlimitedLifetime();
            item.setInvulnerable(true);
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ItemEntity item && item.isInvulnerable()) {
            // By entity: a stack that was just picked up is already empty and says nothing.
            Piece piece = PieceBook.get(level.getServer()).all().stream().filter(p -> item.getUUID().equals(p.entity)).findFirst().orElse(null);
            if (piece != null && piece.where == Where.GROUND) {
                piece.entity = null;
                piece.pos = item.blockPosition();
                if (item.getItem().isEmpty()) {
                    piece.where = Where.HELD;
                } else if (item.getRemovalReason() == Entity.RemovalReason.KILLED) {
                    SuitIntegrity.setDamaged(piece.copy, true);
                }

                PieceBook.get(level.getServer()).setDirty();
            }
        }
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer().getTickCount() % 10 == 0 && CommonConfig.PIECES_RETURN.get()) {
            gather(event.getServer());
            orphans(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        ORPHANS.clear();
        DELETED.clear();
    }

    /** Suits whose flight was cut short by a crash: nobody carries them any more, only the record has them. */
    private static void orphans(MinecraftServer server) {
        ArmorySavedData data = ArmorySavedData.get(server);
        Set<UUID> now = new HashSet<>();
        for (ArmoryRecord record : List.copyOf(data.all())) {
            SuitDefinition suit = record.suit();
            if (record.state() == ArmoryState.IN_FLIGHT && suit != null && !NanoReactors.applies(suit) && record.hasSnapshot() && !DeliveryManager.isBusy(record.id())) {
                now.add(record.id());
                if (ORPHANS.merge(record.id(), 10, Integer::sum) > CommonConfig.PIECES_RETURN_SECONDS.get() * 20) {
                    now.remove(record.id());
                    NonNullList<ItemStack> items = record.copySnapshot();
                    items.replaceAll(stack -> renewed(server, stack));
                    home(server, record.owner(), record.id(), items);
                }
            }
        }

        ORPHANS.keySet().retainAll(now);
    }

    /** The same piece with a new version, so that every other copy is an old one. */
    private static ItemStack renewed(MinecraftServer server, ItemStack stack) {
        ItemStack fresh = stack.copy();
        Piece piece = PieceBook.get(server).get(id(stack));
        if (piece != null) {
            piece.version++;
            fresh.getOrCreateTag().putInt(VERSION, piece.version);
            piece.copy = fresh.copy();
        }

        return fresh;
    }

    private static void gather(MinecraftServer server) {
        long due = now(server) - CommonConfig.PIECES_RETURN_SECONDS.get() * 20L;
        Map<Object, List<Piece>> groups = new LinkedHashMap<>();
        Set<Object> ready = new HashSet<>();
        for (Piece piece : PieceBook.get(server).all()) {
            boolean cut = piece.where == Where.FLYING && DeliveryManager.find(d -> d instanceof GatherDelivery gather && gather.carries(piece.id)) == null;
            if ((piece.where == Where.GROUND || cut) && follows(piece.copy) && owner(server, piece) != null) {
                Object group = group(server, piece);
                groups.computeIfAbsent(group, k -> new ArrayList<>()).add(piece);
                if (cut || piece.since <= due) {
                    ready.add(group);
                }
            }
        }

        for (Object group : ready) {
            fetch(server, groups.get(group));
        }
    }

    /** Takes one piece per slot, from the world where it can be seen and from the book where it cannot, and sends them off together. */
    private static void fetch(MinecraftServer server, List<Piece> pieces) {
        NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
        Map<EquipmentSlot, Vec3> starts = new EnumMap<>(EquipmentSlot.class);
        ServerLevel scene = null;
        Piece first = pieces.get(0);
        for (Piece piece : pieces) {
            int index = index(piece.copy);
            if (!items.get(index).isEmpty()) {
                continue;
            }

            ServerLevel level = server.getLevel(piece.dimension);
            Vec3 at = null;
            ItemStack real = null;
            if (level != null) {
                if (piece.where == Where.GROUND) {
                    if (piece.entity != null && level.getEntity(piece.entity) instanceof ItemEntity item && item.isAlive()) {
                        real = item.getItem().copy();
                        at = item.position().add(0.0, 0.25, 0.0);
                        piece.where = Where.FLYING;
                        item.discard();
                    }
                } else if (piece.where == Where.CHEST && level.isLoaded(piece.pos)) {
                    real = fromBlock(level, piece);
                    at = Vec3.atCenterOf(piece.pos).add(0.0, 0.9, 0.0);
                } else if (piece.where == Where.HELD && piece.holder != null && NanoReactors.online(server, piece.holder) != null) {
                    ServerPlayer holder = NanoReactors.online(server, piece.holder);
                    real = fromPlayer(holder, piece);
                    at = holder.getEyePosition();
                    level = holder.serverLevel();
                }
            }

            items.set(index, real != null ? real : renewed(server, piece.copy));
            piece.copy = items.get(index).copy();
            piece.where = Where.FLYING;
            piece.holder = null;
            piece.entity = null;
            if (real != null && (scene == null || scene == level)) {
                scene = level;
                starts.put(SuitRack.SLOTS[index], at);
            }
        }

        PieceBook.get(server).setDirty();
        UUID owner = owner(server, first);
        ArmoryRecord record = ArmorySavedData.get(server).get(SuitIds.get(first.copy));
        SuitDefinition suit = suit(first.copy);
        UUID id = record == null ? null : record.id();
        if (scene == null || !suit.stats().canFly() || !seen(scene, starts)) {
            home(server, owner, id, items);
            return;
        }

        ServerPlayer wearer = NanoReactors.online(server, owner);
        if (wearer != null && !(wearer.level() == scene && wearer.isAlive() && wearer.position().closerThan(starts.values().iterator().next(), 128.0) && lacks(wearer, id, suit, items))) {
            wearer = null;
        }

        // A whole suit goes wherever there is room, single pieces to the rest of theirs.
        boolean whole = items.stream().noneMatch(ItemStack::isEmpty);
        GlobalPos free = record == null || !whole ? null : Homecoming.where(server, record);
        GlobalPos home = free != null || record == null ? free : record.home();
        DeliveryManager.start(new GatherDelivery(scene, id, owner, suit, items, starts, wearer, home));
    }

    /** Wears a part of that suit and nothing where these pieces go. */
    private static boolean lacks(ServerPlayer player, @Nullable UUID id, SuitDefinition suit, List<ItemStack> items) {
        boolean wears = false;
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack worn = player.getItemBySlot(slot);
            if (!items.get(SuitRack.index(slot)).isEmpty() && !worn.isEmpty()) {
                return false;
            }

            wears |= worn.getItem() instanceof SuitArmorItem item && (id != null ? id.equals(SuitIds.get(worn)) : item.definition() == suit);
        }

        return wears;
    }

    /** Without anybody around there is nothing to show, and nothing moves there either. */
    private static boolean seen(ServerLevel level, Map<EquipmentSlot, Vec3> starts) {
        Vec3 at = starts.values().iterator().next();
        return level.players().stream().anyMatch(player -> player.position().closerThan(at, SHOW_RANGE));
    }

    @Nullable
    private static ItemStack fromBlock(ServerLevel level, Piece piece) {
        BlockEntity block = level.getBlockEntity(piece.pos);
        if (block instanceof com.starksolution.block.entity.HallOfArmorBlockEntity hall) {
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                if (piece.id.equals(id(hall.rack().get(slot)))) {
                    ItemStack stack = hall.rack().get(slot).copy();
                    hall.rack().set(slot, ItemStack.EMPTY);
                    return stack;
                }
            }

            return null;
        }

        IItemHandler items = block == null ? null : block.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
        for (int i = 0; items != null && i < items.getSlots(); i++) {
            if (piece.id.equals(id(items.getStackInSlot(i)))) {
                ItemStack stack = items.extractItem(i, 1, false);
                return stack.isEmpty() ? null : stack;
            }
        }

        return null;
    }

    @Nullable
    private static ItemStack fromPlayer(ServerPlayer player, Piece piece) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (piece.id.equals(id(stack))) {
                inventory.setItem(i, ItemStack.EMPTY);
                return stack.copy();
            }
        }

        return null;
    }

    /**
     * Into the case, together with what already waits in the deposit; into the deposit if there is no case, or if the suit
     * cannot fly to it.
     */
    public static void home(MinecraftServer server, UUID owner, @Nullable UUID recordId, List<ItemStack> items) {
        ArmorySavedData data = ArmorySavedData.get(server);
        ArmoryRecord record = data.get(recordId);
        NonNullList<ItemStack> set = NonNullList.withSize(4, ItemStack.EMPTY);
        SuitDefinition suit = null;
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                SuitAssembly.markComplete(stack);
                set.set(index(stack), stack);
                suit = suit(stack);
            }
        }

        if (suit == null) {
            return;
        }

        for (SuitDeposit entry : data.depositOf(owner)) {
            boolean same = record != null ? record.id().equals(entry.record()) : entry.record() == null && suit.id().equals(entry.suitId());
            if (same && entry.pieces().stream().allMatch(stack -> follows(stack) && set.get(index(stack)).isEmpty())) {
                entry.pieces().forEach(stack -> set.set(index(stack), stack.copy()));
                data.withdraw(entry.id());
            }
        }

        boolean whole = set.stream().noneMatch(ItemStack::isEmpty);
        List<ItemStack> list = set.stream().filter(stack -> !stack.isEmpty()).toList();
        PieceBook book = PieceBook.get(server);
        for (ItemStack stack : list) {
            Piece piece = book.get(id(stack));
            if (piece != null) {
                piece.where = Where.SAFE;
                piece.holder = null;
                piece.copy = stack.copy();
                book.setDirty();
            }
        }

        int waiting = data.depositOf(owner).size();
        if (record != null && suit.stats().canFly()) {
            if (whole) {
                Homecoming.suit(server, record, set);
            } else {
                Homecoming.pieces(server, owner, record, list);
            }
        } else {
            data.deposit(owner, recordId, list);
            if (record != null && whole) {
                record.setDeposit(set);
                data.changed(record);
            }
        }

        ServerPlayer player = NanoReactors.online(server, owner);
        if (player != null) {
            String key = data.depositOf(owner).size() > waiting ? "message.starkarmory.pieces_deposit" : "message.starkarmory.pieces_home";
            player.sendSystemMessage(Component.translatable(key, Component.translatable(suit.translationKey()), list.size()));
        }
    }

    /** What the owner's tablet lists: pieces put away somewhere or carried by somebody else, together when they are in one place. */
    private static Map<List<Object>, List<Piece>> elsewhere(ServerPlayer player) {
        Map<List<Object>, List<Piece>> places = new LinkedHashMap<>();
        for (Piece piece : PieceBook.get(player.server).all()) {
            boolean away = piece.where == Where.CHEST || piece.where == Where.HELD && piece.holder != null && !piece.holder.equals(player.getUUID());
            if (away && follows(piece.copy) && player.getUUID().equals(owner(player.server, piece))) {
                ArmoryRecord record = ArmorySavedData.get(player.server).get(SuitIds.get(piece.copy));
                if (record == null || record.lentTo() == null) {
                    Object place = piece.where == Where.CHEST ? GlobalPos.of(piece.dimension, piece.pos) : piece.holder;
                    places.computeIfAbsent(List.of(group(player.server, piece), place), k -> new ArrayList<>()).add(piece);
                }
            }
        }

        return places;
    }

    public static List<SuitDeposit.Line> lines(ServerPlayer player) {
        List<SuitDeposit.Line> lines = new ArrayList<>();
        for (List<Piece> pieces : elsewhere(player).values()) {
            Piece first = pieces.get(0);
            Component where = first.where == Where.CHEST
                ? Component.translatable(
                    first.dimension == player.level().dimension() ? "screen.starkarmory.deposit.at" : "screen.starkarmory.deposit.at_far",
                    first.pos.getX(), first.pos.getY(), first.pos.getZ(), first.dimension.location().getPath()
                )
                : Component.translatable("screen.starkarmory.deposit.held", ArmoryEntry.nameOf(player.server, first.holder));
            lines.add(new SuitDeposit.Line(first.id, suit(first.copy).id(), pieces.size(), 0, 0, false, where));
        }

        return lines;
    }

    /** From the tablet: brings back the pieces of one line. */
    public static boolean recall(ServerPlayer player, UUID id) {
        for (List<Piece> pieces : elsewhere(player).values()) {
            if (pieces.get(0).id.equals(id)) {
                ArmoryRecord record = ArmorySavedData.get(player.server).get(SuitIds.get(pieces.get(0).copy));
                if (record != null && DeliveryManager.isBusy(record.id())) {
                    return false;
                }

                if (record != null && record.state() == ArmoryState.WORN) {
                    record.setLoose(pieces.get(0).dimension, pieces.get(0).pos);
                    ArmorySavedData.get(player.server).changed(record);
                }

                fetch(player.server, pieces);
                return true;
            }
        }

        return false;
    }
}

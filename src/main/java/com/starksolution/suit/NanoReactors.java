package com.starksolution.suit;

import com.starksolution.ability.AbilityTuning;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.energy.PalladiumHandler;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.item.ChestReactorItem;
import com.starksolution.item.NanoReactorItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.registry.ModItems;
import com.starksolution.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Nanotech suits exist only as the reactor they come out of. Their four pieces are always in one place: inside the reactor (item or
 * chest), on a body, or in something that shows the suit formed (a case, a sentry). While the reactor is in no chest its own data
 * travel on the chest piece, so whoever moves the four pieces around moves the reactor with them.
 */
public final class NanoReactors {
    /** On every piece that came out of a reactor. One without it is from before the reactors. */
    private static final String MADE = "NanoMade";
    /** On a piece that was missing when an old set became a reactor. */
    private static final String MISSING = "NanoMissing";
    /** On the chest piece: energy and upgrades of the reactor, while it is in nobody's chest. */
    private static final String CARRIED = "NanoReactor";
    private static final int CHEST = SuitRack.index(EquipmentSlot.CHEST);
    private static final int INTERVAL = 10;

    private NanoReactors() {
    }

    public static boolean applies(@Nullable SuitDefinition suit) {
        return suit != null && suit.deployType() == DeployType.NANO;
    }

    public static boolean isPiece(ItemStack stack) {
        return stack.getItem() instanceof SuitArmorItem item && applies(item.definition());
    }

    public static boolean isMade(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(MADE);
    }

    /** Whether a formed suit, or part of one, is on the body: its slots are locked. */
    public static boolean worn(LivingEntity entity) {
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            if (isPiece(entity.getItemBySlot(slot))) {
                return true;
            }
        }
        return false;
    }

    /** A better reactor goes into the nanotech one. False, with a message, if it cannot be done now. */
    public static boolean upgrade(ServerPlayer player, ItemStack better) {
        ChestReactor reactor = reactor(player);
        if (reactor == null || reactor.nano() == null || !(better.getItem() instanceof ChestReactorItem item)) {
            say(player, "no_nano_reactor");
            return false;
        }
        if (item.level() <= reactor.level()) {
            say(player, "nano_reactor_best", reactor.level());
            return false;
        }
        int energy = ChestReactorItem.energy(better);
        reactor.raise(item.level());
        reactor.receive(energy, false);
        if (!player.getAbilities().instabuild) {
            better.shrink(1);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SUIT_POWER_UP.get(), SoundSource.PLAYERS, 0.8F, 1.3F);
        say(player, "nano_reactor_upgraded", reactor.level());
        return true;
    }

    /** Level of a reactor that is in nobody's chest. */
    public static int level(ItemStack chest, SuitDefinition suit) {
        CompoundTag tag = chest.getTagElement(CARRIED);
        return Mth.clamp(Math.max(level(suit), tag == null ? 0 : tag.getInt("Level")), 1, ChestReactor.LEVELS);
    }

    /** Level of a new one. */
    public static int level(SuitDefinition suit) {
        return Mth.clamp(Math.round(AbilityTuning.passive(suit, "reactor_level", ChestReactor.CLEAN_LEVEL)), ChestReactor.CLEAN_LEVEL, ChestReactor.LEVELS);
    }

    public static void say(Player player, String key, Object... args) {
        if (player instanceof ServerPlayer asked && com.starksolution.assistant.AssistantChat.speaking(asked)) {
            com.starksolution.assistant.AssistantChat.reply(asked, Component.translatable("message.starkarmory." + key, args));
        } else {
            player.displayClientMessage(Component.translatable("message.starkarmory." + key, args), true);
        }
    }

    @Nullable
    public static ChestReactor reactor(@Nullable Player player) {
        return player == null ? null : StarkPlayerData.get(player).map(StarkPlayerData::reactor).orElse(null);
    }

    // The four pieces and the item

    /** Brings any set, old or incomplete, to what is inside a reactor. A piece that is not there has to be repaired from nothing. */
    private static NonNullList<ItemStack> complete(SuitDefinition suit, List<ItemStack> some) {
        NonNullList<ItemStack> pieces = NonNullList.withSize(4, ItemStack.EMPTY);
        for (ItemStack stack : some) {
            if (stack.getItem() instanceof SuitArmorItem item && item.definition() == suit) {
                pieces.set(SuitRack.index(item.getEquipmentSlot()), stack);
            }
        }
        boolean any = pieces.stream().anyMatch(stack -> !stack.isEmpty());
        UUID id = SuitIds.any(pieces);
        for (Type type : Type.values()) {
            int index = SuitRack.index(type.getSlot());
            ItemStack stack = pieces.get(index);
            if (stack.isEmpty()) {
                stack = new ItemStack(ModItems.piece(suit, type));
                if (any) {
                    SuitIntegrity.setDamaged(stack, true);
                    stack.getOrCreateTag().putBoolean(MISSING, true);
                    if (type == Type.CHESTPLATE) {
                        SuitEnergy.set(stack, 0);
                    }
                }
                pieces.set(index, stack);
            }
            SuitAssembly.markComplete(stack);
            SuitArmorItem.setFaceplateOpen(stack, false);
            stack.getOrCreateTag().putBoolean(MADE, true);
            if (id != null) {
                SuitIds.stamp(stack, id);
            }
        }
        return pieces;
    }

    private static boolean carries(List<ItemStack> pieces) {
        return pieces.stream().anyMatch(stack -> stack.getTag() != null && stack.getTag().contains(CARRIED));
    }

    private static void carry(NonNullList<ItemStack> pieces, int level, int energy, int[] upgrades) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Level", level);
        tag.putInt("Energy", energy);
        tag.putIntArray("Upgrades", upgrades);
        pieces.get(CHEST).getOrCreateTag().put(CARRIED, tag);
    }

    /** The whole suit as it stands in a case, reactor included. */
    public static NonNullList<ItemStack> assembled(SuitDefinition suit, List<ItemStack> some) {
        NonNullList<ItemStack> pieces = complete(suit, some);
        if (!carries(pieces)) {
            carry(pieces, level(suit), Math.round(SuitEnergy.ratio(pieces.get(CHEST)) * ChestReactor.capacity(level(suit), 0)), new int[ChestReactor.Upgrade.values().length]);
        }
        return pieces;
    }

    public static ItemStack pack(SuitDefinition suit, List<ItemStack> some) {
        ItemStack stack = new ItemStack(ModItems.nanoReactor(suit));
        NanoReactorItem.write(stack, assembled(suit, some));
        return stack;
    }

    /** What to hand out for these pieces: one reactor if they are nanotech, else just them. */
    public static List<ItemStack> asItems(List<ItemStack> pieces) {
        List<ItemStack> items = new ArrayList<>(pieces.stream().filter(stack -> !stack.isEmpty()).toList());
        for (ItemStack stack : items) {
            if (isPiece(stack)) {
                return List.of(pack(((SuitArmorItem)stack.getItem()).definition(), items));
            }
        }
        return items;
    }

    public static NonNullList<ItemStack> unpack(ItemStack reactor) {
        SuitDefinition suit = ((NanoReactorItem)reactor.getItem()).suit();
        return assembled(suit, NanoReactorItem.read(reactor));
    }

    public static int carriedEnergy(ItemStack chest, SuitDefinition suit) {
        CompoundTag tag = chest.getTagElement(CARRIED);
        return tag == null ? 0 : Math.min(tag.getInt("Energy"), carriedCapacity(chest, suit));
    }

    public static int carriedCapacity(ItemStack chest, SuitDefinition suit) {
        return ChestReactor.capacity(level(chest, suit), upgrades(chest)[ChestReactor.Upgrade.CAPACITY.ordinal()]);
    }

    private static int[] upgrades(ItemStack chest) {
        CompoundTag tag = chest.getTagElement(CARRIED);
        int[] all = new int[ChestReactor.Upgrade.values().length];
        int[] saved = tag == null ? all : tag.getIntArray("Upgrades");
        System.arraycopy(saved, 0, all, 0, Math.min(saved.length, all.length));
        return all;
    }

    /** A case fills the reactor of the suit it holds. Returns what went in. */
    public static int charge(ItemStack chest, int amount) {
        CompoundTag tag = isPiece(chest) ? chest.getTagElement(CARRIED) : null;
        if (tag == null) {
            return 0;
        }
        SuitDefinition suit = ((SuitArmorItem)chest.getItem()).definition();
        int energy = carriedEnergy(chest, suit);
        int added = Math.min(amount, carriedCapacity(chest, suit) - energy);
        if (added > 0) {
            tag.putInt("Energy", energy + added);
        }
        return Math.max(0, added);
    }

    // In and out of the chest

    /** Puts the reactor in the chest; the one that was there goes to the inventory. False, with a message, if it cannot be done now. */
    public static boolean install(ServerPlayer player, ItemStack stack) {
        ChestReactor reactor = reactor(player);
        if (reactor == null || !(stack.getItem() instanceof NanoReactorItem item)) {
            return false;
        }
        if (reactor.out()) {
            say(player, "nano_compress_first");
            return false;
        }
        SuitDefinition suit = item.suit();
        NonNullList<ItemStack> pieces = unpack(stack);
        ItemStack chest = pieces.get(CHEST);
        int energy = carriedEnergy(chest, suit);
        int level = level(chest, suit);
        int[] upgrades = upgrades(chest);
        ItemStack old = ItemStack.EMPTY;
        if (reactor.nano() != null) {
            old = remove(player);
        } else if (reactor.installed()) {
            // What was built into the body moves over to the new reactor.
            for (ChestReactor.Upgrade kind : ChestReactor.Upgrade.values()) {
                upgrades[kind.ordinal()] = Math.max(upgrades[kind.ordinal()], reactor.upgrade(kind));
            }
            old = ChestReactorItem.charged(reactor.level(), reactor.energy());
        }
        chest.removeTagKey(CARRIED);
        ArmorySavedData data = ArmorySavedData.get(player.server);
        UUID id = SuitIds.common(pieces);
        ArmoryRecord record = data.get(id);
        if (record == null || !record.owner().equals(player.getUUID())) {
            data.forget(id);
            id = UUID.randomUUID();
            for (ItemStack piece : pieces) {
                SuitIds.stamp(piece, id);
            }
            record = data.create(id, player.getUUID(), suit);
        }
        reactor.installNano(suit, level, energy, upgrades, id, pieces);
        record.lend(null);
        record.setStowed(player.getUUID(), player.level().dimension(), player.blockPosition(), pieces);
        data.changed(record);
        UUID last = id;
        StarkPlayerData.get(player).ifPresent(stark -> {
            stark.setLastSuit(last);
            PalladiumHandler.cleanse(player, stark);
        });
        if (!player.getAbilities().instabuild || stack.hasTag()) {
            stack.shrink(1);
        }
        if (!old.isEmpty()) {
            SuitDamage.giveOrDrop(player, old);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SUIT_POWER_UP.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
        player.displayClientMessage(Component.translatable("message.starkarmory.nano_reactor_installed", new ItemStack(item).getHoverName(), Component.keybind("key.starkarmory.recall")), true);
        return true;
    }

    /** Takes the reactor out of the chest, suit and all. Empty, with a message, while the suit is out. */
    public static ItemStack remove(ServerPlayer player) {
        ChestReactor reactor = reactor(player);
        SuitDefinition suit = reactor == null ? null : reactor.nano();
        if (suit == null) {
            say(player, "no_nano_reactor");
            return ItemStack.EMPTY;
        }
        if (reactor.out() || DeliveryManager.isBusy(reactor.nanoId())) {
            say(player, "nano_compress_first");
            return ItemStack.EMPTY;
        }
        ArmorySavedData data = ArmorySavedData.get(player.server);
        ArmoryRecord record = data.get(reactor.nanoId());
        if (record != null) {
            record.setLoose(player.level().dimension(), player.blockPosition());
            data.changed(record);
        }
        int[] upgrades = reactor.allUpgrades();
        int energy = reactor.energy();
        int level = reactor.level();
        NonNullList<ItemStack> pieces = reactor.takeOut();
        carry(pieces, level, energy, upgrades);
        reactor.clear();
        return pack(suit, pieces);
    }

    public static void removeToInventory(ServerPlayer player) {
        ItemStack stack = remove(player);
        if (!stack.isEmpty()) {
            Component name = stack.getHoverName();
            SuitDamage.giveOrDrop(player, stack);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SUIT_POWER_DOWN.get(), SoundSource.PLAYERS, 0.7F, 1.3F);
            say(player, "nano_reactor_removed", name);
        }
    }

    /** Ordinary armor goes to the inventory before the suit forms. False, with a message, if there is no room or no way. */
    public static boolean undress(ServerPlayer player) {
        if (PlatformSuits.worn(player)) {
            PlatformSuits.refuse(player, true);
            return false;
        }
        Inventory inventory = player.getInventory();
        long armor = 0;
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            armor += player.getItemBySlot(slot).isEmpty() ? 0 : 1;
        }
        long room = inventory.items.stream().filter(ItemStack::isEmpty).count();
        if (armor > room) {
            say(player, "nano_no_room", armor);
            return false;
        }
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack old = player.getItemBySlot(slot);
            if (!old.isEmpty()) {
                player.setItemSlot(slot, ItemStack.EMPTY);
                inventory.setItem(inventory.getFreeSlot(), old);
            }
        }
        return true;
    }

    // The way back

    @Nullable
    public static ServerPlayer online(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getPlayerByUUID(id) instanceof ServerPlayer there) {
                    return there;
                }
            }
        }
        return player;
    }

    /** Whether the suit belongs in its owner's chest, and not in a case with its reactor. */
    public static boolean bound(MinecraftServer server, @Nullable ArmoryRecord record, List<ItemStack> pieces) {
        if (record == null || !applies(record.suit()) || carries(pieces)) {
            return false;
        }
        ServerPlayer owner = online(server, record.owner());
        ChestReactor reactor = reactor(owner);
        return reactor != null ? record.id().equals(reactor.nanoId()) : pieces.stream().anyMatch(NanoReactors::isMade);
    }

    /** Suit or single pieces back into the reactor they came from, wherever they are. False if they did not come from a chest. */
    public static boolean absorb(MinecraftServer server, @Nullable ArmoryRecord record, List<ItemStack> pieces) {
        if (!bound(server, record, pieces)) {
            return false;
        }
        ServerPlayer owner = online(server, record.owner());
        ChestReactor reactor = reactor(owner);
        if (reactor != null) {
            reactor.put(pieces);
            if (!reactor.out()) {
                stowed(owner, record, reactor);
            }
        } else {
            // The owner is away: the copy in the armory waits for them.
            NonNullList<ItemStack> all = record.copySnapshot();
            for (ItemStack stack : pieces) {
                if (stack.getItem() instanceof SuitArmorItem item) {
                    all.set(SuitRack.index(item.getEquipmentSlot()), stack);
                }
            }
            record.lend(null);
            record.setStowed(record.owner(), record.dimension(), record.pos(), complete(record.suit(), all));
            ArmorySavedData.get(server).changed(record);
        }
        return true;
    }

    private static void stowed(ServerPlayer owner, ArmoryRecord record, ChestReactor reactor) {
        record.lend(null);
        record.setStowed(owner.getUUID(), owner.level().dimension(), owner.blockPosition(), reactor.pieces());
        ArmorySavedData.get(owner.server).changed(record);
    }

    /** Everything of the suit that is on the body goes into the reactor at once; what is nowhere to be found is rebuilt as last seen. */
    private static void collapse(ServerPlayer player, ArmoryRecord record, ChestReactor reactor) {
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (isPiece(stack) && record.id().equals(SuitIds.get(stack))) {
                player.setItemSlot(slot, ItemStack.EMPTY);
                reactor.put(List.of(stack));
            }
        }
        reactor.settle();
        stowed(player, record, reactor);
    }

    /** Before the body drops its items: the suit goes back into the reactor, which stays where it is. */
    public static void onDeath(ServerPlayer player) {
        ChestReactor reactor = reactor(player);
        ArmorySavedData data = ArmorySavedData.get(player.server);
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            ArmoryRecord record = isPiece(stack) ? data.get(SuitIds.get(stack)) : null;
            if (record != null && (reactor == null || !record.id().equals(reactor.nanoId()))) {
                // Somebody else's suit.
                player.setItemSlot(slot, ItemStack.EMPTY);
                com.starksolution.armory.Homecoming.pieces(player.server, record.owner(), record, List.of(stack));
            }
        }
        ArmoryRecord own = reactor == null ? null : data.get(reactor.nanoId());
        if (own != null && reactor.out() && own.state() != ArmoryState.SHELL && (own.state() != ArmoryState.WORN || own.heldBy(player.getUUID()))) {
            collapse(player, own, reactor);
        }
    }

    // Keeping watch

    public static void tick(ServerPlayer player) {
        if (player.tickCount % INTERVAL != 0) {
            return;
        }
        ChestReactor reactor = reactor(player);
        if (reactor != null) {
            waiting(player, reactor);
            watch(player, reactor);
        }
        NanoMigration.inventory(player);
    }

    /** Suits kept for this player in the armory: back in the reactor, or as a reactor if there is none waiting for them. */
    private static void waiting(ServerPlayer player, ChestReactor reactor) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        for (ArmoryRecord record : data.owned(player.getUUID())) {
            if (record.state() == ArmoryState.STOWED && applies(record.suit()) && !DeliveryManager.isBusy(record.id())) {
                boolean ours = record.id().equals(reactor.nanoId());
                if (ours && reactor.out()) {
                    reactor.put(record.copySnapshot());
                    reactor.settle();
                    stowed(player, record, reactor);
                } else if (!ours) {
                    ItemStack item = pack(record.suit(), record.copySnapshot());
                    record.setLoose(player.level().dimension(), player.blockPosition());
                    data.madeNano(record.id());
                    data.changed(record);
                    say(player, "nano_migrated", item.getHoverName());
                    SuitDamage.giveOrDrop(player, item);
                }
            }
        }
    }

    private static void watch(ServerPlayer player, ChestReactor reactor) {
        UUID id = reactor.nanoId();
        if (id == null || !reactor.out() || DeliveryManager.isBusy(id)) {
            return;
        }
        ArmorySavedData data = ArmorySavedData.get(player.server);
        ArmoryRecord record = data.get(id);
        if (record == null) {
            record = data.create(id, player.getUUID(), reactor.nano());
        }
        if (id.equals(SuitIds.wornWhole(player))) {
            if (player.tickCount % 20 == 0) {
                List<ItemStack> worn = new ArrayList<>();
                for (EquipmentSlot slot : SuitRack.SLOTS) {
                    worn.add(player.getItemBySlot(slot));
                }
                reactor.remember(worn);
            }
            return;
        }
        switch (record.state()) {
            case SHELL -> {
            }
            case DESTROYED -> {
                // Blown up: the nanites left in the reactor have everything to rebuild.
                reactor.put(broken(reactor.nano(), id));
                stowed(player, record, reactor);
            }
            default -> {
                ServerPlayer friend = record.state() == ArmoryState.WORN && !record.heldBy(player.getUUID()) && record.holder() != null ? online(player.server, record.holder()) : null;
                if (friend == null || !SuitIds.wearsAny(friend, id)) {
                    collapse(player, record, reactor);
                }
            }
        }
    }

    public static NonNullList<ItemStack> broken(SuitDefinition suit, UUID id) {
        NonNullList<ItemStack> pieces = complete(suit, List.of());
        for (ItemStack stack : pieces) {
            SuitIntegrity.setDamaged(stack, true);
            SuitIds.stamp(stack, id);
        }
        SuitEnergy.set(pieces.get(CHEST), 0);
        return pieces;
    }

    static boolean fillMissing(List<ItemStack> pieces, ItemStack old) {
        int index = SuitRack.index(((SuitArmorItem)old.getItem()).getEquipmentSlot());
        ItemStack gap = index < pieces.size() ? pieces.get(index) : ItemStack.EMPTY;
        if (gap.getItem() != old.getItem() || gap.getTag() == null || !gap.getTag().getBoolean(MISSING)) {
            return false;
        }
        CompoundTag carried = gap.getTagElement(CARRIED);
        UUID id = SuitIds.get(gap);
        ItemStack filled = old.copy();
        filled.getOrCreateTag().putBoolean(MADE, true);
        if (id != null) {
            SuitIds.stamp(filled, id);
        }
        if (carried != null) {
            filled.getOrCreateTag().put(CARRIED, carried.copy());
        }
        pieces.set(index, filled);
        return true;
    }

    /** Rebuilt far enough to protect again. */
    public static void repaired(ItemStack stack) {
        if (SuitIntegrity.isDamaged(stack) && SuitIntegrity.stored(stack) >= SuitIntegrity.max(stack) * CommonConfig.NANO_REBUILT_AT.get()) {
            SuitIntegrity.setDamaged(stack, false);
            stack.getOrCreateTag().remove(MISSING);
        }
    }
}

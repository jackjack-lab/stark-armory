package com.starksolution.armory;

import com.starksolution.suit.NanoReactors;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.entity.ShellMode;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.PartingPieces;
import com.starksolution.suit.SuitDefinition;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/** A pilot who dies leaves no suit behind: the worn one and every deployed one go home. */
@EventBusSubscriber(modid = "starkarmory")
public final class DeathReturn {
    private DeathReturn() {
    }

    /** Last of all, so a death prevented by someone else changes nothing; still before the body drops its items. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && NanoReactors.worn(player)) {
            // Never lost and never in a case: back into the reactor, whatever the config says about the others.
            DeliveryManager.entityGone(player);
            NanoReactors.onDeath(player);
        }
        if (event.getEntity() instanceof ServerPlayer player && CommonConfig.SUITS_RETURN_ON_DEATH.get()) {
            DeliveryManager.entityGone(player);
            Tally tally = new Tally();
            deployed(player, tally);
            worn(player, tally);
            if (tally.cases > 0) {
                player.sendSystemMessage(Component.translatable("message.starkarmory.death_cases", tally.cases));
            }

            if (tally.deposits > 0) {
                player.sendSystemMessage(Component.translatable("message.starkarmory.death_deposit", tally.deposits));
            }
        }
    }

    private static void worn(ServerPlayer player, Tally tally) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        Map<Object, NonNullList<ItemStack>> suits = new LinkedHashMap<>();

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof SuitArmorItem item) {
                UUID id = SuitIds.get(stack);
                Object key = data.get(id) != null ? id : item.definition();
                suits.computeIfAbsent(key, k -> NonNullList.withSize(4, ItemStack.EMPTY)).set(SuitRack.index(slot), stack);
                player.setItemSlot(slot, ItemStack.EMPTY);
            }
        }

        suits.forEach((key, items) -> {
            ArmoryRecord record = key instanceof UUID id ? data.get(id) : null;
            SuitDefinition suit = ((SuitArmorItem)items.stream().filter(stack -> !stack.isEmpty()).findFirst().orElseThrow().getItem()).definition();
            List<EquipmentSlot> slots = new ArrayList<>();
            for (EquipmentSlot slot : SuitRack.SLOTS) {
                if (!items.get(SuitRack.index(slot)).isEmpty()) {
                    slots.add(slot);
                }
            }

            if (record != null && record.state() == ArmoryState.WORN && slots.size() < 4) {
                record.setLoose(player.level().dimension(), player.blockPosition());
                data.changed(record);
            }

            send(player, record, items, tally);
            DeliveryManager.start(new PartingPieces(player.serverLevel(), player, suit, slots, record == null ? null : record.home()));
        });
    }

    private static void deployed(ServerPlayer player, Tally tally) {
        ArmorySavedData data = ArmorySavedData.get(player.server);

        for (ArmoryRecord record : data.owned(player.getUUID())) {
            if (record.state() == ArmoryState.SHELL && !DeliveryManager.isBusy(record.id())) {
                SuitShellEntity shell = find(player, record.holder());
                if (shell == null) {
                    // Its chunk is not loaded: the copy in the record goes home, the shell removes itself when it loads.
                    if (record.hasSnapshot()) {
                        send(player, record, record.copySnapshot(), tally);
                    }
                } else if (shell.mode() != ShellMode.CLEAN_SLATE) {
                    collect(player, shell, record, tally);
                }
            }
        }

        for (ServerLevel level : player.server.getAllLevels()) {
            List<SuitShellEntity> unregistered = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof SuitShellEntity shell
                    && shell.isAlive()
                    && player.getUUID().equals(shell.ownerId())
                    && data.get(shell.recordId()) == null
                    && shell.mode() != ShellMode.CLEAN_SLATE) {
                    unregistered.add(shell);
                }
            }

            unregistered.forEach(shell -> collect(player, shell, null, tally));
        }
    }

    private static void collect(ServerPlayer player, SuitShellEntity shell, @Nullable ArmoryRecord record, Tally tally) {
        shell.ejectPassengers();
        NonNullList<ItemStack> items = shell.takeItems();
        shell.discard();
        send(player, record, items, tally);
    }

    private static void send(ServerPlayer player, @Nullable ArmoryRecord record, NonNullList<ItemStack> items, Tally tally) {
        if (record != null && Homecoming.suit(player.server, record, items)) {
            tally.cases += record.state() == ArmoryState.STOWED ? 0 : 1;
        } else {
            if (record == null) {
                Homecoming.pieces(player.server, player.getUUID(), null, items);
            }

            tally.deposits++;
        }
    }

    @Nullable
    private static SuitShellEntity find(ServerPlayer player, @Nullable UUID holder) {
        if (holder != null) {
            for (ServerLevel level : player.server.getAllLevels()) {
                if (level.getEntity(holder) instanceof SuitShellEntity shell) {
                    return shell;
                }
            }
        }

        return null;
    }

    private static final class Tally {
        int cases;
        int deposits;
    }
}

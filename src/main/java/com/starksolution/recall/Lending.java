package com.starksolution.recall;

import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.Homecoming;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.assistant.Assistant;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/** A suit on loan is worn or stands by: it cannot be put away, thrown down or taken along when its borrower leaves. */
@EventBusSubscriber(modid = "starkarmory")
public final class Lending {
    private static final int INTERVAL = 5;

    private Lending() {
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % INTERVAL == 0) {
            for (ArmoryRecord record : List.copyOf(ArmorySavedData.get(player.server).all())) {
                if (player.getUUID().equals(record.lentTo())
                    && (record.state() == ArmoryState.WORN || record.state() == ArmoryState.LOOSE)
                    && !DeliveryManager.isBusy(record.id())
                    && !record.id().equals(SuitIds.wornWhole(player))) {
                    sendHome(player, record);
                }
            }
        }
    }

    /** The owner wants it back while the friend has it on: it opens, lets the friend out and stands there. */
    @Nullable
    public static SuitShellEntity takeOff(ServerPlayer owner, ServerPlayer friend, ArmoryRecord record) {
        if (!record.id().equals(SuitIds.wornWhole(friend))) {
            return null;
        }

        SuitShellEntity shell = RecallService.stepOut(friend);
        if (shell != null) {
            record.lend(null);
            ArmorySavedData.get(owner.server).changed(record);
            // Nobody falls to the ground because a friend changed their mind.
            friend.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0, false, false, true));
            Assistant.remark(friend, Assistant.Line.TAKEN_BACK, owner.getDisplayName());
        }

        return shell;
    }

    /** Whatever the player has of it, worn, carried or held by the mouse, goes home at once. */
    public static boolean sendHome(ServerPlayer player, ArmoryRecord record) {
        NonNullList<ItemStack> pieces = collect(player, record.id());
        if (pieces.stream().allMatch(ItemStack::isEmpty)) {
            return false;
        }

        ArmorySavedData data = ArmorySavedData.get(player.server);
        record.setLoose(player.level().dimension(), player.blockPosition());
        record.lend(null);
        Homecoming.suit(player.server, record, pieces);
        data.changed(record);
        if (record.suit() != null && !record.owner().equals(player.getUUID())) {
            RecallFx.say(player, "message.starkarmory.loan_over", Component.translatable(record.suit().translationKey()));
        }

        return true;
    }

    private static NonNullList<ItemStack> collect(ServerPlayer player, UUID id) {
        NonNullList<ItemStack> pieces = NonNullList.withSize(4, ItemStack.EMPTY);
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (take(pieces, inventory.getItem(i), id)) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }

        if (take(pieces, player.containerMenu.getCarried(), id)) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }

        return pieces;
    }

    private static boolean take(NonNullList<ItemStack> pieces, ItemStack stack, UUID id) {
        if (stack.getItem() instanceof SuitArmorItem item && id.equals(SuitIds.get(stack)) && pieces.get(SuitRack.index(item.getEquipmentSlot())).isEmpty()) {
            pieces.set(SuitRack.index(item.getEquipmentSlot()), stack);
            return true;
        }

        return false;
    }

    private static void returnAll(ServerPlayer player) {
        for (ArmoryRecord record : List.copyOf(ArmorySavedData.get(player.server).all())) {
            if (player.getUUID().equals(record.lentTo()) && (record.state() == ArmoryState.WORN || record.state() == ArmoryState.LOOSE)) {
                sendHome(player, record);
            }
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            ItemStack stack = event.getEntity().getItem();
            ArmoryRecord record = ArmorySavedData.get(player.server).get(SuitIds.get(stack));
            if (record != null && player.getUUID().equals(record.lentTo())) {
                event.setCanceled(true);
                Homecoming.pieces(player.server, record.owner(), record, List.of(stack));
                sendHome(player, record);
            }
        }
    }

    /** Before the player is saved. */
    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            returnAll(player);
            SuitOffers.forget(player.getUUID());
        }
    }

    /** After the usual way home of the dead, for servers that turned it off. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            returnAll(player);
        }
    }
}

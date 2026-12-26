package com.starksolution.armory;

import com.starksolution.block.entity.SuitRack;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.DropPodDelivery;
import com.starksolution.recall.RecallFx;
import com.starksolution.recall.SpawnPoints;
import com.starksolution.recall.SuitAssembly;
import com.starksolution.recall.SuitSource;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.ModSuits;
import com.starksolution.suit.SuitDefinition;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Where the mechs wait: no case is big enough, so they go up into the sky and come down in a pod. */
public final class Orbit {
    private Orbit() {
    }

    /** True if this is one of those that wait up there, and it is there now. */
    public static boolean store(MinecraftServer server, ArmoryRecord record, List<ItemStack> items) {
        if (record.suit() == null || !record.suit().mech()) {
            return false;
        }

        items.forEach(SuitAssembly::markComplete);
        record.setOrbit(items);
        ArmorySavedData.get(server).changed(record);
        return true;
    }

    /** All four pieces of a mech in one bag are a finished machine: up it goes. */
    public static boolean collect(ServerPlayer player) {
        for (SuitDefinition suit : ModSuits.all()) {
            if (suit.mech() && collect(player, suit)) {
                return true;
            }
        }

        return false;
    }

    private static boolean collect(ServerPlayer player, SuitDefinition suit) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        Inventory inventory = player.getInventory();
        int[] slots = {-1, -1, -1, -1};
        ArmoryRecord record = null;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof SuitArmorItem item && item.definition() == suit && slots[SuitRack.index(item.getEquipmentSlot())] < 0) {
                ArmoryRecord known = data.get(SuitIds.get(stack));
                boolean mine = known == null || known.owner().equals(player.getUUID()) && !DeliveryManager.isBusy(known.id());
                if (mine && (record == null || known == null || known == record)) {
                    slots[SuitRack.index(item.getEquipmentSlot())] = i;
                    record = known == null ? record : known;
                }
            }
        }

        NonNullList<ItemStack> pieces = NonNullList.withSize(4, ItemStack.EMPTY);
        for (int i = 0; i < 4; i++) {
            if (slots[i] < 0) {
                return false;
            }

            pieces.set(i, inventory.getItem(slots[i]));
        }

        if (record == null) {
            record = data.create(UUID.randomUUID(), player.getUUID(), suit);
        }

        for (int i = 0; i < 4; i++) {
            SuitIds.stamp(pieces.get(i), record.id());
            inventory.setItem(slots[i], ItemStack.EMPTY);
        }

        record.setLoose(player.level().dimension(), player.blockPosition());
        store(player.server, record, pieces);
        UUID id = record.id();
        StarkPlayerData.get(player).ifPresent(stark -> {
            if (stark.lastSuit() == null || data.get(stark.lastSuit()) == null) {
                stark.setLastSuit(id);
            }
        });
        Vec3 at = player.position().add(player.getLookAngle().multiply(3.0, 0.0, 3.0));
        ServerLevel level = player.serverLevel();
        for (int up = 0; up < 40; up++) {
            level.sendParticles(player, ParticleTypes.FLAME, true, at.x, at.y + up, at.z, 6, 0.25, 0.5, 0.25, 0.02);
            level.sendParticles(player, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, at.x, at.y + up, at.z, 2, 0.4, 0.5, 0.4, 0.01);
        }

        level.playSound(null, at.x, at.y, at.z, ModSounds.MISSILE_LAUNCH.get(), SoundSource.PLAYERS, 2.0F, 0.5F);
        player.sendSystemMessage(Component.translatable("message.starkarmory.mech_in_orbit", Component.translatable(suit.translationKey())));
        return true;
    }

    /** Where the pod can come down near somebody; null under a roof. */
    @Nullable
    public static Vec3 landing(ServerPlayer near, int index) {
        return SpawnPoints.podLanding(near.serverLevel(), near, index);
    }

    /**
     * Comes down beside a player.
     *
     * @param then what it does on the ground; null opens it for the player
     */
    public static boolean drop(ServerPlayer near, ArmoryRecord record, int index, @Nullable Consumer<SuitShellEntity> then) {
        Vec3 landing = record.state() == ArmoryState.ORBIT ? landing(near, index) : null;
        SuitSource source = landing == null ? null : SuitSource.take(near.server, near, record, false);
        if (source == null || source.items() == null) {
            return false;
        }

        DropPodDelivery.launch(near.serverLevel(), record.id(), near, record.owner(), record.suit(), source.items(), landing, then);
        return true;
    }

    public static void refuse(ServerPlayer player) {
        RecallFx.say(player, "message.starkarmory.needs_open_sky");
    }
}

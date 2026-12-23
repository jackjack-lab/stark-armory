package com.starkarmory.suit;

import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.armory.SuitIds;
import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.entity.MechEntity;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.recall.DeliveryManager;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory")
public final class MechEvents {
    private MechEvents() {
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            MechEntity mech = SuitAccess.drivenMech(player);
            DamageSource source = event.getSource();
            if (mech != null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
                if (!source.is(DamageTypes.IN_WALL) && !source.is(DamageTypes.DROWN) && !source.is(DamageTypes.FALL)) {
                    if (source.getEntity() != player && source.getEntity() != mech) {
                        mech.hurt(source, event.getAmount());
                    }
                }
            }
        }
    }

    public static void tick(ServerPlayer player) {
        if (!player.isPassenger() && !player.isSpectator() && player.isAlive()) {
            SuitDefinition suit = SuitCapabilities.wornSuit(player);
            if (suit != null && suit.mech()) {
                UUID id = SuitIds.wornWhole(player);
                if (!DeliveryManager.isBusy(id)) {
                    NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);

                    for (EquipmentSlot slot : SuitRack.SLOTS) {
                        items.set(SuitRack.index(slot), player.getItemBySlot(slot));
                        player.setItemSlot(slot, ItemStack.EMPTY);
                    }

                    ServerLevel level = player.serverLevel();
                    ArmorySavedData data = ArmorySavedData.get(player.server);
                    ArmoryRecord record = data.get(id);
                    MechEntity mech = MechEntity.create(
                        level,
                        suit,
                        items,
                        player.position(),
                        player.getYRot(),
                        record == null ? null : record.id(),
                        record == null ? player.getUUID() : record.owner()
                    );
                    if (record != null) {
                        record.setShell(mech.getUUID(), level.dimension(), player.blockPosition(), items);
                        data.changed(record);
                    }

                    level.addFreshEntity(mech);
                    mech.enter(player);
                }
            }
        }
    }
}

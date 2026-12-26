package com.starksolution.item;

import com.starksolution.config.CommonConfig;
import com.starksolution.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory")
public final class ManualGift {
    private static final String GIVEN = "starkarmory.manual_given";

    private ManualGift() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && CommonConfig.GIVE_MANUAL.get()) {
            CompoundTag data = player.getPersistentData();
            CompoundTag persisted = data.getCompound("PlayerPersisted");
            if (!persisted.getBoolean("starkarmory.manual_given")) {
                persisted.putBoolean("starkarmory.manual_given", true);
                data.put("PlayerPersisted", persisted);
                ItemStack manual = new ItemStack(ModItems.STARK_MANUAL.get());
                if (!player.getInventory().add(manual)) {
                    player.drop(manual, false);
                }
            }
        }
    }
}

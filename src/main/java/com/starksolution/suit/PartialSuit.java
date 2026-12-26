package com.starksolution.suit;

import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.SuitAssembly;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Passive effects of the single pieces: legs, reserves, and repair of suits left half built by a crash. */
@EventBusSubscriber(modid = "starkarmory")
public final class PartialSuit {
    private static final UUID LEGS_ID = UUID.fromString("5b0f1b8e-61a4-4d55-9b0e-0e3f1c2a7a08");

    private PartialSuit() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player) {
            tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        SuitCapabilities caps = SuitCapabilities.of(player);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            double bonus = caps.energy(player) > 0 ? caps.runBonus() : 0.0;
            AttributeModifier current = speed.getModifier(LEGS_ID);
            if ((current == null ? 0.0 : current.getAmount()) != bonus) {
                speed.removeModifier(LEGS_ID);
                if (bonus != 0.0) {
                    speed.addTransientModifier(new AttributeModifier(LEGS_ID, "Powered legs", bonus, Operation.MULTIPLY_BASE));
                }
            }
        }

        if (caps.chest() && player.tickCount % 20 == 0) {
            caps.refillReserves(player);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player) {
            double bonus = SuitCapabilities.of(player).jumpBonus();
            if (bonus > 0.0) {
                player.setDeltaMovement(player.getDeltaMovement().add(0.0, bonus, 0.0));
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (DeliveryManager.find(d -> d.involves(event.getEntity())) == null) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = event.getEntity().getItemBySlot(slot);
                if (slot.isArmor() && stack.getItem() instanceof com.starksolution.item.SuitArmorItem) {
                    SuitAssembly.markComplete(stack);
                }
            }
        }
    }
}

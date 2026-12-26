package com.starksolution.gadget;

import com.starksolution.progress.GlassesLesson;
import net.minecraft.world.entity.player.Player;
import com.starksolution.suit.DeployType;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitAccess;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.item.GadgetItem;
import com.starksolution.item.ScanGlassesItem;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitDamage;
import com.starksolution.assistant.Assistant;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/** The glasses of the assistant: worn in a slot of their own, lit they are as good as a tablet in the hand. */
public final class Glasses {
    public static final String SLOT = "glasses";
    private static final String ON = "On";

    private Glasses() {
    }

    public static ItemStack worn(LivingEntity wearer) {
        return CuriosApi.getCuriosInventory(wearer).resolve()
            .flatMap(worn -> worn.findFirstCurio(stack -> stack.getItem() instanceof ScanGlassesItem)).map(SlotResult::stack).orElse(ItemStack.EMPTY);
    }

    public static boolean on(LivingEntity wearer) {
        return lit(worn(wearer)) && !covered(wearer);
    }

    /** A suit or a mech leaves no room for them; nanites do once they uncover the head. */
    public static boolean covered(LivingEntity wearer) {
        ItemStack helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
        return wearer instanceof Player player && SuitAccess.drivenMech(player) != null
            || helmet.getItem() instanceof SuitArmorItem piece && !(nanites(piece) && SuitArmorItem.isFaceplateOpen(helmet))
            || wearer.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SuitArmorItem chest && !nanites(chest);
    }

    private static boolean nanites(SuitArmorItem piece) {
        SuitDefinition suit = piece.definition();
        return suit.nanotech() || suit.deployType() == DeployType.NANO || suit.deployType() == DeployType.EXTREMIS;
    }

    public static boolean lit(ItemStack glasses) {
        return glasses.hasTag() && glasses.getTag().getBoolean(ON) && GadgetItem.energy(glasses) > 0;
    }

    public static void toggle(ServerPlayer player) {
        ItemStack glasses = worn(player);
        if (!glasses.isEmpty() && !player.isSpectator()) {
            boolean on = !lit(glasses);
            if (on && covered(player)) {
                player.displayClientMessage(Component.translatable("message.starkarmory.glasses_covered"), true);
            } else if (on && GadgetItem.energy(glasses) <= 0) {
                player.displayClientMessage(Component.translatable("message.starkarmory.gadget_flat"), true);
            } else {
                light(player, glasses, on);
                if (on) {
                    GlassesLesson.first(player);
                }
            }
        }
    }

    public static void light(LivingEntity wearer, ItemStack glasses, boolean on) {
        glasses.getOrCreateTag().putBoolean(ON, on);
        wearer.level().playSound(
            null, wearer.getX(), wearer.getEyeY(), wearer.getZ(), (on ? ModSounds.GLASSES_ON : ModSounds.GLASSES_OFF).get(), SoundSource.PLAYERS, 0.5F, 1.0F
        );
    }

    /** Up to 1.1 they were worn as a helmet: those go to their slot, or to the inventory when it is taken. */
    public static void convert(ServerPlayer player) {
        ItemStack old = player.getItemBySlot(EquipmentSlot.HEAD);
        if (old.getItem() instanceof ScanGlassesItem) {
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            if (!wear(player, old)) {
                SuitDamage.giveOrDrop(player, old);
            }
        }
    }

    public static boolean wear(LivingEntity wearer, ItemStack glasses) {
        return CuriosApi.getCuriosInventory(wearer).resolve().map(worn -> {
            var slot = worn.getStacksHandler(SLOT).orElse(null);
            if (slot == null || slot.getSlots() == 0 || !slot.getStacks().getStackInSlot(0).isEmpty()) {
                return false;
            }

            worn.setEquippedCurio(SLOT, 0, glasses);
            return true;
        }).orElse(false);
    }

    public static Component title() {
        return title(Assistant.shownName());
    }

    public static Component title(String assistant) {
        return Component.translatable("item.starkarmory.scan_glasses", assistant);
    }
}

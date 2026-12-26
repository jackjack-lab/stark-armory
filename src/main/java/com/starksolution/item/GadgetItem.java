package com.starksolution.item;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.ChestReactor;
import com.starksolution.gadget.Gadget;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

/** What all gadgets share: a charge that refills from a portable battery or from the reactor in the chest, and a history of trials. */
public abstract class GadgetItem extends Item {
    private static final String ENERGY = "Energy";
    private static final int TOP_UP = 2000;
    protected final Gadget gadget;

    protected GadgetItem(Gadget gadget, Properties properties) {
        super(properties);
        this.gadget = gadget;
    }

    public Gadget gadget() {
        return this.gadget;
    }

    /** Gadgets leave the bench charged. */
    public static int energy(ItemStack stack) {
        int full = capacity(stack);
        return stack.hasTag() && stack.getTag().contains(ENERGY) ? Math.min(full, stack.getTag().getInt(ENERGY)) : full;
    }

    public static int capacity(ItemStack stack) {
        return stack.getItem() instanceof GadgetItem item ? item.gadget.capacity() : 0;
    }

    public static void setEnergy(ItemStack stack, int energy) {
        stack.getOrCreateTag().putInt(ENERGY, Math.max(0, Math.min(capacity(stack), energy)));
    }

    public static int receive(ItemStack stack, int amount) {
        int added = Math.max(0, Math.min(amount, capacity(stack) - energy(stack)));
        if (added > 0) {
            setEnergy(stack, energy(stack) + added);
        }

        return added;
    }

    /** All or nothing. */
    protected static boolean spend(Player player, ItemStack stack, int amount) {
        if (player.getAbilities().instabuild) {
            return true;
        } else if (energy(stack) < amount) {
            player.displayClientMessage(Component.translatable("message.starkarmory.gadget_flat"), true);
            return false;
        } else {
            setEnergy(stack, energy(stack) - amount);
            return true;
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (entity instanceof ServerPlayer player) {
            this.topUp(stack, player);
        }
    }

    /** From the portable batteries first, then from the reactor in the chest. */
    protected void topUp(ItemStack stack, ServerPlayer player) {
        int room = capacity(stack) - energy(stack);
        if (room > 0 && this.gadget != Gadget.PORTABLE_BATTERY && player.tickCount % 20 == 0) {
            int wanted = Math.min(room, TOP_UP);
            for (ItemStack other : player.getInventory().items) {
                if (wanted > 0 && other.getItem() instanceof PortableBatteryItem) {
                    int moved = Math.min(wanted, energy(other));
                    setEnergy(other, energy(other) - moved);
                    wanted -= receive(stack, moved);
                }
            }

            ChestReactor reactor = StarkPlayerData.get(player).map(StarkPlayerData::reactor).orElse(null);
            if (wanted > 0 && reactor != null && reactor.ratio() > 0.2F) {
                receive(stack, reactor.drain(wanted));
            }
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return slotChanged || !old.is(now.getItem());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return this.gadget.capacity() > 0 && energy(stack) < this.gadget.capacity();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * energy(stack) / this.gadget.capacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x7FE3FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starkarmory." + this.gadget.id()).withStyle(ChatFormatting.GRAY));
        if (this.gadget.capacity() > 0) {
            tooltip.add(Component.translatable("tooltip.starkarmory.gadget_energy", energy(stack) / 1000, this.gadget.capacity() / 1000).withStyle(ChatFormatting.YELLOW));
        }

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> tooltip.add(com.starksolution.client.hud.ClientGadgets.status(this.gadget)));
    }
}

package com.starkarmory.suit;

import com.starkarmory.config.CommonConfig;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public final class NanoRepair {
    private static final int INTERVAL = 40;
    private static final DustParticleOptions NANITE_DUST = new DustParticleOptions(new Vector3f(0.85F, 0.15F, 0.1F), 0.8F);

    private NanoRepair() {
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 40 == 0) {
            SuitDefinition suit = SuitCapabilities.fullSuit(player);
            if (suit != null && suit.nanotech()) {
                ItemStack worst = ItemStack.EMPTY;
                float worstRatio = 1.0F;

                for (ItemStack piece : player.getInventory().armor) {
                    if (piece.getItem() instanceof SuitArmorItem && !SuitIntegrity.isDamaged(piece)) {
                        float ratio = SuitIntegrity.ratio(piece);
                        if (ratio < worstRatio) {
                            worst = piece;
                            worstRatio = ratio;
                        }
                    }
                }

                if (!worst.isEmpty() && takeNanite(player)) {
                    int repaired = Math.min(SuitIntegrity.max(worst), SuitIntegrity.get(worst) + CommonConfig.NANITE_REPAIR_PER_ITEM.get());
                    SuitIntegrity.set(worst, repaired);
                    player.serverLevel().sendParticles(NANITE_DUST, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.3, 0.5, 0.3, 0.0);
                }
            }
        }
    }

    private static boolean takeNanite(ServerPlayer player) {
        Inventory inventory = player.getInventory();

        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (stack.is(ModItems.NANITES.get())) {
                stack.shrink(1);
                return true;
            }
        }

        return false;
    }
}

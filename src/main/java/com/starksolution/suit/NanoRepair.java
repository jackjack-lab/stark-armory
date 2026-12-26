package com.starksolution.suit;

import net.minecraft.world.entity.EquipmentSlot;
import com.starksolution.config.CommonConfig;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.registry.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public final class NanoRepair {
    private static final int INTERVAL = 40;
    private static final int REPAIR_NANITES = 2;
    private static final int INTEGRITY_PER_NANITE = 15;
    private static final DustParticleOptions NANITE_DUST = new DustParticleOptions(new Vector3f(0.85F, 0.15F, 0.1F), 0.8F);

    private NanoRepair() {
    }

    public static void tick(ServerPlayer player) {
        SuitDefinition active = SuitCapabilities.fullSuit(player);
        if (active != null) {
            NaniteReserve.tick(player, active);
        }

        if (player.tickCount % 40 == 0) {
            SuitDefinition suit = SuitCapabilities.fullSuit(player);
            if (suit != null && suit.nanotech()) {
                ItemStack worst = ItemStack.EMPTY;
                float worstRatio = 1.0F;

                for (ItemStack piece : player.getInventory().armor) {
                    if (piece.getItem() instanceof SuitArmorItem && (NanoReactors.isPiece(piece) || !SuitIntegrity.isDamaged(piece))) {
                        float ratio = (float)SuitIntegrity.stored(piece) / Math.max(1, SuitIntegrity.max(piece));
                        if (ratio < worstRatio) {
                            worst = piece;
                            worstRatio = ratio;
                        }
                    }
                }

                ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                int own = worst.isEmpty() ? 0 : Math.min(REPAIR_NANITES, NaniteReserve.free(suit, chest));
                if (own > 0) {
                    NaniteReserve.use(suit, chest, own);
                    SuitIntegrity.set(worst, Math.min(SuitIntegrity.max(worst), SuitIntegrity.stored(worst) + own * INTEGRITY_PER_NANITE));
                    player.serverLevel().sendParticles(NANITE_DUST, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.3, 0.5, 0.3, 0.0);
                } else if (!worst.isEmpty() && takeNanite(player)) {
                    int repaired = Math.min(SuitIntegrity.max(worst), SuitIntegrity.stored(worst) + CommonConfig.NANITE_REPAIR_PER_ITEM.get());
                    SuitIntegrity.set(worst, repaired);
                    player.serverLevel().sendParticles(NANITE_DUST, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.3, 0.5, 0.3, 0.0);
                }
                if (NanoReactors.isPiece(worst)) {
                    NanoReactors.repaired(worst);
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

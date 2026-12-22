package com.starkarmory.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starkarmory.block.entity.StarkWorkbenchBlockEntity;
import com.starkarmory.registry.ModItems;
import com.starkarmory.suit.ModSuits;
import com.starkarmory.suit.SuitDefinition;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.level.Level;

public class StarkWorkbenchRenderer implements BlockEntityRenderer<StarkWorkbenchBlockEntity> {
    private static final int HOLOGRAM_RGB = 5232895;
    private static final Map<String, Map<EquipmentSlot, ItemStack>> SUITS = new HashMap<>();

    public StarkWorkbenchRenderer(Context context) {
    }

    private static Map<EquipmentSlot, ItemStack> pieces(SuitDefinition suit) {
        return SUITS.computeIfAbsent(suit.id(), id -> {
            Map<EquipmentSlot, ItemStack> pieces = new EnumMap<>(EquipmentSlot.class);

            for (Type type : Type.values()) {
                pieces.put(type.getSlot(), new ItemStack(ModItems.piece(suit, type)));
            }

            return pieces;
        });
    }

    public void render(StarkWorkbenchBlockEntity bench, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = bench.getLevel();
        if (level != null && !bench.crude() && !bench.hologram().isEmpty()) {
            SuitDefinition suit = ModSuits.byId(bench.hologram());
            if (suit != null) {
                float time = (float)level.getGameTime() + partialTick;
                int alpha = bench.researching() ? 110 + Math.round(60.0F * Mth.sin(time * 0.35F)) : 150;
                Map<EquipmentSlot, ItemStack> pieces = pieces(suit);
                pose.pushPose();
                pose.translate(0.5, 1.02, 0.5);
                pose.scale(0.42F, 0.42F, 0.42F);
                SuitDisplay.renderHologram(
                    level, slot -> pieces.getOrDefault(slot, ItemStack.EMPTY), time * 1.5F % 360.0F, partialTick, pose, buffers, alpha << 24 | 5232895
                );
                pose.popPose();
            }
        }
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}

package com.starkarmory.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starkarmory.block.entity.SuitRack;
import com.starkarmory.client.render.SuitArmorRenderer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class SuitDisplay {
    @Nullable
    private static ArmorStand stand;

    private SuitDisplay() {
    }

    private static ArmorStand stand(Level level) {
        if (stand == null || stand.level() != level) {
            stand = new ArmorStand(EntityType.ARMOR_STAND, level);
            stand.setInvisible(true);
            stand.setNoBasePlate(true);
            stand.setShowArms(true);
        }

        return stand;
    }

    public static void render(
        Level level, Function<EquipmentSlot, ItemStack> pieces, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light
    ) {
        ArmorStand display = stand(level);

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            display.setItemSlot(slot, pieces.apply(slot));
        }

        display.setYRot(yaw);
        display.yRotO = yaw;
        display.yBodyRot = yaw;
        display.yBodyRotO = yaw;
        display.yHeadRot = yaw;
        display.yHeadRotO = yaw;
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(display).render(display, yaw, partialTick, pose, buffers, light);

        for (EquipmentSlot slot : SuitRack.SLOTS) {
            display.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    public static void renderHologram(
        Level level, Function<EquipmentSlot, ItemStack> pieces, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int argb
    ) {
        SuitArmorRenderer.beginHologram(argb);

        try {
            render(level, pieces, yaw, partialTick, pose, buffers, 15728880);
        } finally {
            SuitArmorRenderer.endHologram();
        }
    }
}

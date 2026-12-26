package com.starksolution.client.render.block;

import com.starksolution.registry.ModItems;
import net.minecraft.world.item.ArmorItem.Type;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.client.render.SuitArmorRenderer;
import com.starksolution.suit.SuitDefinition;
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

    private static final Map<String, Map<EquipmentSlot, ItemStack>> SUITS = new HashMap<>();

    private SuitDisplay() {
    }

    /** A new suit of the kind, only to be looked at. */
    public static Map<EquipmentSlot, ItemStack> pieces(SuitDefinition suit) {
        return SUITS.computeIfAbsent(suit.id(), id -> {
            Map<EquipmentSlot, ItemStack> pieces = new EnumMap<>(EquipmentSlot.class);
            for (Type type : Type.values()) {
                pieces.put(type.getSlot(), new ItemStack(ModItems.piece(suit, type)));
            }

            return pieces;
        });
    }

    /** The whole suit in the room of a case, feet at the origin, turned by yaw; see-through when argb is not zero. */
    public static void model(Level level, SuitDefinition suit, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int argb) {
        Map<EquipmentSlot, ItemStack> pieces = pieces(suit);
        if (argb != 0) {
            SuitArmorRenderer.beginHologram(argb);
        }

        try {
            renderInCase(
                level, suit, suit.mech() ? SuitFit.Room.BIG : SuitFit.Room.SLIM, slot -> pieces.getOrDefault(slot, ItemStack.EMPTY), yaw, partialTick, pose, buffers, 15728880
            );
        } finally {
            if (argb != 0) {
                SuitArmorRenderer.endHologram();
            }
        }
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

    /** The suit at rest, arms at its sides, inside the walls of its case. The pose is at the middle of the floor. */
    public static void renderInCase(
        Level level, SuitDefinition suit, SuitFit.Room room, Function<EquipmentSlot, ItemStack> pieces, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light
    ) {
        SuitFit fit = SuitFit.of(suit, room);
        if (fit != null) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            pose.scale(fit.scale(), fit.scale(), fit.scale());
            pose.translate(fit.offset().x / 16.0F, fit.offset().y / 16.0F, fit.offset().z / 16.0F);
            SuitArmorRenderer.beginDisplay(fit.armShift(), room == SuitFit.Room.OPEN ? 0.07F : 0.0F);

            try {
                render(level, pieces, 180.0F, partialTick, pose, buffers, light);
            } finally {
                SuitArmorRenderer.endDisplay();
                pose.popPose();
            }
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

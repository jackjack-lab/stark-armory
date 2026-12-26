package com.starksolution.suit;

import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.MechRubble;
import com.starksolution.config.CommonConfig;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.entity.MechEntity;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed;
import net.minecraftforge.event.entity.player.PlayerEvent.HarvestCheck;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** The striker's 3x3 digging: the pistons also work bare-handed, like an iron tool. */
@EventBusSubscriber(modid = "starkarmory")
public final class SuitDigging {
    private static final int BLOCK_COST = 40;
    private static final float BARE_HAND_SPEED = 8.0F;
    private static final Set<UUID> DIGGING = new HashSet<>();

    private SuitDigging() {
    }

    private static boolean wide(Player player) {
        return AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.WIDE_DIG.get()) && SuitCapabilities.fullSuit(player) != null;
    }

    /** The hands of a mech are as wide as that by nature. */
    private static boolean machine(Player player) {
        MechEntity mech = SuitAccess.drivenMech(player);
        return mech != null && mech.digs() && CommonConfig.MECHS_DIG_WIDE.get() && !MechRubble.crushing();
    }

    @SubscribeEvent
    public static void onHarvest(HarvestCheck event) {
        if (!event.canHarvest() && !event.getTargetBlock().is(BlockTags.NEEDS_DIAMOND_TOOL) && wide(event.getEntity())) {
            event.setCanHarvest(true);
        }
    }

    @SubscribeEvent
    public static void onSpeed(BreakSpeed event) {
        if (event.getEntity().getMainHandItem().isEmpty() && wide(event.getEntity())) {
            event.setNewSpeed(event.getNewSpeed() * BARE_HAND_SPEED);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !player.isShiftKeyDown() && !DIGGING.contains(player.getUUID()) && (wide(player) || machine(player))) {
            DIGGING.add(player.getUUID());
            try {
                around(player, event.getPos(), event.getState());
            } finally {
                DIGGING.remove(player.getUUID());
            }
        }
    }

    private static void around(ServerPlayer player, BlockPos origin, BlockState struck) {
        ServerLevel level = player.serverLevel();
        float limit = Math.max(3.0F, struck.getDestroySpeed(level, origin) * 1.5F);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        Direction.Axis axis = face(player, origin).getAxis();
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) {
                    continue;
                }

                BlockPos pos = switch (axis) {
                    case X -> origin.offset(0, a, b);
                    case Y -> origin.offset(a, 0, b);
                    case Z -> origin.offset(a, b, 0);
                };
                BlockState state = level.getBlockState(pos);
                float hardness = state.getDestroySpeed(level, pos);
                if (state.isAir() || state.hasBlockEntity() || hardness < 0.0F || hardness > limit || !player.hasCorrectToolForDrops(state)) {
                    continue;
                }

                // A mech pays for every block it breaks anyway.
                if (!player.getAbilities().instabuild && !machine(player) && SuitEnergy.extract(player, BLOCK_COST, false) < BLOCK_COST) {
                    return;
                }

                player.gameMode.destroyBlock(pos);
            }
        }
    }

    private static Direction face(ServerPlayer player, BlockPos origin) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(7.0)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getBlockPos().equals(origin)) {
            return hit.getDirection();
        }

        Vec3 look = player.getLookAngle();
        return Direction.getNearest(look.x, look.y, look.z);
    }
}

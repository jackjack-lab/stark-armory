package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.ExplosionMemory;
import com.starkarmory.ability.InputType;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModEffects;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitIntegrity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;

public final class WorkshopAbility extends Ability {
    private static final int OVERDRIVE_TICKS = 200;
    private static final double JACKHAMMER_REACH = 5.0;
    private static final float JACKHAMMER_MAX_HARDNESS = 50.0F;
    private static final double WELD_RADIUS = 20.0;
    private static final int WELD_MAX = 512;
    private static final int REPAIR_INGOTS = 4;
    private final WorkshopAbility.Kind kind;

    public WorkshopAbility(WorkshopAbility.Kind kind, int energy, int cooldown) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(energy).cooldown(cooldown));
        this.kind = kind;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        return switch (this.kind) {
            case OVERDRIVE -> this.overdrive(ctx);
            case JACKHAMMER -> this.jackhammer(ctx);
            case WELD_DRONES -> this.weld(ctx);
            case FIELD_REPAIR -> this.fieldRepair(ctx);
        };
    }

    private boolean overdrive(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (player.hasEffect(ModEffects.OVERDRIVE.get())) {
            return false;
        }

        player.addEffect(new MobEffectInstance(ModEffects.OVERDRIVE.get(), 200, 0, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1, false, false, false));
        player.serverLevel().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(0.5), player.getZ(), 24, 0.4, 0.6, 0.4, 0.04);
        playSound(player, ModSounds.REPULSOR_CHARGE.get(), 1.0F, 1.8F);
        hudMessage(player, Component.translatable("hud.starkarmory.overdrive", 10), false);
        return true;
    }

    private boolean jackhammer(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(5.0)), Block.OUTLINE, Fluid.NONE, player));
        if (hit.getType() != Type.BLOCK) {
            hudMessage(player, Component.translatable("hud.starkarmory.no_block"), true);
            return false;
        }

        Direction into = hit.getDirection().getOpposite();
        BlockPos origin = hit.getBlockPos();
        int dug = 0;

        for (int depth = 0; depth < 3; depth++) {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    BlockPos pos = switch (into.getAxis()) {
                        case X -> origin.offset(into.getStepX() * depth, a, b);
                        case Y -> origin.offset(a, into.getStepY() * depth, b);
                        case Z -> origin.offset(a, b, into.getStepZ() * depth);
                    };
                    if (dig(player, level, pos)) {
                        dug++;
                    }
                }
            }
        }

        if (dug == 0) {
            hudMessage(player, Component.translatable("hud.starkarmory.no_block"), true);
            return false;
        } else {
            playSound(player, ModSounds.METAL_CLANK.get(), 1.0F, 0.6F);
            playSound(player, SoundEvents.ANVIL_LAND, 0.4F, 1.8F);
            return true;
        }
    }

    private static boolean dig(ServerPlayer player, ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.isAir() && !state.hasBlockEntity() && state.getFluidState().isEmpty()) {
            float hardness = state.getDestroySpeed(level, pos);
            if (!(hardness < 0.0F) && !(hardness > 50.0F)) {
                return ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) == -1
                    ? false
                    : level.destroyBlock(pos, !player.getAbilities().instabuild, player);
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean weld(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        int rebuilt = ExplosionMemory.rebuild(player, 20.0, 512);
        if (rebuilt == 0) {
            hudMessage(player, Component.translatable("hud.starkarmory.weld_nothing"), true);
            return false;
        } else {
            player.serverLevel().sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY(1.5), player.getZ(), 30, 1.5, 0.8, 1.5, 0.1);
            playSound(player, SoundEvents.ANVIL_USE, 0.6F, 1.6F);
            hudMessage(player, Component.translatable("hud.starkarmory.weld_done", rebuilt), false);
            return true;
        }
    }

    private boolean fieldRepair(AbilityContext ctx) {
        ServerPlayer player = ctx.player();

        int used;
        for (used = 0; used < 4; used++) {
            ItemStack piece = mostDamaged(player);
            if (piece == null) {
                break;
            }

            if (!player.getAbilities().instabuild) {
                int slot = ingotSlot(player.getInventory());
                if (slot < 0) {
                    break;
                }

                player.getInventory().getItem(slot).shrink(1);
            }

            if (SuitIntegrity.isDamaged(piece)) {
                SuitIntegrity.setDamaged(piece, false);
            }

            int max = SuitIntegrity.max(piece);
            SuitIntegrity.set(piece, SuitIntegrity.stored(piece) + Math.max(1, max / 4));
        }

        if (used == 0) {
            boolean needed = mostDamaged(player) != null;
            hudMessage(player, Component.translatable(needed ? "hud.starkarmory.repair_no_ingots" : "hud.starkarmory.repair_not_needed"), needed);
            return false;
        } else {
            player.serverLevel().sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY(0.6), player.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
            playSound(player, SoundEvents.ANVIL_USE, 0.7F, 1.3F);
            hudMessage(player, Component.translatable("hud.starkarmory.field_repair", used), false);
            return true;
        }
    }

    @Nullable
    private static ItemStack mostDamaged(ServerPlayer player) {
        ItemStack worst = null;
        float worstRatio = 1.0F;

        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof SuitArmorItem) {
                float ratio = SuitIntegrity.ratio(stack);
                if (ratio < worstRatio) {
                    worstRatio = ratio;
                    worst = stack;
                }
            }
        }

        return worst;
    }

    private static int ingotSlot(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(Items.IRON_INGOT)
                || stack.is(Items.COPPER_INGOT)
                || stack.is(net.minecraftforge.common.Tags.Items.INGOTS_IRON)
                || stack.is(net.minecraftforge.common.Tags.Items.INGOTS_COPPER)) {
                return i;
            }
        }

        return -1;
    }

    public enum Kind {
        OVERDRIVE,
        JACKHAMMER,
        WELD_DRONES,
        FIELD_REPAIR;
    }
}

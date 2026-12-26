package com.starksolution.ability.impl;

import net.minecraftforge.common.ForgeHooks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.InputType;
import com.starksolution.entity.MechEntity;
import com.starksolution.suit.SuitAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class MechGrabAbility extends Ability {
    private static final float THROW_DAMAGE = 6.0F;
    private static final double BLOCK_REACH = 6.0;
    private static final float MAX_HARDNESS = 10.0F;

    public MechGrabAbility() {
        super(Ability.Properties.of(AbilitySlot.UNIBEAM, InputType.TAP).energy(400).cooldown(10));
    }

    /** Tears the block in sight out of the ground; thrown, it lands as a block again. */
    private static boolean lift(ServerPlayer player, MechEntity mech) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(BLOCK_REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        if (state.isAir()
            || state.hasBlockEntity()
            || hardness < 0.0F
            || hardness > MAX_HARDNESS
            || !state.isCollisionShapeFullBlock(level, pos)
            || !level.mayInteract(player, pos)
            || ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) == -1) {
            return false;
        }

        mech.grab(FallingBlockEntity.fall(level, pos, state));
        return true;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        MechEntity mech = SuitAccess.drivenMech(player);
        if (mech == null) {
            hudMessage(player, Component.translatable("hud.starkarmory.mech_only"), true);
            return false;
        } else if (mech.freeArm(true) < 0) {
            hudMessage(player, Component.translatable("hud.starkarmory.no_arms"), true);
            return false;
        } else if (mech.isHolding()) {
            mech.throwHeld(player.getLookAngle(), 6.0F * ctx.damageScale(), player);
            return true;
        } else {
            LivingEntity target = MechAttacks.inFront(player, mech, 3.5);
            if (target != null && !(target instanceof Player) && MechAttacks.liftable(target)) {
                mech.grab(target);
                return true;
            } else if (target == null && lift(player, mech)) {
                return true;
            } else {
                hudMessage(player, Component.translatable("hud.starkarmory.nothing_to_grab"), false);
                return false;
            }
        }
    }
}

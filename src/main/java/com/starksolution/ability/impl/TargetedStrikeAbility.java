package com.starksolution.ability.impl;

import com.starksolution.block.ContainmentBarsBlock;
import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityTargets;
import com.starksolution.ability.ActionPose;
import com.starksolution.ability.InputType;
import com.starksolution.registry.ModBlocks;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags.EntityTypes;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

public final class TargetedStrikeAbility extends Ability {
    private static final double STRIKE_RANGE = 12.0;
    private static final int STRIKE_TARGETS = 5;
    private static final double DISARM_RANGE = 6.0;
    private static final double CAGE_RANGE = 16.0;
    private static final double CAGE_MAX_WIDTH = 2.6;
    private static final double CAGE_MAX_HEIGHT = 3.6;
    private final TargetedStrikeAbility.Kind kind;

    public TargetedStrikeAbility(TargetedStrikeAbility.Kind kind, int energy, int cooldown) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TAP).energy(energy).cooldown(cooldown));
        this.kind = kind;
    }

    @Override
    public boolean activate(AbilityContext ctx) {
        return switch (this.kind) {
            case PRECISION_STRIKE -> this.precisionStrike(ctx);
            case DISARM -> this.disarm(ctx);
            case CONTAINMENT_CAGE -> this.cage(ctx);
        };
    }

    @Nullable
    private static LivingEntity aimed(ServerPlayer player, double range, double radius) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = AbilityTargets.beamEnd(player.level(), player, eye, player.getLookAngle(), range);
        return AbilityTargets.alongBeam(player.level(), player, eye, end, radius)
            .stream()
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
            .orElse(null);
    }

    private boolean precisionStrike(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        double range = ctx.value(this, "range", 12.0F);
        List<LivingEntity> targets = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(range),
                e -> e instanceof Enemy && AbilityTargets.canHarm(player, e) && e.distanceTo(player) <= range && player.hasLineOfSight(e)
            )
            .stream()
            .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
            .limit((long)ctx.value(this, "targets", 5.0F))
            .toList();
        if (targets.isEmpty()) {
            hudMessage(player, Component.translatable("hud.starkarmory.no_targets"), true);
            return false;
        }

        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.REPULSOR, player, player);
        Vec3 right = AbilityTargets.right(player.yBodyRot);
        Vec3 shoulders = player.position().add(0.0, player.getBbHeight() * 0.92, 0.0);
        int shot = 0;

        for (LivingEntity target : targets) {
            Vec3 from = shoulders.add(right.scale(shot % 2 == 0 ? 0.35 : -0.35));
            Vec3 to = target.getBoundingBox().getCenter();
            AbilityTargets.hurt(target, source, ctx.damage(this, 9.0F));
            double length = from.distanceTo(to);

            for (double d = 0.6; d < length; d += 0.6) {
                Vec3 p = from.add(to.subtract(from).scale(d / length));
                level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }

            level.sendParticles(ParticleTypes.CRIT, to.x, to.y, to.z, 8, 0.2, 0.2, 0.2, 0.2);
            shot++;
        }

        playSound(player, ModSounds.REPULSOR_FIRE.get(), 1.0F, 1.9F);
        playSound(player, SoundEvents.CROSSBOW_SHOOT, 0.8F, 1.6F);
        hudMessage(player, Component.translatable("hud.starkarmory.precision_strike", shot), false);
        return true;
    }

    private boolean disarm(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = aimed(player, 6.0, 0.4);
        if (target == null) {
            hudMessage(player, Component.translatable("hud.starkarmory.no_target"), true);
            return false;
        }

        boolean took = false;
        if (target instanceof Player victim) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack held = victim.getItemInHand(hand);
                if (!held.isEmpty()) {
                    victim.setItemInHand(hand, ItemStack.EMPTY);
                    victim.drop(held, true, false);
                    took = true;
                }
            }
        } else if (target instanceof EnderMan enderman && enderman.getCarriedBlock() != null) {
            BlockState carried = enderman.getCarriedBlock();
            enderman.setCarriedBlock(null);
            Block.popResource(level, enderman.blockPosition(), new ItemStack(carried.getBlock()));
            took = true;
        } else if (target instanceof Mob mob) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                if (!mob.getItemBySlot(slot).isEmpty()) {
                    mob.setItemSlot(slot, ItemStack.EMPTY);
                    took = true;
                }
            }
        }

        AbilityTargets.hurt(target, ModDamageTypes.source(level, ModDamageTypes.REPULSOR, player, player), 2.0F * ctx.damageScale());
        target.knockback(0.6, player.getX() - target.getX(), player.getZ() - target.getZ());
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 10, 0.3, 0.2, 0.3, 0.2);
        playSound(player, ModSounds.REPULSOR_FIRE.get(), 0.7F, 1.7F);
        if (took) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ITEM_BREAK, player.getSoundSource(), 0.8F, 1.2F);
        }

        hudMessage(player, Component.translatable(took ? "hud.starkarmory.disarmed" : "hud.starkarmory.disarm_empty", target.getDisplayName()), false);
        showPose(player, ActionPose.REPULSOR_RIGHT, 8, false);
        return true;
    }

    private boolean cage(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = aimed(player, 16.0, 0.6);
        if (target instanceof Mob mob && !target.getType().is(EntityTypes.BOSSES)) {
            AABB box = mob.getBoundingBox();
            if (!(box.getXsize() > 2.6) && !(box.getZsize() > 2.6) && !(box.getYsize() > 3.6)) {
                int minX = Mth.floor(box.minX) - 1;
                int maxX = Mth.floor(box.maxX - 0.001) + 1;
                int minZ = Mth.floor(box.minZ) - 1;
                int maxZ = Mth.floor(box.maxZ - 0.001) + 1;
                int minY = Mth.floor(box.minY);
                int roof = Mth.floor(box.maxY - 0.001) + 1;
                List<BlockPos> placed = new ArrayList<>();

                for (int y = minY; y <= roof; y++) {
                    for (int x = minX; x <= maxX; x++) {
                        for (int z = minZ; z <= maxZ; z++) {
                            boolean wall = x == minX || x == maxX || z == minZ || z == maxZ;
                            if ((wall || y == roof) && place(player, level, new BlockPos(x, y, z), ctx.ticks(this, "seconds", ContainmentBarsBlock.LIFETIME))) {
                                placed.add(new BlockPos(x, y, z));
                            }
                        }
                    }
                }

                if (placed.isEmpty()) {
                    hudMessage(player, Component.translatable("hud.starkarmory.no_target"), true);
                    return false;
                }

                for (BlockPos pos : placed) {
                    BlockState state = level.getBlockState(pos);
                    BlockState joined = Block.updateFromNeighbourShapes(state, level, pos);
                    if (joined != state) {
                        level.setBlock(pos, joined, 2);
                    }
                }

                mob.getNavigation().stop();
                level.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK, mob.getX(), mob.getY(0.5), mob.getZ(), 40, box.getXsize(), box.getYsize() * 0.5, box.getZsize(), 0.1
                );
                level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ANVIL_PLACE, player.getSoundSource(), 0.7F, 1.5F);
                playSound(player, ModSounds.METAL_CLANK.get(), 1.0F, 0.8F);
                hudMessage(player, Component.translatable("hud.starkarmory.caged", mob.getDisplayName(), 10), false);
                return true;
            } else {
                hudMessage(player, Component.translatable("hud.starkarmory.cage_too_big", mob.getDisplayName()), true);
                return false;
            }
        } else {
            hudMessage(player, Component.translatable("hud.starkarmory.no_target"), true);
            return false;
        }
    }

    private static boolean place(ServerPlayer player, ServerLevel level, BlockPos pos, int lifetime) {
        BlockState current = level.getBlockState(pos);
        if (current.canBeReplaced() && level.mayInteract(player, pos)) {
            BlockState bars = ModBlocks.CONTAINMENT_BARS
                .get()
                .defaultBlockState()
                .setValue(IronBarsBlock.WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
            ContainmentBarsBlock.setLifetime(lifetime);
            level.setBlock(pos, bars, 3);
            ContainmentBarsBlock.setLifetime(ContainmentBarsBlock.LIFETIME);
            if (ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
                snapshot.restore(true, false);
                return false;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    public enum Kind {
        PRECISION_STRIKE,
        DISARM,
        CONTAINMENT_CAGE;
    }
}

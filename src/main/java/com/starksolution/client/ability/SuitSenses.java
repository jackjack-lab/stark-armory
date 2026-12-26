package com.starksolution.client.ability;

import com.starksolution.suit.SuitPowers;
import com.starksolution.ability.SonarEffect;
import com.starksolution.registry.ModEffects;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.tags.BlockTags;
import com.starksolution.client.hud.HudState;
import com.starksolution.config.ClientConfig;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.ModAbilities;
import com.starksolution.ability.impl.CamouflageAbility;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.suit.SuitTrait;
import com.starksolution.suit.SuitTraits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent.RenderFog;

public final class SuitSenses {
    private static final double SCAN_RANGE = 40.0;
    private static final int CHAMELEON_REACH = 4;

    private SuitSenses() {
    }

    public static boolean highlighted(Entity entity) {
        if (ScanWave.marked(entity) || com.starksolution.client.hud.TroopMarks.marked(entity)) {
            return true;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null
            && ClientConfig.RADAR.get()
            && entity instanceof Enemy
            && entity.distanceToSqr(player) < 576.0
            && HudState.visorActive(Minecraft.getInstance())
            && player.hasLineOfSight(entity)) {
            return true;
        }

        if (player != null
            && entity != player
            && entity instanceof LivingEntity
            && player.hasEffect(ModEffects.SONAR.get())
            && entity.distanceToSqr(player) < SonarEffect.RANGE * SonarEffect.RANGE) {
            return true;
        }

        return player != null && entity instanceof Enemy && entity instanceof LivingEntity living && living.isAlive()
            ? entity.distanceToSqr(player) < SuitPowers.MARK_RANGE * SuitPowers.MARK_RANGE
                && SuitCapabilities.fullSuit(player) != null
                && AbilityToggles.isOn(player.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.THREAT_SCAN.get())
            : false;
    }

    public static boolean camouflaged(Entity entity) {
        if (entity instanceof LivingEntity living && living.isInvisible()) {
            ItemStack chest = living.getItemBySlot(EquipmentSlot.CHEST);
            return AbilityToggles.anyActive(chest, CamouflageAbility.class) || AbilityToggles.isOn(chest, ModAbilities.CHAMELEON.get());
        } else {
            return false;
        }
    }

    public static int chameleonColor(Entity entity) {
        if (entity instanceof LivingEntity living
            && !living.isInvisible()
            && AbilityToggles.isOn(living.getItemBySlot(EquipmentSlot.CHEST), ModAbilities.CHAMELEON.get())) {
            Level level = living.level();
            BlockPos pos = living.getOnPos();

            for (int i = 0; i < 4; pos = pos.below()) {
                BlockState state = level.getBlockState(pos);
                if (!state.isAir()) {
                    int color = state.getMapColor(level, pos).col;
                    if (state.is(BlockTags.DIRT) || state.is(BlockTags.LEAVES)) {
                        color = BiomeColors.getAverageGrassColor(level, pos);
                    }

                    if (color != 0) {
                        return color;
                    }
                }

                i++;
            }

            return -1;
        } else {
            return -1;
        }
    }

    public static void lavaSwim(LocalPlayer player) {
        if (player.isInLava() && !player.getAbilities().flying && SuitTraits.has(player, SuitTrait.LAVA_SWIM)) {
            Vec3 look = player.getLookAngle();
            double yaw = Math.toRadians(player.getYRot());
            Vec3 left = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
            double vertical = (player.input.jumping ? 1 : 0) - (player.input.shiftKeyDown ? 1 : 0);
            Vec3 wish = look.scale(player.input.forwardImpulse).add(left.scale(player.input.leftImpulse)).add(0.0, vertical, 0.0);
            if (wish.lengthSqr() > 1.0) {
                wish = wish.normalize();
            }

            player.setDeltaMovement(player.getDeltaMovement().scale(0.5).add(wish.scale(0.16)));
            player.fallDistance = 0.0F;
        }
    }

    public static void fog(RenderFog event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getType() == FogType.LAVA && player != null && SuitTraits.has(player, SuitTrait.LAVA_SWIM)) {
            event.setNearPlaneDistance(0.0F);
            event.setFarPlaneDistance(48.0F);
            event.setCanceled(true);
        }
    }
}

package com.starksolution.ability.impl;

import com.starksolution.ability.Ability;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilitySlot;
import com.starksolution.ability.AbilityToggles;
import com.starksolution.ability.InputType;
import com.starksolution.config.CommonConfig;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.registry.ModEffects;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.SuitCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Fins along the shoulders swallow lightning: no harm, a charged reactor and stronger blows. A storm may send one down by itself. */
@EventBusSubscriber(modid = "starkarmory")
public final class NanoConductorAbility extends Ability {
    private static final String LAST = "starkarmory.last_bolt";

    public NanoConductorAbility() {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TOGGLE).energy(500).cooldown(20));
    }

    @Override
    public int upkeep() {
        return 2;
    }

    @Override
    public void onToggle(AbilityContext ctx, boolean on) {
        NanoBladesAbility.NanoToggleEffects.play(ctx, this, on, true);
    }

    @Override
    public void toggleTick(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        if (player.tickCount % 20 == 0
            && ctx.level().isThundering()
            && ctx.level().isRainingAt(BlockPos.containing(player.getEyePosition().add(0.0, 1.0, 0.0)))
            && player.getRandom().nextDouble() < CommonConfig.CONDUCTOR_ATTRACT.get()) {
            attract(player);
        }
    }

    /** Only light and thunder: the bolt ends in the suit, nothing around it burns. */
    public static void attract(ServerPlayer player) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(player.serverLevel());
        if (bolt != null) {
            bolt.moveTo(player.position());
            bolt.setVisualOnly(true);
            player.serverLevel().addFreshEntity(bolt);
            absorb(player);
        }
    }

    private static void absorb(ServerPlayer player) {
        SuitEnergy.receive(player, CommonConfig.CONDUCTOR_CHARGE.get(), false);
        player.addEffect(new MobEffectInstance(ModEffects.SUPERCHARGED.get(), CommonConfig.CONDUCTOR_TICKS.get(), 0, false, true, true));
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.4, 0.7, 0.4, 0.3);
        playSound(player, ModSounds.NANO_WEAPON.get(), 1.2F, 1.6F);
        hudMessage(player, Component.translatable("hud.starkarmory.lightning_absorbed"), false);
    }

    @SubscribeEvent
    public static void onLightning(EntityStruckByLightningEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SuitCapabilities.fullSuit(player) != null) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (AbilityToggles.anyActive(chest, NanoConductorAbility.class)) {
                event.setCanceled(true);
                // The same bolt strikes for several ticks.
                if (player.getPersistentData().getInt(LAST) != event.getLightning().getId()) {
                    player.getPersistentData().putInt(LAST, event.getLightning().getId());
                    absorb(player);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity() && player.hasEffect(ModEffects.SUPERCHARGED.get())) {
            event.setAmount(event.getAmount() * (1.0F + CommonConfig.CONDUCTOR_BONUS.get().floatValue()));
        }
    }
}
